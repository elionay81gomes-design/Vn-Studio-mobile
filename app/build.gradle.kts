plugins {
    id("com.android.application")
}

android {
    namespace = "com.vnstudio.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.vnstudio.mobile.samples"
        minSdk = 23
        targetSdk = 35
        versionCode = 6
        versionName = "0.3.1"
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
        debug {
            isDebuggable = true
        }
        release {
            isMinifyEnabled = false
            isDebuggable = false
            // Temporary CI signing for sideload review only.
            // Replace with a privately managed release key before public distribution.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}
