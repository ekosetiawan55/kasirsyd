# Dokumentasi POS Kelontong

Aplikasi kasir (Point of Sale) Android untuk toko kelontong, dibangun dengan **Kotlin + Jetpack Compose** dan penyimpanan lokal **Room (SQLite)**. Aplikasi berjalan offline dengan opsi aktivasi lisensi online, ditujukan untuk perangkat Android landscape (tablet/HP).

- **Package:** `com.poskelontong.app`
- **Bahasa / SDK:** Kotlin, `minSdk 24`, `compileSdk`/`targetSdk 34`
- **Versi:** `1.2.10` (versionCode 14)
- **Database:** Room `pos_kelontong_db` (versi 3, `fallbackToDestructiveMigration`)

---

## 1. Ringkasan Fitur

| Modul | Status | Keterangan |
|-------|--------|------------|
| Aktivasi Lisensi | Selesai | Aktivasi kode online, trial 7 hari, beli via WhatsApp admin |
| Setup Wizard | Selesai | 4 langkah: identitas toko, owner/PIN, pembayaran, perangkat |
| Kunci PIN | Selesai | Peran Owner/Kasir, kunci 30 detik setelah 3x salah |
| Dashboard Owner | Selesai | Ringkasan omzet/pengeluaran/bersih hari ini + menu grid |
| Kasir / Transaksi | Selesai | Katalog, keranjang, diskon, 4 metode bayar, potong stok otomatis |
| Produk & Stok | Selesai | CRUD produk, barcode, satuan, modal/harga jual, peringatan stok |
| Pelanggan & Bon | Selesai | CRUD pelanggan, catat pembayaran bon, tagih via WhatsApp |
| Sesi Kas | Selesai | Buka/tutup kas, hitung ekspektasi & selisih fisik |
| Pengeluaran | Selesai | Catat pengeluaran dengan kategori & chip saran |
| Laporan | Selesai | Filter harian/7 hari/30 hari/semua, rincian per metode bayar |
| Printer ESC/POS | Selesai | Print struk via Bluetooth SPP, 58mm/80mm, test print |
| Pengaturan Toko | Selesai | Edit identitas, ubah PIN, kontak admin |
| CI/CD | Selesai | GitHub Actions build APK release + GitHub Release |
| Cek & Install Update | Selesai | Cek rilis terbaru via GitHub API, download APK, install |
| PIN disamarkan | Selesai | Ikon mata untuk tampilkan/sembunyikan PIN |
| Scan Barcode/QR | Selesai | Kamera + ML Kit + suara beep, isi field barcode saat tambah produk |
| Preview & share nota | Selesai | Preview format ESC/POS asli + bagikan PNG ke WhatsApp |
| Backup & Restore DB | Selesai | Ekspor/pullihkan database Room via FileProvider |
| Sync Google | Segera hadir | Tombol placeholder di Pengaturan |

---

## 1b. Tema & Update (tambahan terbaru)

- **Tema Bakery (terang hangat):** background cream `#FBF6EE`, kartu putih dengan border tipis hangat, aksen oranye terakota `#E07A3F`, teks cokelat espresso. Tema default **terang** sehingga tidak ada lagi tabrakan warna saat mode device berbeda dengan app.
- Perbaikan bug teks tindih: `GlassCard` sekarang memakai `MaterialTheme.colorScheme.surface`/`onSurface` (sebelumnya hardcode surface gelap + teks putih).
- **Cek Update:** di Pengaturan Toko → "Cek Update Aplikasi". Memanggil GitHub Release API, membandingkan `tag_name` dengan `BuildConfig.VERSION_NAME`, mengunduh aset `.apk`, lalu memicu installer via FileProvider. Membutuhkan izin `REQUEST_INSTALL_PACKAGES`.

---

## 2. Arsitektur

