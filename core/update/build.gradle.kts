plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.hilt)
    alias(libs.plugins.wired.serialization)
}

android {
    namespace = "zone.thewired.droid.core.update"
}

dependencies {
    api(projects.core.datastore)
    api(projects.core.logging)
    api(libs.kotlinx.coroutines.core)
    api(libs.ktor.client.core)

    implementation(projects.core.data)
    implementation(libs.androidx.core)
    implementation(libs.ktor.http)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.robolectric.annotations)
    testImplementation(libs.robolectric.shadows.framework)
    testRuntimeOnly(libs.robolectric)
}
