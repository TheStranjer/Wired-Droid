plugins {
    alias(libs.plugins.wired.kotlin.library)
}

dependencies {
    api(libs.kotlinx.coroutines.test)
    api(libs.ktor.client.core)
    api(libs.ktor.client.mock)
    implementation(libs.ktor.http)
}
