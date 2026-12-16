plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
}

android {
    namespace = "zone.thewired.droid.core.ui"
}

dependencies {
    api(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.emoji)
    api(projects.core.model)
    api(projects.core.protocol)
    api(projects.core.richtext)
    api(libs.androidx.paging.compose)
    api(libs.compose.foundation)
    api(libs.compose.material3)
    api(libs.compose.runtime)
    api(libs.compose.ui)
    api(libs.compose.ui.text)
    implementation(libs.androidx.core)
    implementation(libs.coil.compose)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.unit)
    api(projects.core.logging)
    api(libs.kotlinx.coroutines.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric.shadows.framework)
}
