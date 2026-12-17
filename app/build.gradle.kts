plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    // The application ID is permanent once you publish. Change it before your first upload if you want another one.
    namespace = "com.crab4u.carryover"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.crab4u.carryover"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    // On GitHub, the release key comes from the repository's Secrets (see .github/workflows/release.yml).
    // In Android Studio, use Build → Generate Signed App Bundle or APK instead.
    val keystore = System.getenv("CARRYOVER_KEYSTORE")
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("CARRYOVER_STORE_PASSWORD")
                keyAlias = System.getenv("CARRYOVER_KEY_ALIAS")
                keyPassword = System.getenv("CARRYOVER_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// No third-party libraries: the app uses only the Android framework, so it has no trackers and no network access.
dependencies {}
