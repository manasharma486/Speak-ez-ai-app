pluginManagement {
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
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SpeakEz"

include(":app")
include(":core:domain")
include(":core:data")
include(":core:ui")
include(":feature:auth")
include(":feature:home")
include(":feature:recording")
include(":feature:analysis")
include(":feature:interview")
include(":feature:progress")
include(":feature:settings")
