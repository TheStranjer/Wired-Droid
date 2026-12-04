plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.feature.lists"
}

dependencies {
    api(projects.core.data)
    api(projects.core.logging)
    api(projects.core.model)
    api(projects.core.protocol)
    api(libs.androidx.paging.common)
    api(libs.compose.foundation)
    api(libs.kotlinx.coroutines.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.paging.testing)
    testImplementation(libs.kotlinx.coroutines.test)
}
