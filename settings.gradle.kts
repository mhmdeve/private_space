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
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "PrivateSpace"
include(":app", ":guest-probe")

// BlackBox is fetched at a pinned upstream commit by the CI bootstrap script.
val blackBoxRoot = file("third_party/Blacks-BlackBox")
if (blackBoxRoot.isDirectory) {
    include(":Bcore", ":black-reflection", ":compiler")
    project(":Bcore").projectDir = file("$blackBoxRoot/Bcore")
    project(":black-reflection").projectDir = file("$blackBoxRoot/black-reflection")
    project(":compiler").projectDir = file("$blackBoxRoot/compiler")
}
