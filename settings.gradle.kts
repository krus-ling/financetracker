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
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://nexus-external.rustore.ru/repository/maven-rustore-exposed")
            content {
                includeGroupByRegex("ru\\.rustore\\..*")
            }
        }
    }
}

rootProject.name = "limito"
include(":app")
include(":core:model")
include(":feature:home")
include(":core:uikit")
include(":core:database")
include(":core:navigation")
include(":feature:analytics")
include(":feature:profile")
include(":baselineprofile")
