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
include(":app")

// BlackBox is fetched at a pinned upstream commit by the setup script.
// Keeping it outside :app prevents its legacy manifest and native hooks from
// entering the production app until the prototype passes its gates.
val blackBoxRoot = file("third_party/Blacks-BlackBox")
if (blackBoxRoot.isDirectory) {
    include(":Bcore", ":black-reflection", ":compiler", ":blackbox-prototype", ":guest-probe")
    project(":Bcore").projectDir = file("$blackBoxRoot/Bcore")
    project(":black-reflection").projectDir = file("$blackBoxRoot/black-reflection")
    project(":compiler").projectDir = file("$blackBoxRoot/compiler")
}
