package zone.thewired.droid.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * `wired.serialization`: the kotlinx.serialization compiler plugin (never Gson
 * or Moshi). Modules add `kotlinx-serialization-core` or `-json` themselves,
 * whichever they use.
 */
class SerializationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
        }
    }
}
