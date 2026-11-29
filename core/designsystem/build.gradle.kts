plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
}

android {
    namespace = "zone.thewired.droid.core.designsystem"
}

dependencies {
    api(libs.compose.material3)
    api(libs.compose.runtime)
    api(libs.compose.ui)
    api(libs.compose.ui.graphics)
    api(libs.compose.ui.text)
    api(libs.compose.ui.unit)
    implementation(libs.coil.compose)
    implementation(libs.compose.foundation)
}
