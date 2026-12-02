# POS Kelontong — Aplikasi Kasir Android Modern

Aplikasi Point of Sale (POS) Android **offline-first** untuk toko kelontong, dibangun dengan **Kotlin + Jetpack Compose + Room Database**. Seluruh fitur operasional berjalan tanpa internet; koneksi hanya diperlukan untuk aktivasi lisensi awal dan pemeriksaan update.

- **Package:** `com.poskelontong.app`
- **SDK:** minSdk 24, compile/targetSdk 34
- **Versi:** lihat `versionName` di `app/build.gradle.kts`
- **Database:** `pos_kelontong_db` **v4** — migrasi additif v3→v4, **tanpa destructive migration**
- **Build:** dijalankan melalui GitHub Actions (`.github/workflows/build.yml`); artefak APK debug & release diunggah sebagai artifact

---

## 1. Fitur Utama

| Modul | Status | Keterangan |
|-------|--------|------------|
| Lisensi & Trial | ✅ | Aktivasi kode online (hanya saat aktivasi), trial 7 hari, validasi expired lokal |
| Setup Wizard | ✅ | Identitas toko, owner/PIN, metode pembayaran & rekening, ukuran kertas — **semua disimpan** |
| Login & Role | ✅ | PIN Owner/Kasir, lock 30 detik setelah 3x salah, sesi tersimpan, role divalidasi di navigasi **dan** business logic |
| Tema | ✅ | Gaya Bakery / Gradient Glass; mode Sistem / Terang / Gelap, langsung diterapkan tanpa restart |
| Smart Adaptive UI | ✅ | WindowSizeClass (ukuran jendela nyata, termasuk multi-window): bottom nav di HP, navigation rail + 2 panel di tablet |
| Dashboard | ✅ | Owner: omzet, transaksi, rata-rata, pengeluaran, laba kotor/bersih, pendapatan, piutang, produk terlaris, stok menipis, sesi kas, arus kas. Kasir: ringkasan operasional. Data real-time dari Room |
| Kasir / Checkout | ✅ | Pencarian + filter kategori, keranjang persisten (ViewModel + SavedStateHandle), diskon nominal/%, tunai (kembalian otomatis), QRIS, Transfer, BON; **checkout atomik** dengan validasi stok dari DB |
| Produk & Stok | ✅ | CRUD, kategori, barcode scanner, penyesuaian stok bervalidasi + riwayat mutasi, hapus aman bila sudah dipakai transaksi |
| Riwayat Transaksi | ✅ | Filter tanggal/metode/status/kasir/pencarian, detail item, cetak ulang, bagikan nota, **pembatalan ber-status** (bukan delete) + alasan & pengembalian stok/piutang (Owner only) |
| Pelanggan & Utang | ✅ | CRUD, filter berhutang/lunas, pembayaran bon atomik dengan batas saldo, riwayat pembayaran & transaksi, tagih WhatsApp |
| Laporan | ✅ | Periode preset + rentang bebas, perbandingan periode, grafik harian, produk terlaris, performa kasir, metode bayar, omzet/laba kotor/laba bersih/arus kas/piutang (transaksi dibatalkan dikecualikan) |
| Sesi Kas | ✅ | Buka/tutup shift, modal awal, ekspektasi kas tunai, selisih fisik, riwayat & petugas |
| Pengeluaran | ✅ | Tambah/edit/hapus (Owner), kategori, tanggal bebas (DatePicker), filter & total |
| Printer ESC/POS | ✅ | Bluetooth SPP 58/80 mm (ukuran tersimpan), struk rapi, **cetak ulang transaksi mana pun**, preview & bagikan PNG, test print |
| Backup & Restore | ✅ | Checkpoint WAL, validasi integritas SQLite & versi skema, konfirmasi tertulis, reset koneksi & restart setelah restore |
| Update Checker | ✅ | GitHub Release API, unduh & pasang APK |
| Google Sync | ⏳ **Coming Soon** | Halaman informasi; **tanpa** Firebase/login Google/koneksi cloud. Aplikasi tetap penuh secara offline |

---

## 2. Arsitektur & Keamanan Data

