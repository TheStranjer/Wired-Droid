package zone.thewired.droid.buildlogic

import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

/** The `libs` version catalog (gradle/libs.versions.toml). */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/** A library alias from the catalog, e.g. `library("compose-bom")`. */
internal fun Project.library(alias: String): Provider<MinimalExternalModuleDependency> =
    libs.findLibrary(alias).orElseThrow { IllegalArgumentException("No library '$alias' in libs.versions.toml") }

/** A version from the catalog as a string, e.g. `versionString("sdk-build-tools")`. */
internal fun Project.versionString(alias: String): String =
    libs
        .findVersion(alias)
        .orElseThrow { IllegalArgumentException("No version '$alias'") }
        .requiredVersion

/** A version from the catalog as an Int, e.g. `versionInt("sdk-min")`. */
internal fun Project.versionInt(alias: String): Int = versionString(alias).toInt()
