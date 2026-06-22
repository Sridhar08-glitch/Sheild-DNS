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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Lottie / Coil / OkHttp / Retrofit / MockK / Turbine all live on mavenCentral.
    }
}

rootProject.name = "ShieldDNS"
include(":app")
// Microbenchmarks live in :app's androidTest (they exercise :app's own engine
// classes, which an application module can't export to a separate module). They
// run under the AndroidBenchmarkRunner configured in app/build.gradle.kts.
