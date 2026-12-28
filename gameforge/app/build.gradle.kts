plugins {
    id("com.android.application")
    id("com.chaquo.python")
}
android {
    namespace = "com.gameforge.mobile"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.gameforge.mobile"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
chaquopy {
    defaultConfig {
        version = "3.10"
        pip {
            install("numpy")
            install("scipy")
            install("pandas")
            install("matplotlib")
            install("Pillow")
            install("sympy")
            install("requests")
            install("scikit-learn")
            install("opencv-python")
            install("statsmodels")
        }
    }
}
