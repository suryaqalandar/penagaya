import java.time.Duration
import com.android.build.api.dsl.ApplicationExtension
import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.symbol.processing)
}

configure<ApplicationExtension> {
    namespace = "com.penagaya"
    // Compose 2026.12 butuh API 37.1+ untuk kompilasi (targetSdk tetap 36, perilaku aplikasi tidak berubah)
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

        defaultConfig {
        applicationId = "com.penagaya"
        minSdk = 26
        targetSdk = 36
        versionCode = 9
        versionName = "3.2.1"
        // Hanya build_type=release-uji yang menyalakannya; rilis dan debug selalu false. Dipakai untuk mencoba pemberitahuan pembaruan.
        buildConfigField("boolean", "UJI", (System.getenv("PENAGAYA_UJI") == "true").toString())

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        // Support for Android 15+ compatibility
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        // Kunci debug tetap yang disimpan di repo. Tanpa ini setiap build debug di
        // GitHub Actions memakai kunci acak, sehingga APK debug tidak bisa saling menimpa.
        // Kunci ini hanya untuk build debug dan bukan rahasia.
        getByName("debug") {
            storeFile = rootProject.file("app/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_FILE")
            if (!keystorePath.isNullOrBlank()) {
                val keystoreFile = File(keystorePath)
                if (keystoreFile.exists()) {
                    storeFile = keystoreFile
                    storePassword = System.getenv("KEYSTORE_PASSWORD")
                    keyAlias = System.getenv("KEY_ALIAS")
                    keyPassword = System.getenv("KEY_PASSWORD")
                }
            }
        }
    }

    buildTypes {
        release {
            val releaseSigning = signingConfigs.findByName("release")
            if (releaseSigning?.storeFile != null) {
                signingConfig = releaseSigning
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Additional optimizations
            isDebuggable = false
            isJniDebuggable = false
            isPseudoLocalesEnabled = false
        }
        debug {
            // APK debug terpasang sebagai aplikasi terpisah ("Penagaya Debug")
            // sehingga tidak menimpa APK rilis dan datanya pun terpisah.
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
            isShrinkResources = false
            isDebuggable = true
        }
    }
    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a")
            isUniversalApk = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    


    bundle {
        language {
            enableSplit = false
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Tes tangkapan layar (Robolectric) butuh resource Android
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "3g"
                // Tes yang macet dihentikan (bukan menggantung 40 menit) dan namanya terlihat di log
                it.timeout.set(Duration.ofMinutes(12))
                it.testLogging { events("started", "failed") }
            }
        }
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
        packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/native-image/reflect-config.json"
            excludes += "META-INF/native-image/resource-config.json"
            pickFirsts += "META-INF/io.netty.versions.properties"
            excludes += setOf("lib/armeabi/*", "lib/mips/*")
            excludes += setOf("**/mipmap-mdpi/*", "**/mipmap-hdpi/*", "**/mipmap-xxxhdpi/*")
        }
        jniLibs {
            excludes += setOf("lib/armeabi/*", "lib/mips/*")
        }
    }
}

dependencies {
    // Semua versi diatur di gradle/libs.versions.toml

    implementation(libs.androidx.webkit)
    implementation(libs.androidx.browser) // memilih folder Drive di tab Chrome
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Compose (versi dari BOM)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.runtime.livedata) // observeAsState (zoom kamera)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // CameraX
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.extensions)
    implementation(libs.androidx.exifinterface)

    // Lokasi
    implementation(libs.play.services.location)
    // Izin Google untuk membuat folder di Drive (util/FolderDrive.kt)
    implementation(libs.play.services.auth)

    // Ekspor PDF (iText, modul seperlunya)
    implementation(libs.itext.kernel)
    implementation(libs.itext.io)
    implementation(libs.itext.layout)

    // Ekspor Word

    implementation(libs.gson)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation(libs.androidx.datastore.preferences)

    // Tes unit + tangkapan layar (Robolectric + Compose test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(libs.androidx.junit.ktx)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}