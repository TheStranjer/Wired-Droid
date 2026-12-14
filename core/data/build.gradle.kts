plugins {
    alias(libs.plugins.wired.android.library)
    alias(libs.plugins.wired.hilt)
    alias(libs.plugins.wired.serialization)
}

android {
    namespace = "zone.thewired.droid.core.data"
}

dependencies {
    api(projects.core.database)
    api(projects.core.datastore)
    api(projects.core.logging)
    api(projects.core.model)
    api(projects.core.protocol)
    api(projects.core.ranking)
    api(libs.androidx.paging.common)
    api(libs.kotlinx.coroutines.core)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.paging.testing)
    testImplementation(libs.androidx.room.runtime)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric.annotations)
    testRuntimeOnly(libs.robolectric)
}
