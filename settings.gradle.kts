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
gradle.buildFinished(object : org.gradle.api.Action<org.gradle.BuildResult> {
    override fun execute(result: org.gradle.BuildResult) {
        val failure = result.failure
        if (failure != null) {
            var current: Throwable? = failure
            var depth = 0
            while (current != null && depth < 8) {
                val msg = (current.message ?: current.javaClass.name).replace("\n", " | ")
                println("::error file=settings.gradle.kts,line=1::BFSETFAIL depth=$depth $msg")
                current = current.cause
                depth++
            }
        }
    }
})
