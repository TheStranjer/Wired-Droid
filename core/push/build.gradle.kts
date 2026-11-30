plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.core.push"
}

dependencies {
    api(projects.core.data)
    api(projects.core.datastore)
    api(projects.core.logging)
    api(libs.kotlinx.coroutines.core)
    api(libs.unifiedpush.connector) {
        // The app ships tink-android, which holds the same classes.
        exclude(group = "com.google.crypto.tink", module = "tink")
    }

    implementation(projects.core.model)
    implementation(projects.core.protocol)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric.annotations)
    testRuntimeOnly(libs.robolectric)
    // The connector's key manager loads Tink classes; tests get them from tink-android.
    testRuntimeOnly(libs.tink.android)
}
