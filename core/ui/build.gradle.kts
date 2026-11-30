plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
}

android {
    namespace = "zone.thewired.droid.core.ui"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.designsystem)
    implementation(projects.core.protocol)
    api(projects.core.model)
    api(projects.core.richtext)
    api(libs.androidx.paging.compose)
    api(libs.compose.foundation)
    api(libs.compose.runtime)
    api(libs.compose.ui)
    api(libs.compose.ui.text)
    implementation(libs.coil.compose)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.unit)
}
