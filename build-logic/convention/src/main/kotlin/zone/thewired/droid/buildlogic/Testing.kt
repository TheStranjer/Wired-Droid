package zone.thewired.droid.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** The test libraries every module's unit tests may use. */
internal fun Project.addUnitTestDependencies() {
    dependencies {
        add("testImplementation", library("junit4"))
        add("testImplementation", library("kotlin-test-junit"))
    }
}