```
app/src/main/java/com/poskelontong/app/
├── MainActivity.kt              # Entry point, setContent -> AppNavGraph
├── MyApplication.kt             # Application class
├── di/AppModule.kt              # Singleton sederhana (license/pos/store repo)
├── data/
│   ├── local/
│   │   ├── PosDatabase.kt       # Room DB (10 entity, versi 3)
│   │   ├── entity/              # Store, Product, Customer, Transaction,
│   │   │                        # TransactionItem, StockMovement, CashSession,
│   │   │                        # Expense, DebtPayment, License
│   │   ├── dao/                 # DAO per entity (Flow + suspend)
│   │   └── typeconverters/      # Converters.kt
│   └── repository/
│       ├── PosRepository.kt     # Operasional POS (produk, transaksi, kas, dll)
│       ├── StoreRepository.kt   # Data toko
│       └── LicenseRepository.kt # Aktivasi & validasi lisensi online
└── ui/
    ├── nav/AppNavGraph.kt       # Navigasi Compose + Scaffold (imePadding)
    ├── theme/                   # Color, Theme (GlassCard, SegmentedButtons)
    ├── util/EscPosPrinter.kt    # Generator byte ESC/POS + koneksi Bluetooth
    └── screen/                  # Semua layar (splash, license, setup, pin,
                                 # dashboard, cashier, products, customers,
                                 # cash, expenses, reports, printer, store)
```

**Pola:** Repository + Room, state management via `collectAsState` (Flow), tanpa ViewModel (state lokal di composable). DI manual lewat `AppModule` dan `remember { ... }`.

---

## 3. Model Data (Room Entity)

- **Store** — profil toko (nama, alamat, HP, footer struk, owner, PIN owner/kasir, path logo/QRIS). Primary key `id = 1`.
- **Product** — barcode (unik), nama, kategori, satuan, harga modal/jual, stok, minStok, foto. FK ke Store (CASCADE).
- **Customer** — nama, HP, alamat, `debt` (total bon). FK ke Store.
- **Transaction** — nomor unik, tipe (SALE), metode (CASH/QRIS/TRANSFER/BON), subtotal, diskon, pajak, total, tunai/kembalian, status, pelanggan/kasir. FK ke Store.
- **TransactionItem** — item per transaksi (produk, qty, harga, diskon, total). FK ke Transaction (CASCADE).
- **StockMovement** — mutasi stok IN/OUT dengan referensi transaksi.
- **CashSession** — sesi kas (modal awal, fisik, ekspektasi, selisih, status OPEN/CLOSED).
- **Expense** — pengeluaran (kategori, jumlah, catatan, nota).
- **DebtPayment** — pembayaran bon pelanggan.
- **License** — kode lisensi, tipe, deviceId, masa aktif, status aktif.

---

## 4. Alur Penggunaan (Navigation)

`NavRoute`: splash → license → setup → pin → dashboard → (cashier/products/customers/cash/expenses/reports/printer/settings)

1. **Splash** — cek lisensi aktif. Jika belum → License; jika sudah tapi toko belum di-setup → Setup; jika sudah → PIN.
2. **License** — aktivasi kode (butuh internet saat aktivasi awal), trial 7 hari (1x per device), atau tombol beli via WhatsApp admin.
3. **Setup Wizard** — 4 langkah, validasi PIN owner 4–6 digit & konfirmasi, simpan Store lalu ke PIN.
4. **PIN Lock** — pilih peran Owner/Kasir; Owner → Dashboard, Kasir → Cashier. 3x salah = kunci 30 detik.
5. **Dashboard** — ringkasan finansial hari ini + grid menu ke semua modul.
6. **Kasir** — transaksi utama (lihat bagian 5).
7. **Printer** — dipanggil dari dialog sukses kasir atau menu Pengaturan.

---

## 5. Detail Modul Penting

### Kasir / Transaksi (`CashierScreen.kt`)
- Layout 2 panel: katalog produk (grid adaptif 60%) + keranjang & pembayaran (40%).
- Pencarian nama/barcode, tambah/kurang qty, hapus item.
- Diskon menerima format nominal (`5000`) atau persen (`10%`), dibatasi maksimal subtotal.
- Tombol uang cepat (10k/20k/50k/100k) + "Pas".
- **4 metode bayar:** Tunai, QRIS, Transfer, BON/Hutang.
- `performCheckout()` menyimpan Transaction + items, **memotong stok produk**, dan mencatat StockMovement OUT. Nomor transaksi format `TRX-yyyyMMddHHmmss-<random>`.
- Dialog sukses menampilkan detail + tombol ke Printer.

