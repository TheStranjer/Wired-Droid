plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.feature.autoscrobble"
}

dependencies {
    api(projects.core.data)
    api(projects.core.datastore)
    api(projects.core.logging)
    api(projects.core.model)
    api(projects.core.nowplaying)
    api(libs.compose.runtime)
    api(libs.compose.ui)
    api(libs.kotlinx.coroutines.core)

    implementation(projects.core.designsystem)
    implementation(projects.core.protocol)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.unit)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.robolectric.shadows.framework)
}
