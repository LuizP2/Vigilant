plugins {
    alias(libs.plugins.vigilant.android.feature)
}

dependencies {
    implementation(libs.paging.compose)
    implementation(projects.core.update)
}
dependencies { implementation(libs.androidx.activity.compose) }
