plugins {
    alias(libs.plugins.vigilant.android.library)
    alias(libs.plugins.vigilant.android.compose)
}

dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.material3)
    api(libs.compose.foundation)
    implementation(projects.core.model)
}

dependencies {
    implementation(libs.paging.compose)
}
