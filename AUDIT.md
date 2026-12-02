# Audit Repository — POS Kelontong (Phase 1)

Tanggal audit: 2026-12-02 · Commit: `9ba336c` (v1.2.11, versionCode 15)

## 1. Kondisi awal

| Aspek | Temuan |
|-------|--------|
| Modul | Satu modul `:app`, package `com.poskelontong.app`, Kotlin + Jetpack Compose |
| Build | AGP 8.2.0, Kotlin 1.9.22, KSP 1.9.22-1.0.17, Compose BOM 2024.10.00, Room 2.6.1, minSdk 24 / target 34 |
| Arsitektur | Repository + Room, **tanpa ViewModel**; seluruh state ada di composable (`remember`, `mutableStateListOf`, `collectAsState`) |
| DI | `AppModule` singleton manual; banyak layar membuat repository sendiri dengan `remember { ... }` |
| Database | `pos_kelontong_db` v3, 10 entity, `fallbackToDestructiveMigration()` → **risiko kehilangan data saat migrasi** |
| Navigasi | Satu `NavHost` linear (splash→license→setup→pin→dashboard/manual), **tanpa shell navigasi adaptif**, tanpa proteksi role selain tombol |
| Tema | Bakery light/dark, tapi **tidak bisa dipilih user**, default selalu terang; `MainActivity` tidak mengamati pengaturan tema |
| Responsivitas | `rememberWindowWidth()` memakai `LocalConfiguration.screenWidthDp` (tidak mengikuti ukuran jendela multi-window); hanya Kasir & Setup yang memakainya; Dashboard dll. tetap single-column |
| Orientasi | Manifest sudah `unspecified` + `configChanges`, jadi state bertahan saat rotasi, tetapi tidak ada navigasi adaptif |

## 2. Fitur yang sudah berfungsi (dipertahankan)

- Lisensi online + trial 7 hari, setup wizard 4 langkah, PIN owner/kasir + lock 30 detik.
- Dashboard owner dengan omzet/pengeluaran/bersih hari ini + arus kas + export PDF.
- Kasir: katalog, pencarian, keranjang, diskon nominal/persen, 4 metode bayar, kembalian, potong stok, struk PNG/ESC-POS.
- Produk: CRUD dasar, barcode scanner (CameraX + ML Kit), peringatan stok minimum.
- Pelanggan & bon: CRUD tambah, catat pembayaran, tagih WhatsApp.
- Sesi kas: buka/tutup, ekspektasi & selisih.
- Pengeluaran: catat dengan kategori.
- Laporan: filter harian/7/30/semua + rincian metode bayar.
- Printer Bluetooth ESC/POS 58/80 mm + preview + test print.
- Backup/restore DB via FileProvider, cek & install update GitHub, Google Sync placeholder.

## 3. Bug & kekurangan kritis

| # | Lokasi | Masalah | Dampak |
|---|--------|---------|--------|
| B1 | `PosDatabase.kt` | `fallbackToDestructiveMigration()` | Data pengguna bisa hilang saat upgrade skema |
| B2 | `CashierScreen.performCheckout` | Tidak ada `@Transaction`; stok dicek/dipotong per item tanpa atomicity | Transaksi tersimpan tapi stok tidak berubah (atau sebaliknya) bisa terjadi |
| B3 | `CashierScreen.performCheckout` | Tidak ada validasi stok di sisi server/DB; qty dibatasi hanya di UI | Stok bisa minus / oversell |
| B4 | `CashierScreen` | BON hanya mencatat transaksi, **tidak menambah hutang pelanggan**, `customerId` kosong | Piutang tidak konsisten |
| B5 | `CashierScreen` | QRIS/Transfer tidak menyimpan bukti/bank/ref; `cashierId`/`cashierName` kosong | Audit trail Hilang |
| B6 | `CashierScreen` | Keranjang & input memakai `remember` (Activity-scoped) | Hilang jika proses dimatikan sistem |
| B7 | `CustomersScreen` | Bayar bon: `DebtPayment` + update `Customer` terpisah, tanpa batas `amount <= debt` | Saldo utang bisa negatif / history不一致 |
| B8 | `ProductsScreen` | Edit stok langsung mengubah `stock` tanpa `StockMovement` | Riwayat perubahan stok tidak lengkap |
| B9 | `ProductsScreen` | Hapus produk tanpa validasi pemakaian; field `category` tidak ada di UI | Data transaksi & kategori tidak optimal |
| B10 | `LicenseRepository.isActivated` | Tidak mengecek `expiredAt` | Trial kedaluwarsa tetap aktif selamanya |
| B11 | `StoreSettingsScreen` | Backup menyalin file DB saat WAL aktif; restore menimpa DB tanpa validasi/konfirmasi, singleton repo lama tetap dipakai | Backup korup / restore merusak data |
| B12 | `PinLockScreen` | Role hanya dipilih di UI; tidak ada session/role guard di navigasi maupun business logic | Kasir bisa membuka Pengaturan/Laporan via navigasi langsung |
| B13 | `SetupWizardScreen` | Step 3 (metode bayar, QRIS, rekening) & step 4 (ukuran kertas, pairing) **hanya flag UI**, tidak pernah disimpan | Fitur dekoratif |
| B14 | `PrinterSettingsScreen` | Hanya mencetak transaksi terakhir; ukuran kertas tidak persist | Tidak bisa cetak ulang transaksi lama |
| B15 | Seluruh layar | `formatRp()` duplikat di 6+ file; business logic di dalam composable | Duplikasi kode, sulit diuji |
| B16 | `DashboardOwnerScreen` | Tidak adaptif; tidak ada jumlah transaksi, rata-rata, laba kotor, produk terlaris/stok rendah, utang, performa kasir; tidak ada dashboard kasir | Tidak memenuhi Phase 4 |
| B17 | `ReportsScreen` | Tidak ada grafik, periode bebas, perbandingan, produk terlaris, performa kasir, piutang; "keuntungan bersih" menyamakan omzet-pengeluaran dengan laba | Tidak memenuhi Phase 9 |
| B18 | `rememberWindowWidth` | Memakai `screenWidthDp`, bukan ukuran jendela aplikasi | Tidak benar pada multi-window / split screen |
| B19 | Tema | Tidak ada pilihan System/Light/Dark | Tidak memenuhi Phase 2 |

