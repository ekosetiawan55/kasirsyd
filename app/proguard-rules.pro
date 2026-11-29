# Aturan ProGuard untuk build release.
# Minifikasi saat ini dinonaktifkan (isMinifyEnabled = false),
# tetapi file ini tetap diperlukan karena dirujuk di build.gradle.kts.

# Simpan nama kelas yang dipakai Room / Kotlin reflection jika minifikasi aktif.
-keep class com.poskelontong.app.data.local.** { *; }
-keep class com.poskelontong.app.BuildConfig { *; }

# Compose & Kotlin coroutines
-dontwarn kotlinx.coroutines.**
-dontwarn androidx.compose.**
