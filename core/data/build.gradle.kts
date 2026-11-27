plugins {
    alias(libs.plugins.vigilant.android.library)
    alias(libs.plugins.vigilant.hilt)
}

dependencies {
    api(projects.core.model)
    api(libs.paging.common)
    implementation(projects.core.common)
    implementation(projects.core.system)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
}
