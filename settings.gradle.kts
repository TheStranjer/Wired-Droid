pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "wired-droid"

include(":app")
include(":core:logging")
include(":core:model")
include(":core:nowplaying")
include(":core:protocol")
include(":core:push")
include(":core:richtext")
include(":core:emoji")
include(":core:data")
include(":core:database")
include(":core:datastore")
include(":core:designsystem")
include(":core:ui")
include(":core:testing")
include(":core:update")
include(":core:trackinfo")
include(":core:ranking")
include(":core:composetesting")
include(":feature:admin")
include(":feature:autoscrobble")
include(":feature:compose")
include(":feature:dms")
include(":feature:lists")
include(":feature:media")
include(":feature:notifications")
include(":feature:profile")
include(":feature:scrobble")
include(":feature:search")
include(":feature:settings")
include(":feature:signin")
include(":feature:thread")
include(":feature:timeline")
include(":protocol:activitypub")
include(":architecture")
