import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp") version "1.9.22-1.0.17"
}

android {
    namespace = "com.poskelontong.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.poskelontong.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 22
        versionName = "1.3.6"

        // BuildConfig untuk konfigurasi lisensi dan admin WhatsApp.
        // Mode testing internal: nilai ikut di-commit di repo.
        buildConfigField("String", "LICENSE_URL", "\"https://raw.githubusercontent.com/Syuhadak27/kasir/master/licenses.json\"")
        // Endpoint klaim trial (Cloudflare Worker + D1). Ganti dengan URL worker Anda.
        buildConfigField("String", "TRIAL_API_URL", "\"https://pos-trial-api.<your-subdomain>.workers.dev/trial/claim\"")
        buildConfigField("String", "ADMIN_WA", "\"6285933678605\"")
        buildConfigField("String", "UPDATE_API", "\"https://api.github.com/repos/Syuhadak27/kasir/releases/latest\"")

    }

    // Mode testing internal: keystore & kredensial ikut di-commit ke repo.
    // Baca dari keystore.properties di root project.
    var releaseStoreFile: java.io.File? = null
    var releaseStorePassword: String? = null
    var releaseKeyAlias: String? = "poskelontong"
    var releaseKeyPassword: String? = null

    val keystorePropsFile = rootProject.file("keystore.properties")
    if (keystorePropsFile.exists()) {
        val keystoreProps = Properties()
        keystoreProps.load(FileInputStream(keystorePropsFile))
        val storeFileName = keystoreProps.getProperty("storeFile") ?: "release.keystore"
        releaseStorePassword = keystoreProps.getProperty("storePassword")
        releaseKeyAlias = keystoreProps.getProperty("keyAlias") ?: releaseKeyAlias
        releaseKeyPassword = keystoreProps.getProperty("keyPassword")
        val candidateKeystore = rootProject.file(storeFileName)
        if (candidateKeystore.exists() && !releaseStorePassword.isNullOrBlank()) {
            releaseStoreFile = candidateKeystore
        }
    }
    val hasReleaseSigning = releaseStoreFile != null
    val releaseSigningConfig = signingConfigs.create("release") {
        if (hasReleaseSigning) {
            storeFile = releaseStoreFile
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Hanya pakai signing config jika keystore tersedia.
            // Jika tidak ada, APK release tetap bisa di-build (unsigned) untuk keperluan demo.
            if (hasReleaseSigning) {
                signingConfig = releaseSigningConfig
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.10"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets {
        getByName("main") {
            res.srcDirs("src/main/res")
        }
    }

}

// Simpan skema Room untuk audit & pengujian migrasi.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.00")
    val navigationVersion = "2.7.7"
    val roomVersion = "2.6.1"
    val lifecycleVersion = "2.8.2"
    val coilVersion = "2.7.0"

    implementation(composeBom)

    // Compose
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.compose.runtime:runtime-livedata")
    implementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycleVersion")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:$lifecycleVersion")

    // Navigation
    implementation("androidx.navigation:navigation-compose:$navigationVersion")

    // Room
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Coil image loading
    implementation("io.coil-kt:coil-compose:$coilVersion")

    // Bluetooth (androidx)
    implementation("androidx.core:core-ktx:1.12.0")

    // CameraX + ML Kit untuk scan barcode/QR
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.mlkit:barcode-scanning:17.2.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}