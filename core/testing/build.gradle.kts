plugins {
    alias(libs.plugins.wired.kotlin.library)
}

dependencies {
    api(projects.core.logging)
    api(projects.core.model)
    api(projects.core.protocol)
    api(libs.junit4)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.test)
    api(libs.ktor.client.core)
    api(libs.ktor.client.mock)
    implementation(libs.ktor.http)
    // FailureDiagnostics reaches the probes by reflection, through the JVM's own class loader.
    runtimeOnly(libs.kotlinx.coroutines.debug)
}
