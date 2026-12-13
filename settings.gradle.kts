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


// TEMPORARY CI diagnostic v2: prove annotation pipeline + report SDK state.
println("::error::BF settings evaluated")
val sdkRoot = System.getenv("ANDROID_SDK_ROOT") ?: System.getenv("ANDROID_HOME") ?: ""
val platforms = java.io.File(sdkRoot, "platforms").list()?.sorted()?.joinToString(",") ?: "none"
println("::error::BF sdkRoot=$sdkRoot platforms=$platforms")
gradle.projectsLoaded {
    println("::error::BF projects loaded")
}

// TEMPORARY CI diagnostic (removed once CI is green): settings is evaluated
// before any project build script, so this hook survives plugin-resolution
// and configuration failures.
gradle.buildFinished { result ->
    val failure = result.failure
    if (failure != null) {
        var current: Throwable? = failure
        var depth = 0
        while (current != null && depth < 8) {
            val msg = (current.message ?: current.javaClass.name).replace("\n", " | ")
            println("::error::BF depth=$depth $msg")
            current = current.cause
            depth++
        }
    } else {
        println("::notice::BF build succeeded")
    }
}
