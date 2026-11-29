package zone.thewired.droid.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmCompilerOptions
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

/**
 * Kotlin settings every module shares: the pinned JDK toolchain, every
 * compiler warning an error, and (for libraries) explicit API mode.
 */
internal fun Project.configureKotlin(explicitApi: Boolean) {
    extensions.configure(KotlinBaseExtension::class.java) {
        jvmToolchain(versionInt("jdk"))
        if (explicitApi) explicitApi()
    }
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions {
            allWarningsAsErrors.set(true)
            freeCompilerArgs.addAll(
                "-Xconsistent-data-class-copy-visibility",
                "-Xreturn-value-checker=full",
            )
            if (this is KotlinJvmCompilerOptions) {
                jvmTarget.set(JvmTarget.fromTarget(versionInt("jdk").toString()))
            }
        }
    }
    configurations.configureEach { failOnUnpinnedVersions() }
}

/** No dynamic (`1.+`) or changing (SNAPSHOT) versions anywhere in the build. */
private fun Configuration.failOnUnpinnedVersions() {
    resolutionStrategy {
        failOnDynamicVersions()
        failOnChangingVersions()
    }
}
