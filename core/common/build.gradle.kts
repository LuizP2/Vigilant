plugins {
    alias(libs.plugins.vigilant.android.library)
    alias(libs.plugins.vigilant.hilt)
}

dependencies {
    api(libs.kotlinx.coroutines.android)
    api(libs.javax.inject)
}
