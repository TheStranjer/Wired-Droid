package zone.thewired.droid.buildlogic

import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

/** The modules whose main code is test support and declares JUnit as part of its API. */
private val TEST_SUPPORT = setOf(":core:testing", ":core:composetesting")

/**
 * The test libraries every module's unit tests may use, and how every test task
 * runs: each test's own output stays with that test in the JUnit XML, so the
 * gate can print the diagnostics of exactly the tests that failed
 * (`scripts/test-failures.py`), and the JVM lets the coroutine debug agent of
 * `FailureDiagnostics` (core/testing) attach without warning about it.
 */
internal fun Project.addUnitTestDependencies() {
    dependencies {
        // The test-support modules export JUnit to their users, so their own tests already have it.
        if (path !in TEST_SUPPORT) add("testImplementation", library("junit4"))
        add("testImplementation", library("kotlin-test-junit"))
    }
    tasks.withType<Test>().configureEach {
        reports.junitXml.isOutputPerTestCase = true
        jvmArgs("-XX:+EnableDynamicAgentLoading")
    }
}
