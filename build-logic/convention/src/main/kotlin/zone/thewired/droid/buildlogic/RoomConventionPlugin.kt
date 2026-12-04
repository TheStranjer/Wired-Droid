package zone.thewired.droid.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * `wired.room`: the Room database compiler (KSP, never kapt) for an Android module. The module declares
 * `androidx-room-runtime` itself, as `api` or `implementation`, whichever its public types need.
 */
class RoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.google.devtools.ksp")
            dependencies {
                add("ksp", library("androidx-room-compiler"))
            }
        }
    }
}
