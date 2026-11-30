plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
}

android {
    namespace = "zone.thewired.droid.core.composetesting"
}

dependencies {
    api(projects.core.logging)
    api(projects.core.testing)
    api(libs.compose.ui.test.junit4)
    api(libs.junit4)
    testImplementation(libs.compose.foundation)
}
