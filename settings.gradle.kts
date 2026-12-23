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
        // Fallback mirror for networks where dl.google.com is not reachable.
        maven { url = uri("https://maven.aliyun.com/repository/google") }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Fallback mirror for networks where dl.google.com is not reachable.
        maven { url = uri("https://maven.aliyun.com/repository/google") }
    }
}

rootProject.name = "ShamsiCalendar"
include(":app")
