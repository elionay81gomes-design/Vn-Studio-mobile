plugins {
    id("com.android.application")
}

android {
    namespace = "com.vnstudio.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.vnstudio.mobile"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    androidResources {
        // Keep PCM WAV loops directly streamable from Android assets.
        noCompress += "wav"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}
