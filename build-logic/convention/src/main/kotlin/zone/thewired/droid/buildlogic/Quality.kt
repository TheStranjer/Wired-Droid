package zone.thewired.droid.buildlogic

import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * The static checks every module carries: detekt with every rule switched on
 * (config/detekt/detekt.yml only tunes thresholds and turns off rules that
 * contradict each other or ktlint), the Compose rules for detekt, Kover
 * coverage, and the dependency analysis.
 */
internal fun Project.configureQuality() {
    pluginManager.apply("dev.detekt")
    pluginManager.apply("org.jetbrains.kotlinx.kover")
    pluginManager.apply("com.autonomousapps.dependency-analysis")

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        allRules.set(true)
        parallel.set(true)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        basePath.set(rootProject.layout.projectDirectory)
    }
    dependencies {
        add("detektPlugins", library("detekt-compose-rules"))
    }
}
