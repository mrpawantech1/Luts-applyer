plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.lutapply"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.lutapply"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // FFmpegKit multiple ABIs support karta hai — APK thoda bada hoga
    // Agar chaho toh specific ABI ke liye filter laga sakte ho
    // defaultConfig.ndk { abiFilters += listOf("arm64-v8a") }
}

dependencies {
    // AndroidX Core
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.activity:activity-ktx:1.9.3")

    // Coroutines + Lifecycle (lifecycleScope ke liye zaroori)
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // FFmpegKit (maintained fork, FFmpeg n8.1.2 base)
    // Package name same hai: com.arthenica.ffmpegkit.FFmpegKit
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-full:8.1.7")

    // ⚠️ FALLBACK: Agar upar wali dependency resolve na ho,
    // toh isse replace kar dena (purana official, proven):
    // implementation("com.arthenica:ffmpeg-kit-full:6.0-2")
}
