plugins {
    alias(libs.plugins.wired.kotlin.library)
    alias(libs.plugins.wired.serialization)
}

dependencies {
    api(projects.core.protocol)
    api(libs.kotlinx.serialization.core)

    testImplementation(libs.kotlinx.serialization.json)
}