## 4. Duplikasi & kode mati

- `formatRp` didefinisikan ulang di Cashier, Dashboard, Products, Customers, CashSession, Expenses, Reports, Printer.
- `PosRepository`, `StoreRepository`, `LicenseRepository` dibuat berulang di banyak layar, padahal `AppModule` sudah ada.
- `UpdateRepository`, `PdfExporter`, `ReceiptUtil` sudah ada dan berfungsi; dipertahankan.
- Dependency `runtime-livedata`, `lifecycle-livedata-ktx`, `material-icons-extended` (berat) masih dipakai sebagian; evaluasi saat build.

## 5. Rencana perubahan (pemetaan fase)

| Fase | Rencana | Strategi aman |
|------|---------|---------------|
| 2 | Theme mode System/Light/Dark tersimpan, diterapkan di `MainActivity` | SharedPreferences, tanpa mengubah entity |
| 3 | `WindowSizeClass` + shell navigasi adaptif (bottom nav / rail), state checkout di ViewModel Activity-scoped | Satu codebase, satu DB, state lewat ViewModel + `rememberSaveable` |
| 4 | Dashboard adaptif + metrik nyata + role owner/kasir | Hitung dari Flow Room yang sudah ada |
| 5 | Checkout atomik di repository (`@Transaction`), validasi stok DB, cashier info, BON ke hutang | `open class PosRepository` + `@Transaction` |
| 6 | Kategori, penyesuaian stok bervalidasi + histori, hapus aman, foto produk | `@Transaction` untuk stok + mutasi |
| 7 | Riwayat transaksi: filter, detail, pembatalan ber-status dengan alasan & restock | Kolom baru via migrasi additif v3→v4 |
| 8 | CRUD pelanggan, riwayat pembayaran, filter utang, pembayaran atomik | `@Transaction` |
| 9 | Laporan dengan grafik, terlaris, kasir, piutang, periode bebas | Perhitungan dari data aktual, transaksi CANCELLED dikecualikan |
| 10 | Shift kas + pengeluaran dengan tanggal & audit | Entity sudah ada; tambah operasi repository |
| 11 | Printer: reprint transaksi mana pun, ukuran kertas persist | SettingsManager + daftar transaksi |
| 12 | Backup/restore aman (checkpoint WAL, validasi, konfirmasi, reset repo) | `PRAGMA wal_checkpoint`, AppModule.clear() |
| 13 | Google Sync tetap Coming Soon (halaman informasi) | Tidak ada implementasi cloud/Firebase |
| 14 | Session & role guard pada navigasi + business logic | SessionManager; `requireOwner()` untuk aksi sensitif |
| 15 | Hilangkan destructive migration; migrasi additif v4; uji | `addMigrations`, `exportSchema = true` |
| 16 | Format util terpusat, IO di repository, loading/error/empty state | Kurangi recomposition |
| 17 | Build + test + APK | `gradlew assembleDebug/assembleRelease` |

## 6. Keputusan

- **Tidak** mengganti Kotlin/Compose/Room.
- **Tidak** menambah Firebase/cloud; Google Sync tetap placeholder.
- Semua perubahan skema bersifat **additif** dan melalui migrasi Room eksplisit.
- Fitur lama tidak dihapus; bila belum bisa diimplementasikan penuh, diberi status Coming Soon yang jujur.
