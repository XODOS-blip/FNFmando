plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.raulersito.fnfmando"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.raulersito.fnfmando"
        minSdk = 28
        targetSdk = 34
        versionCode = 2
        versionName = "2.0-gamepad"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
