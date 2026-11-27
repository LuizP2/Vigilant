plugins {
    alias(libs.plugins.vigilant.android.library)
    alias(libs.plugins.vigilant.hilt)
}

dependencies {
    api(projects.core.model)
    api(projects.core.data)
    implementation(projects.core.common)
    implementation(projects.core.system)
}
