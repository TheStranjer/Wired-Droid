plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.core.datastore"
}

dependencies {
    api(projects.core.model)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.tink.android)

    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric.annotations)
    testRuntimeOnly(libs.robolectric)
}
