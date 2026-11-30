# Kalender Nusantara

Kalender Indonesia **tanpa iklan, tanpa analytics, tanpa pelacakan**, dibangun dari awal
sebagai versi alternatif setelah mempelajari aplikasi kalender Indonesia yang sudah
dimodifikasi bebas iklan. Lihat [CATATAN-STUDI.md](CATATAN-STUDI.md) untuk ringkasan hasil
studi terhadap aplikasi referensi.

> Implementasi ini **tidak menyalin kode, aset, atau paket** aplikasi referensi.
> Semua kode di sini ditulis ulang dan hanya memakai API Android bawaan.

## Fitur saat ini

- Kalender bulanan (Minggu → Sabtu): tombol prev/next, dialog pemilih bulan–tahun,
  tombol "Hari ini", dan **geser kiri/kanan pada grid** untuk pindah bulan.
- **Lompat ke Tahun** (menu ⋮): grid 20 tahun dengan navigasi dekade; memilih tahun
  langsung membuka bulan yang sedang dilihat pada tahun itu.
- Pindah bulan memakai animasi geser + fade yang halus; data sel dihitung sekali per
  bulan dan di-cache, sehingga scroll/fling ringan (tidak ada hitung Hijriah/libur
  berulang di `getView`). Swipe cepat berturut-turut tetap responsif.
- Tanggal **Hijriah** (perkiraan sistem Umm al-Qura via `java.time.HijrahDate`).
- **Pasaran Jawa** (Wage, Kliwon, Legi, Pahing, Pon; epoch 1970-01-01 = Wage),
  sama dengan konvensi aplikasi referensi. Mis. 1 Jan 2001 = Pahing, 28 Nov 2026 = Wage.
- Penanda **hari libur nasional** (tetap + berbasis Hijriah + Imlek 2025—2030) dan
  **ringkasan tanggal merah sebulan penuh** di bawah grid, menyerupai tanggalan fisik.
- Layar utama sengaja bersih: **tidak ada kartu detail tanggal** dan tidak ada teks
  keterangan legenda. Detail tanggal + catatan muncul dalam **dialog saat tanggal
  diklik**. Catatan tersimpan lokal di SharedPreferences, memakai warna biru khusus
  (titik penanda & editor). Tidak ada tombol hapus; kosongkan teks lalu Simpan.
- Pengaturan untuk menyembunyikan Hijriah / Pasaran / libur.
- Menu **Cek Update** → mengambil rilis terbaru dari GitHub API; jika ada versi baru,
  tombol **Unduh & pasang** langsung mengunduh APK aset rilis dan memasangnya.
- **Tema: Auto / Terang / Gelap** — pengaturan ⋮ → Pengaturan → "Tema aplikasi".
  Auto mengikuti mode sistem; Gelap = "edisi malam" navy + amber; Terang = kream
  hangat dengan aksen amber. Palet terang ada di `values/colors.xml`, gelap di
  `values-night/colors.xml`; perubahan langsung diterapkan tanpa restart. Mode Auto
  selalu mengembalikan `uiMode` ke nilai sistem (bukan mode terakhir yang dipilih),
  jadi tidak ada tumpang tindih antar tema.
- Layout **edge-to-edge**: background header memenuhi layar dan masuk ke bawah status
  bar (ikon sinyal/baterai/jam); konten paling bawah diberi padding insets supaya
  tidak tertutup navigation bar. Berlaku juga di halaman Pengaturan.
- Ikon aplikasi memakai `icon.png` dari root proyek, di-resize ke folder mipmap
  mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi. Ukuran APK release < 1 MB.

Semua tanggal Hijriah dan libur berbasis Hijriah bersifat **perkiraan (hisab)**;
penetapan resmi pemerintah dapat berbeda karena rukyah/hisab.

## Cek Update

Menu ⋮ → **Cek Update** melakukan permintaan ke:

```
https://api.github.com/repos/Syuhadak27/kalender-indonesia/releases/latest
```

