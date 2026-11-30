plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.hilt)
}

android {
    namespace = "zone.thewired.droid.core.push"
}

dependencies {
    api(libs.unifiedpush.connector) {
        // The app ships tink-android, which holds the same classes.
        exclude(group = "com.google.crypto.tink", module = "tink")
    }

    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.robolectric.annotations)
    testRuntimeOnly(libs.robolectric)
    // The connector's key manager loads Tink classes; tests get them from tink-android.
    testRuntimeOnly(libs.tink.android)
}