### Produk & Stok (`ProductsScreen.kt`)
- CRUD via dialog, pencarian, peringatan stok menipis (`stock <= minStock`).
- Stok awal dicatat sebagai StockMovement IN.

### Pelanggan & Bon (`CustomersScreen.kt`)
- CRUD pelanggan + hutang awal, catat pembayaran bon (mengurangi `debt`, menyimpan DebtPayment), tombol **Tagih WA** (otomatis normalisasi nomor 08xx → 62xx).

### Sesi Kas (`CashSessionScreen.kt`)
- Buka kas dengan modal awal; sistem menghitung penjualan tunai selama sesi + ekspektasi kas fisik; tutup kas mencatat selisih.

### Laporan (`ReportsScreen.kt`)
- Filter periode (Hari Ini / 7 Hari / 30 Hari / Semua), total omzet, pengeluaran, laba bersih, rincian per metode bayar.

### Printer ESC/POS (`EscPosPrinter.kt` + `PrinterSettingsScreen.kt`)
- Koneksi Bluetooth SPP (UUID standar), format 58mm (32 kolom) / 80mm (48 kolom).
- `buildReceipt()` menyusun struk dari data Store + Transaction + items (header toko, rincian, total, footer, cut).
- Test print ke printer terpairing terdekat.

### Lisensi (`LicenseRepository.kt`)
- `activateLicense()`: fetch `licenses.json` dari `BuildConfig.LICENSE_URL`, cocokkan kode, cek dipakai di device lain / kadaluarsa, simpan lisensi lokal.
- `startTrial()`: trial 7 hari, hanya 1x per device.
- deviceId memakai `Settings.Secure.ANDROID_ID`.
- Daftar kode demo ada di `licenses.json` (DEMO-7HARI, DEMO-POSKELONTONG).

---

## 6. Konfigurasi & Build

- `app/build.gradle.kts`: Compose BOM 2024.10.00, Navigation 2.7.7, Room 2.6.1 (KSP), Coil 2.7.0.
- `BuildConfig.LICENSE_URL` menunjuk ke `licenses.json` di GitHub; `BuildConfig.ADMIN_WA` nomor admin.
- Signing release opsional: membaca `keystore.properties` (mode testing internal — keystore & kredensial di-commit).
- `proguard-rules.pro` tersedia; `isMinifyEnabled = false` untuk release saat ini.

### CI/CD (`.github/workflows/build.yml`)
- Trigger: push tag `v*` atau manual (`workflow_dispatch`).
- JDK 17 + Android SDK 34 → `./gradlew assembleRelease` → upload artifact APK → buat GitHub Release (khusus tag).

---

## 7. Tema & UI

- Tema gelap dominant (hitam matte + aksen hijau `#1DB954`), mendukung light mode.
- Komponen kustom: `GlassCard`, `GlassSurfaceContainer`, `SimpleSegmentedButtons`.
- Responsif: `Scaffold` dengan `systemBarsPadding()` + `imePadding()` (konten naik saat keyboard muncul), grid adaptif (`GridCells.Adaptive`), form/dialog scrollable.
- Orientasi terkunci **landscape** (`screenOrientation="landscape"`), `windowSoftInputMode="adjustResize"`.

---

## 8. Izin (Permissions)

INTERNET, ACCESS_NETWORK_STATE, BLUETOOTH(_CONNECT/_SCAN), CAMERA, READ/WRITE_EXTERNAL_STORAGE (maxSdk 28), READ_MEDIA_IMAGES(_VISUAL_USER_SELECTED). Fitur kamera & bluetooth `required=false`. FileProvider dikonfigurasi untuk berbagi file (mis. foto/nota).

---

## 9. Status & Catatan

Seluruh modul inti sudah selesai dan terintegrasi. Beberapa hal yang masih memakai state lokal / placeholder (kandidat pengembangan lanjutan):

- Pemilihan gambar logo/QRIS di Setup masih menandai flag saja (belum menyimpan path aktual).
- Field `qrisProofPath`, `transferBank`, `transferRef`, `cashierId` sudah ada di entity namun belum diisi penuh oleh UI kasir.
- Belum ada ViewModel/Use Case terpisah (state di composable) — cukup untuk skala aplikasi ini.
- `versionCode`/`versionName` masih 1/1.0.0.