package zone.thewired.droid.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** `wired.hilt`: Hilt dependency injection (KSP, never kapt) for an Android module. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.google.devtools.ksp")
            pluginManager.apply("com.google.dagger.hilt.android")
            dependencies {
                add("implementation", library("hilt-android"))
                add("ksp", library("hilt-compiler"))
                add("testImplementation", library("hilt-android-testing"))
                add("kspTest", library("hilt-compiler"))
            }
        }
    }
}
