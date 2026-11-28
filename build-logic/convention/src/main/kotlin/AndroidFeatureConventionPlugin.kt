import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** A feature = UI module: compose + hilt + navigation + the core layers it may touch. */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("vigilant.android.library")
        pluginManager.apply("vigilant.android.compose")
        pluginManager.apply("vigilant.hilt")
        pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
        dependencies {
            add("implementation", project(":core:model"))
            add("implementation", project(":core:common"))
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:designsystem"))
            add("implementation", libs.lib("hilt-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("navigation-compose"))
            add("implementation", libs.lib("lifecycle-runtime-compose"))
            add("implementation", libs.lib("lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("kotlinx-serialization-json"))
        }
    }
}
