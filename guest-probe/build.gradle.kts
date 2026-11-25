plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.loopguy.privatespace.guestprobe"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.loopguy.privatespace.guestprobe"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
