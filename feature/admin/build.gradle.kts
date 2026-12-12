plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
}

android {
    namespace = "zone.thewired.droid.feature.admin"
}

dependencies {
    api(projects.core.protocol)
    api(libs.compose.runtime)
    api(libs.compose.ui)

    implementation(projects.core.designsystem)
    implementation(projects.core.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.unit)
}
