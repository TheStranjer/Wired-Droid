plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.hilt)
    alias(libs.plugins.wired.room)
    alias(libs.plugins.wired.serialization)
}

android {
    namespace = "zone.thewired.droid.core.database"
}

dependencies {
    api(projects.core.model)
    api(libs.androidx.paging.common)
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.paging)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric.annotations)
    testRuntimeOnly(libs.robolectric)
}
