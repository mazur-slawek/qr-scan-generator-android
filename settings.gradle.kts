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

val brutalKitRepositoryUrl = providers.gradleProperty("brutalKitRepositoryUrl").orNull

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        brutalKitRepositoryUrl?.let { repositoryUrl ->
            exclusiveContent {
                forRepository {
                    maven { url = uri(repositoryUrl) }
                }
                filter { includeGroup("software.mazur.brutalkit") }
            }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "QREZZY"
include(":app")
include(":composeApp")
include(":shared")
include(":shared-test")

if (brutalKitRepositoryUrl == null) {
    val brutalKitSourceDir = file(providers.gradleProperty("brutalKitSourceDir").getOrElse("../brutalkit"))
    check(brutalKitSourceDir.resolve("settings.gradle.kts").isFile) {
        "BrutalKit checkout not found. Set -PbrutalKitSourceDir or -PbrutalKitRepositoryUrl."
    }
    includeBuild(brutalKitSourceDir)
}
