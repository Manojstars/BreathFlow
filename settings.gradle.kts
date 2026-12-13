println("::error file=settings.gradle.kts,line=1::BFSET settings top")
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

rootProject.name = "BreathFlow"
include(":app")


println("::error file=settings.gradle.kts,line=1::BFSET settings end")
