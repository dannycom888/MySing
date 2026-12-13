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
rootProject.name = "ShieldKaraoke"
include(":app")
include(":pack-xiuying")
include(":pack-hannah")
include(":pack-sanshiro")
include(":pack-walle")
include(":pack-william")
