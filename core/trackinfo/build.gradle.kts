plugins {
    alias(libs.plugins.wired.kotlin.library)
}

dependencies {
    api(projects.core.logging)
    api(libs.ktor.client.core)
    api(libs.ktor.http)
    api(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotlinx.coroutines.test)
}
