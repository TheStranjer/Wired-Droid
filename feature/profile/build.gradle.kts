plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.compose)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.feature.profile"
}

dependencies {
    api(projects.core.data)
    api(projects.core.logging)
    api(projects.core.model)
    api(projects.core.protocol)
    api(projects.core.ui)
    api(libs.androidx.paging.common)
    api(libs.compose.foundation)
    api(libs.compose.runtime)
    api(libs.compose.ui)
    api(libs.kotlinx.coroutines.core)

    implementation(projects.core.designsystem)
    implementation(projects.core.richtext)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.paging.compose)
    implementation(libs.coil.compose)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.text)
    implementation(libs.compose.ui.unit)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.paging.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
