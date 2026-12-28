plugins {
    id("com.android.application")
    id("com.chaquo.python")
}

android {
    namespace = "com.gameforge.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gameforge.studio"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "0.2.1"

        // Chaquopy 17.2 + Python 3.12 supports 64-bit Android ABIs.
        // This build is optimized for modern ARM64 phones such as Moto G06.
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
    }
}

chaquopy {
    defaultConfig {
        version = "3.12"
        pip {
            install("numpy==1.26.2")
            install("Pillow==10.1.0")
        }
    }
}

dependencies {
    implementation("androidx.core:core:1.13.1")
}
