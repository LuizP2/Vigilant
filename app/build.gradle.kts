import java.util.Properties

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
        versionCode = 14
        versionName = "1.10.0"
        // Releases are fetched from this GitHub repo; override with -Pvigilant.updateRepo=owner/repo
        val updateRepo = (project.findProperty("vigilant.updateRepo") as String?) ?: "LuizP2/Vigilant"
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
    }
    buildFeatures.buildConfig = true
    // Release key: keystore.properties locally, or VIGILANT_* env vars in CI. Falls back to debug signing.
    val signing = Properties().apply {
        rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
    }
    fun secret(key: String, env: String): String? = signing.getProperty(key) ?: System.getenv(env)
    val releaseStore = secret("storeFile", "VIGILANT_KEYSTORE")?.let(::file)?.takeIf { it.exists() }
    signingConfigs {
        if (releaseStore != null) create("release") {
            storeFile = releaseStore
            storePassword = secret("storePassword", "VIGILANT_STORE_PASSWORD")
            keyAlias = secret("keyAlias", "VIGILANT_KEY_ALIAS")
            keyPassword = secret("keyPassword", "VIGILANT_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(projects.core.monitor)
    implementation(projects.core.update)
    implementation(projects.feature.processes)
    implementation(projects.feature.details)
    implementation(projects.feature.startup)
    implementation(projects.feature.settings)
    implementation(projects.feature.presets)
    implementation(projects.feature.storage)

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

    // Integration tests: real Hilt graph + Room + DataStore, fake Android system ports.
    testImplementation(projects.core.testing)
    testImplementation(projects.core.datastore)
    testImplementation(libs.datastore.preferences)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)
    testImplementation(libs.paging.testing)
    kspTest(libs.hilt.compiler)
}
