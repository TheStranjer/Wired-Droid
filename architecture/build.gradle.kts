// Architecture rules (decision 4): Konsist tests that read every module's
// sources and fail when a layering, naming or protocol-isolation rule breaks.
plugins {
    alias(libs.plugins.wired.kotlin.library)
}

dependencies {
    testImplementation(libs.konsist)
}

tasks.withType<Test>().configureEach {
    // Konsist reads the sources from the repository root.
    workingDir = rootDir
}
