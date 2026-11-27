plugins {
    alias(libs.plugins.vigilant.android.library)
    alias(libs.plugins.vigilant.hilt)
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.domain)
    implementation(projects.core.system)
    implementation(projects.core.update)
    implementation(libs.androidx.core.ktx)
    implementation(libs.lifecycle.service)
    api(libs.work.runtime)
    api(libs.hilt.work)
    ksp(libs.hilt.androidx.compiler)
}
