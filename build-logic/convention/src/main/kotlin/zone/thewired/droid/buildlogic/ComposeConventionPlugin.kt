package zone.thewired.droid.buildlogic

import com.android.build.api.dsl.CommonExtension
import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * `wired.compose`: Jetpack Compose for an Android module, plus the
 * Robolectric and Roborazzi setup its screenshot tests need, and
 * core/composetesting, whose `WiredComposeRule` every Compose test uses.
 * Apply it after `wired.android.application` or `wired.android.library`.
 */
class ComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val isComposeTesting = path == COMPOSE_TESTING
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
            pluginManager.apply("io.github.takahirom.roborazzi")
            extensions.getByType(CommonExtension::class.java).buildFeatures.compose = true
            extensions.configure<RoborazziExtension> {
                // Screenshots are build output, never part of the source tree: the gate re-records
                // them so a screen that fails to render fails the build.
                outputDir.set(layout.buildDirectory.dir("outputs/roborazzi"))
            }
            dependencies {
                val bom = platform(library("compose-bom"))
                add("implementation", bom)
                add("testImplementation", bom)
                add("testRuntimeOnly", library("robolectric"))
                add("testImplementation", library("androidx-test-junit"))
                add("debugRuntimeOnly", library("compose-ui-test-manifest"))
                add("debugImplementation", library("compose-ui-tooling"))
                // The rule's own module declares the Compose test library itself, takes no screenshots
                // and configures no Robolectric graphics.
                if (!isComposeTesting) {
                    add("testImplementation", library("robolectric-annotations"))
                    add("testImplementation", library("roborazzi"))
                    add("testImplementation", project(COMPOSE_TESTING))
                }
            }
        }
    }

    private companion object {
        /** The module that holds `WiredComposeRule`. */
        const val COMPOSE_TESTING = ":core:composetesting"
    }
}
