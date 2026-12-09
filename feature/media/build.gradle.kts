plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.feature.media"
}

dependencies {
    api(projects.core.data)
    api(projects.core.logging)
    api(projects.core.model)
    api(projects.core.protocol)
    api(libs.compose.runtime)
    api(libs.compose.ui)
    api(libs.kotlinx.coroutines.core)

    implementation(projects.core.designsystem)
    implementation(projects.core.ui)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.unit)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.telephoto.zoomable.image.coil3)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
