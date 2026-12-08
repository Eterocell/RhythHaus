rootProject.name = "RhythHaus"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")

include(":baselineprofile")

include(":desktopApp")

include(":shared")

include(":core:model")

include(":core:ui")

include(":core:database")

include(":core:platform")

include(":core:preferences")

include(":core:playback")

include(":feature:library:api")

include(":feature:library:impl")

include(":feature:playlists:api")

include(":feature:playlists:impl")

include(":feature:nowplaying")

include(":feature:search")

include(":feature:settings")

include(":feature:onboarding")

include(":taglib")

include(":architecture-processor")