`UpdateChecker.java` memakai `HttpURLConnection` (tanpa library), membaca `tag_name`,
`html_url`, `name`, `body`, dan `browser_download_url` aset `.apk`, lalu membandingkan
versi rilis dengan `versionName` aplikasi. Jika lebih baru, muncul dialog **Update
tersedia** dengan tombol **Unduh & pasang** (mengunduh APK ke cache lalu langsung
memanggil installer sistem lewat `ApkFileProvider`) dan tombol cadangan **Buka halaman
rilis**. Jika belum ada izin memasang dari sumber tidak dikenal, aplikasi mengarahkan
ke Pengaturan lalu melanjutkan pemasangan. Izin `INTERNET` dan
`REQUEST_INSTALL_PACKAGES` dideklarasikan untuk alur ini.

## Build lokal di mesin ini

Butuh JDK 17+ dan Android SDK dengan **platform 36** serta **build-tools 36.0.0**.
Di mesin ini SDK ada di `/data/data/com.termux/files/home/android-sdk` dan sudah ditulis
di `local.properties` (file ini sengaja tidak masuk git).

```bash
cd calender-indonesia
bash gradlew assembleDebug        # gunakan "bash gradlew" bila bit eksekutif tidak didukung FS
# atau: ./gradlew assembleDebug    # di filesystem normal
```

Hasil:
- Debug: `app/build/outputs/apk/debug/app-debug.apk` (kunci debug).
- Release: `app/build/outputs/apk/release/app-release.apk` (ditandatangani keystore proyek).

```bash
bash build-local.sh assembleRelease   # APK release signed
bash build-local.sh clean
```

## Keystore & signing

Keystore dibuatkan di `app/keystore/kalender-nusantara.jks`:

- Alias: `kalender`
- Store password: `nusantara2026`
- Key password: `nusantara2026`
- Certificate: `CN=Kalender Nusantara, OU=Personal Build, ..., C=ID`
- SHA-256 sertifikat: `864b2954...d02616` (lihat `keytool -list -v`)

Kredensial tersimpan di `app/keystore/signing.properties` dan dibaca oleh
`app/build.gradle`. File `.jks` dikecualikan oleh `.gitignore`, lalu dikecualikan balik
dengan `!app/keystore/kalender-nusantara.jks` supaya ikut repo dan CI bisa menandatangani.

> Catatan: karena password ikut repo, ini cocok untuk pemakaian pribadi. Untuk repo
> publik, pindahkan `storePassword`/`keyPassword` ke GitHub Secrets dan baca dari
> environment variable di `build.gradle`.

Verifikasi tanda tangan:

```bash
<sdk>/build-tools/36.0.0/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

Catatan: di mount FUSE/SDCard tertentu bit eksekutif tidak bisa diubah, sehingga
`./gradlew` bisa gagal dengan "Permission denied". Jalankan lewat `bash gradlew`
seperti contoh di atas.

## Build via GitHub Actions

Workflow `.github/workflows/build.yml` otomatis jalan pada push/PR ke `main` atau `master`,
dan bisa dijalankan manual lewat tab **Actions → Run workflow**. Langkahnya: checkout,
setup JDK 21, setup Android SDK + platform 36, `./gradlew assembleRelease`, lalu mengunggah
`app-release.apk` yang sudah ditandatangani keystore proyek sebagai artifact.

## Struktur

```
app/src/main/java/id/nusantara/kalender/
  MainActivity.java     UI kalender, navigasi, menu, dialog
  DayAdapter.java       sel tanggal pada GridView
  CalendarData.java     Hijriah, Pasaran Jawa, libur, format tanggal
  Prefs.java            SharedPreferences (catatan + pengaturan)
  UpdateChecker.java    placeholder "coming soon" untuk GitHub Release
  SettingsActivity.java pengaturan tampilan
app/src/main/res/       layout, drawable, menu, string, tema
.github/workflows/      build CI
```

## Versi

`versionCode 9` / `versionName 1.8.0` (di `app/build.gradle`) — rilis GitHub `v1.8.0`.
Build lokal tidak dipakai lagi; APK release dihasilkan oleh GitHub Actions.
