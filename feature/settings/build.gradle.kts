plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.feature.settings"
}

dependencies {
    api(projects.core.data)
    api(projects.core.datastore)
    api(projects.core.logging)
    api(projects.core.push)
    api(libs.compose.runtime)
    api(libs.compose.ui)
    api(libs.kotlinx.coroutines.core)

    implementation(projects.core.designsystem)
    implementation(projects.core.model)
    implementation(projects.core.protocol)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.unit)

    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric.shadows.framework)
}
