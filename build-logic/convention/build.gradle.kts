plugins {
    `kotlin-dsl`
}

kotlin {
    jvmToolchain(
        libs.versions.jdk
            .get()
            .toInt(),
    )
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
    compileOnly(libs.hilt.gradle.plugin)
    compileOnly(libs.detekt.gradle.plugin)
    compileOnly(libs.kover.gradle.plugin)
    compileOnly(libs.roborazzi.gradle.plugin)
    compileOnly(libs.dependency.analysis.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "wired.android.application"
            implementationClass = "zone.thewired.droid.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "wired.android.library"
            implementationClass = "zone.thewired.droid.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("kotlinLibrary") {
            id = "wired.kotlin.library"
            implementationClass = "zone.thewired.droid.buildlogic.KotlinLibraryConventionPlugin"
        }
        register("compose") {
            id = "wired.compose"
            implementationClass = "zone.thewired.droid.buildlogic.ComposeConventionPlugin"
        }
        register("hilt") {
            id = "wired.hilt"
            implementationClass = "zone.thewired.droid.buildlogic.HiltConventionPlugin"
        }
        register("serialization") {
            id = "wired.serialization"
            implementationClass = "zone.thewired.droid.buildlogic.SerializationConventionPlugin"
        }
        register("room") {
            id = "wired.room"
            implementationClass = "zone.thewired.droid.buildlogic.RoomConventionPlugin"
        }
    }
}