```
app/src/main/java/com/poskelontong/app/
├── MainActivity.kt              # Entry point + ThemeController (Sistem/Terang/Gelap, Bakery/Gradient Glass)
├── data/
│   ├── SessionManager.kt        # Sesi login & role (StateFlow)
│   ├── SettingsManager.kt       # Pengaturan lokal non-skema (kertas, metode bayar, rekening, QRIS)
│   ├── local/
│   │   ├── PosDatabase.kt       # Room v4 + migrasi eksplisit (tanpa destructive upgrade)
│   │   ├── Migrations.kt        # 1→3, 2→3 (no-op aman), 3→v4 (kolom audit transaksi)
│   │   ├── entity/ dao/         # 10 entity + DAO (query agregat & atomik)
│   └── repository/
│       ├── PosRepository.kt     # @Transaction: checkout, pembatalan, stok, utang, produk
│       ├── StoreRepository.kt / LicenseRepository.kt / UpdateRepository.kt
├── di/AppModule.kt              # Singleton bersama + clearRepositories() setelah restore
└── ui/
    ├── CheckoutViewModel.kt     # Keranjang & input transaksi selamat dari rotasi/process death
    ├── nav/AppNavGraph.kt       # Navigasi adaptif + role guard
    ├── screen/                  # Semua layar ( adaptive )
    └── theme/                   # Color, Theme, ThemeController, GradientGlassComponents
```

**Prinsip konsistensi data:**
- Harga & stok selalu diambil ulang dari database saat checkout — UI tidak dipercaya.
- Checkout, pembatalan, penyesuaian stok, dan pembayaran utang berada dalam transaksi Room; rollback otomatis bila gagal.
- Stok berkurang bersamaan dengan tersimpannya transaksi + `StockMovement OUT`.
- Pembatalan tidak menghapus baris: status → `CANCELLED`, stok dikembalikan, piutang BON dikurangi, dicatat sebagai `StockMovement IN` dengan alasan.
- Laporan hanya menghitung transaksi `COMPLETED`.

**Migrasi:** `fallbackToDestructiveMigration()` **dihapus**. Migrasi additif v3→v4 menambah `cancelReason`, `cancelledAt`, `cashSessionId`, `customerName` pada tabel `transactions`. Skema diekspor ke `app/schemas/`.

---

## 3. Smart Adaptive Application

`rememberAdaptiveLayout()` memakai `WindowSizeClass.calculateFromSize(LocalWindowInfo.current.containerSize)` — mengikuti **ukuran jendela aplikasi**, bukan orientasi perangkat atau `screenWidthDp` statis. Karena itu perilaku benar pada:

- Smartphone portrait kecil → navigasi bawah, satu kolom, tab Katalog/Keranjang.
- Smartphone landscape → navigasi bawah, layout ringkas.
- Tablet portrait → navigation rail, dashboard multi-kolom, kasir 2 panel.
- Tablet landscape lebar → rail + panel produk & keranjang berdampingan, grafik & statistik sejajar.
- Multi-window / split screen → ukuran jendela berubah, layout menyesuaikan otomatis.

State penting (keranjang, qty, diskon, nominal, tab, filter, pencarian, pelanggan BON) disimpan di `CheckoutViewModel` + `SavedStateHandle`, sehingga selamat saat rotasi, perubahan ukuran jendela, dan pemulihan proses.

---

## 4. Build & Testing

Semua build dijalankan di GitHub Actions. Workflow `.github/workflows/build.yml`:

1. `compileDebugKotlin` — deteksi error lebih awal
2. `testDebugUnitTest`
3. `lintDebug` (report diunggah sebagai artifact)
4. `assembleDebug` + `assembleRelease` (APK diunggah sebagai artifact)
5. GitHub Release otomatis saat push tag `v*`

Pengujian fungsional yang disarankan di perangkat: login Owner/Kasir → transaksi tunai & kembalian → BON & bayar utang → pembatalan → stok → laporan → shift kas → printer → backup/restore. Uji adaptive pada 5 ukuran jendela dan 3 mode tema.

---

## 5. Catatan

- Google Sync sengaja tetap **Coming Soon** sesuai requirement; tidak ada Firebase maupun login Google.
- QRIS menampilkan QR statis toko sebagai referensi; verifikasi pembayaran tetap dilakukan manual oleh kasir (tidak ada klaim verifikasi otomatis).
- Aset lama (logo/QRIS dari setup wizard) kini benar-benar disimpan melalui `SettingsManager`.
- Detail audit awal ada di `AUDIT.md`.
