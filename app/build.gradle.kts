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
        versionCode = 1001000
        versionName = "1.1.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "DEV_SERVER_ADDRESS", "\"10.0.2.2\"")
        }
        release {
            buildConfigField("String", "DEV_SERVER_ADDRESS", "\"\"")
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
    implementation(projects.core.data)
    implementation(projects.core.datastore)
    implementation(projects.core.designsystem)
    implementation(projects.core.logging)
    implementation(projects.core.model)
    implementation(projects.core.protocol)
    implementation(projects.core.push)
    implementation(projects.core.trackinfo)
    implementation(projects.core.update)
    implementation(projects.core.ui)
    implementation(projects.feature.admin)
    implementation(projects.feature.autoscrobble)
    implementation(projects.feature.compose)
    implementation(projects.feature.dms)
    implementation(projects.feature.lists)
    implementation(projects.feature.media)
    implementation(projects.feature.notifications)
    implementation(projects.feature.profile)
    implementation(projects.feature.scrobble)
    implementation(projects.feature.search)
    implementation(projects.feature.settings)
    implementation(projects.feature.signin)
    implementation(projects.feature.thread)
    implementation(projects.feature.timeline)
    implementation(projects.protocol.activitypub)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.coil)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil.gif)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.okhttp)
    implementation(libs.unifiedpush.connector) {
        // The app ships tink-android, which holds the same classes.
        exclude(group = "com.google.crypto.tink", module = "tink")
    }
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(projects.core.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
