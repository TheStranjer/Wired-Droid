package zone.thewired.droid.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HasHostTestsBuilder
import com.android.build.api.variant.HostTestBuilder
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** `wired.android.application`: the `:app` module. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            extensions.configure<ApplicationExtension> {
                configureAndroid(this)
                defaultConfig.targetSdk = versionInt("sdk-target")
                lint.checkDependencies = true
                // The dependency list AGP would embed is encrypted for Google
                // alone; F-Droid and IzzyOnDroid refuse APKs that carry it.
                dependenciesInfo.includeInApk = false
                dependenciesInfo.includeInBundle = false
            }
            extensions.configure<ApplicationAndroidComponentsExtension> {
                beforeVariants(selector().withBuildType("release")) { variant ->
                    (variant as HasHostTestsBuilder).hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = false
                }
            }
            configureKotlin(explicitApi = false)
            configureQuality()
            addUnitTestDependencies()
        }
    }
}
