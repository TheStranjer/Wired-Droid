plugins {
    alias(libs.plugins.wired.android.application)
    alias(libs.plugins.wired.compose)
    alias(libs.plugins.wired.hilt)
    alias(libs.plugins.wired.serialization)
}

android {
    namespace = "zone.thewired.droid"

    defaultConfig {
        applicationId = "zone.thewired.droid"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    androidResources {
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.protocol)
    implementation(projects.protocol.activitypub)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(libs.androidx.test.core)
}
