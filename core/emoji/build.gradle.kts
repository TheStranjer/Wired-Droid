plugins {
    alias(libs.plugins.wired.kotlin.library)
    alias(libs.plugins.wired.serialization)
}

dependencies {
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
}
