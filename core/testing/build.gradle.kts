plugins {
    alias(libs.plugins.wired.kotlin.library)
}

dependencies {
    api(projects.core.model)
    api(projects.core.protocol)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.test)
    api(libs.ktor.client.core)
    api(libs.ktor.client.mock)
    implementation(libs.ktor.http)
}
