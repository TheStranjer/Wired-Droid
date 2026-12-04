// No UI yet, so no `wired.compose`: it adds screenshot test libraries that nothing here would use,
// which the dependency analysis rejects. The Compose libraries below are used as plain libraries.
plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.feature.scrobble"
}

dependencies {
    implementation(platform(libs.compose.bom))

    api(projects.core.data)
    api(projects.core.logging)
    api(projects.core.model)
    api(projects.core.protocol)
    api(projects.core.trackinfo)
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.compose.foundation)
    api(libs.kotlinx.coroutines.core)

    implementation(libs.compose.runtime)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
