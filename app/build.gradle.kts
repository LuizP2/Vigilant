plugins {
    alias(libs.plugins.vigilant.android.application)
    alias(libs.plugins.vigilant.android.compose)
    alias(libs.plugins.vigilant.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.vigilant.app"
    defaultConfig {
        applicationId = "com.vigilant"
        versionCode = 2
        versionName = "1.1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Debug-signed so `assembleRelease` produces an installable APK out of the box; swap for a real keystore.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(projects.core.monitor)
    implementation(projects.feature.processes)
    implementation(projects.feature.details)
    implementation(projects.feature.startup)
    implementation(projects.feature.settings)
    implementation(projects.feature.presets)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.hilt.work)
    ksp(libs.hilt.androidx.compiler)

    // Screenshot tests (Robolectric + Roborazzi): `gradle :app:recordRoborazziDebug`
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.paging.compose)
    testImplementation(projects.core.model)
    debugImplementation(libs.compose.ui.test.manifest)
}
