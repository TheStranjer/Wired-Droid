plugins {
    alias(libs.plugins.wired.kotlin.library)
    alias(libs.plugins.wired.serialization)
}

dependencies {
    api(projects.core.logging)
    api(projects.core.protocol)
    api(libs.ktor.client.core)
    implementation(libs.ktor.http)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.server.websockets)
    testImplementation(libs.kotlinx.coroutines.test)
}
