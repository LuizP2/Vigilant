plugins {
    alias(libs.plugins.vigilant.android.library)
    alias(libs.plugins.vigilant.hilt)
}

android {
    buildFeatures.aidl = true
}

dependencies {
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(libs.androidx.core.ktx)
}
