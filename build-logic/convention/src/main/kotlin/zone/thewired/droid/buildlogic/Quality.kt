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
 *
 * detekt analyses one file at a time: its parallel mode races inside the
 * type-resolving analysis of the 2.0 alphas and crashes at random on files
 * that analyse cleanly alone (an ArrayIndexOutOfBoundsException from a
 * worker), which turns the gate red without any finding. Gradle still runs
 * the modules' detekt tasks side by side.
 */
internal fun Project.configureQuality() {
    pluginManager.apply("dev.detekt")
    pluginManager.apply("org.jetbrains.kotlinx.kover")
    pluginManager.apply("com.autonomousapps.dependency-analysis")

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        allRules.set(true)
        parallel.set(false)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        basePath.set(rootProject.layout.projectDirectory)
    }
    dependencies {
        add("detektPlugins", library("detekt-compose-rules"))
    }
}
