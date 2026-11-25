plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.loopguy.privatespace.blackboxprototype"
    compileSdk = 37
    ndkVersion = "29.0.13846066"

    defaultConfig {
        applicationId = "com.loopguy.privatespace.blackboxprototype"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0-blackbox-prototype"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(project(":Bcore"))
}
