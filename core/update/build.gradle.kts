plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.serialization)
}

android {
    namespace = "zone.thewired.droid.core.update"
}

dependencies {
    api(projects.core.logging)
    api(libs.ktor.client.core)

    implementation(libs.ktor.http)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
}
