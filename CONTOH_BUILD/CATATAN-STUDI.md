# Catatan studi aplikasi referensi

Ringkasan observasi statis terhadap berkas yang tersedia di workspace
(`/mnt/sdcard/PROJEK-OPENCODE/KALENDER-REA`). Ini **bukan** dekompilasi penuh dan
tidak dipakai sebagai sumber kode proyek ini.

## Berkas yang diperiksa

- `Kalender Indonesia_1.0.48.apks`, `base.apk`, `split_config.arm64_v8a.apk`, `split_config.xxhdpi.apk`
- `kalender-mod/output/Kalender-Indonesia_1.0.48_noads.apk` (hasil modifikasi bebas iklan)

Metode: `apktool d` terhadap APK bebas iklan → `AndroidManifest.xml`, `res/values/strings.xml`,
`res/menu/menu_main.xml`, dan daftar direktori `res/`. Tidak ada kode yang dijalankan.

## Hasil observasi

- Paket aplikasi: `asyncbyte.kalendar.calendar`, versi 1.0.48, target/compile SDK 36.
- Aktivitas utama: `MainActivityNoteList`; aktivitas lain: `SettingsActivity2`,
  `NoteActivity2`, `NoteAlarmListActivity`, `TimerActivity`, `StopwatchActivity`,
  `QuoteActivity`, `CountDayActivity`, `BuyProActivity`, `HTMLViewerActivity`,
  `InputNoteActivity`, `AppListActivity`.
- Fitur yang terlihat dari manifest/string: kalender bulanan dan tahunan, opsi
  "Kalender bulan" dan "Pasaran Jawa", catatan dengan alarm/pengingat,
  kutipan hari ini, hitung hari, timer, stopwatch, pengaturan, backup Google Drive,
  dan menu "Versi Pro (Bebas Iklan)".
- Menu utama reference: `Pengaturan`, `Versi Pro (Bebas Iklan)`, `Privacy Option`
  (disembunyikan), `Beri Rating`.
- Referensi iklan masih tertinggal sebagai string pada APK mod (`banner_ad_unit_id*`,
  `kal_id_inter_ad_unit_id`, `watermark_label_prefix` = "AdMob - "), walaupun unit
  iklannya sudah dihapus pada hasil modifikasi.
- Izin/reference lainnya: `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`,
  `RECEIVE_BOOT_COMPLETED`, `USE_BIOMETRIC`, Google Play services/credentials, WorkManager.

## Keputusan desain proyek ini

Proyek `calender-indonesia` **ditulis ulang dari nol** dengan ruang lingkup yang sengaja
lebih kecil dan tanpa ketergantungan pihak ketiga:

- Tidak memakai AdMob, Google Play services, Firebase, WorkManager, atau AndroidX.
- Tidak menyalin package name, resource, atau smali aplikasi referensi.
- Fokus awal sesuai permintaan: kalender + Hijriah + Pasaran + libur + catatan lokal.
  Menu **Cek Update** awalnya placeholder, sekarang terhubung ke GitHub Release
  `Syuhadak27/kalender-indonesia` (v1.1.0).
- Identitas visual sengaja dibuat berbeda dari referensi: tema gelap "edisi malam"
  (navy + amber), kartu melengkung, dan hierarki header yang bukan tiruan referensi.
- Ikon aplikasi berasal dari `icon.png` milik pengguna (root proyek), bukan dari APK referensi.
- Interaksi revisi: geser kiri/kanan untuk pindah bulan, panel catatan tersembunyi
  sampai diminta, dan ringkasan tanggal merah bulanan ala tanggalan fisik.
- Revisi berikutnya: fitur "Lompat ke Tahun" (grid 20 tahun), layout edge-to-edge
  yang memenuhi layar hingga ke area ikon status bar, update checker GitHub Release,
  dan pilihan tema Auto/Terang/Gelap (v1.2.0).
- Build lokal memakai Gradle wrapper; build CI memakai GitHub Actions dengan APK release
  yang ditandatangani keystore proyek.
- Informasi tambahan (dikoreksi): referensi memakai array pasaran
  `[Wage, Kliwon, Legi, Pahing, Pon]` dengan epoch 1970-01-01 = Wage dan indeks
  `epochDay % 5`. Ini cocok dengan anchor Wikipedia "1 Januari 2001 = Senin Paing".
  Jadi 17 Agustus 1945 = Jumat **Legi**, 28 November 2026 = Sabtu **Wage**.

## Batasan

- Hanya manifest, string, dan menu yang dibaca; dekompilasi smali tidak ditelaah
  sampai ke logika tiap metode.
- Tanggal Hijriah/libur di aplikasi ini adalah perkiraan; tidak menjamin kesesuaian
  dengan penetapan resmi pemerintah.
