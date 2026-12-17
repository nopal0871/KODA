pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "KODA"
include(
    ":app",
    ":core:model",
    ":core:project",
    ":core:timeline",
    ":core:midi",
    ":audio:engine",
    ":importer:flp",
    ":importer:flm",
    ":importer:midi",
    ":storage"
)
