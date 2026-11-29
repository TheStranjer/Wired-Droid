package zone.thewired.droid.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * `wired.kotlin.library`: a pure Kotlin/JVM module with no Android
 * dependency (models, protocol logic). Android Lint still runs on it
 * through `:app`'s dependency check.
 */
class KotlinLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            pluginManager.apply("com.android.lint")
            configureKotlin(explicitApi = true)
            configureQuality()
            addUnitTestDependencies()
        }
    }
}
