plugins {
    alias(libs.plugins.vigilant.android.library)
    alias(libs.plugins.vigilant.hilt)
}

// Fakes for every system port + Hilt test modules. Only ever a test dependency.
dependencies {
    api(projects.core.model)
    api(projects.core.common)
    api(projects.core.system)
    api(projects.core.database)
    api(projects.core.update)
    api(libs.hilt.android.testing)
    api(libs.junit)
    api(libs.truth)
    api(libs.kotlinx.coroutines.test)
    api(libs.robolectric)
}
