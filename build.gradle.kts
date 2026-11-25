plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Values consumed by the pinned upstream Bcore Android library build.
extra["compileSdkVersion"] = 37
extra["minSdk"] = 30
