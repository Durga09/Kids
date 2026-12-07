// Lets Android Studio open D:\Kids directly. The app module lives in android/app.
pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "AksharaThota"
include(":app")
project(":app").projectDir = file("android/app")
