plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.hilt)
    alias(libs.plugins.wired.room)
}

android {
    namespace = "zone.thewired.droid.core.database"
}

dependencies {
    api(libs.androidx.room.runtime)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric.annotations)
    testRuntimeOnly(libs.robolectric)
}
