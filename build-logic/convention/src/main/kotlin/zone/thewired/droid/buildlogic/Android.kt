package zone.thewired.droid.buildlogic

import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.Lint
import org.gradle.api.JavaVersion
import org.gradle.api.Project

/** SDK levels, build-tools version, Java level and unit-test settings shared by the app and every Android library. */
internal fun Project.configureAndroid(android: CommonExtension) {
    android.apply {
        buildToolsVersion = versionString("sdk-build-tools")
        compileSdk {
            version = release(versionInt("sdk-compile")) { minorApiLevel = versionInt("sdk-compile-minor") }
        }
        defaultConfig.minSdk = versionInt("sdk-min")
        compileOptions.sourceCompatibility = JavaVersion.toVersion(versionInt("jdk"))
        compileOptions.targetCompatibility = JavaVersion.toVersion(versionInt("jdk"))
        testOptions.unitTests.isIncludeAndroidResources = true
        testOptions.unitTests.isReturnDefaultValues = false
        lint.configureStrict(this@configureAndroid)
    }
}

/**
 * Android Lint at its strictest: every check on, every warning an error, test
 * sources included, and no baseline file. config/lint/lint.xml only silences
 * the checks that need the network (version lookups), which would make the
 * gate flaky.
 */
internal fun Lint.configureStrict(project: Project) {
    abortOnError = true
    warningsAsErrors = true
    checkAllWarnings = true
    checkTestSources = true
    checkGeneratedSources = false
    lintConfig = project.rootProject.file("config/lint/lint.xml")
    htmlReport = false
    xmlReport = false
    sarifReport = false
    textReport = true
    textOutput = java.io.File("stdout")
}
