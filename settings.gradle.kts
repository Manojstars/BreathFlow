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


gradle.buildFinished(object : org.gradle.api.Action<org.gradle.BuildResult> {
    override fun execute(result: org.gradle.BuildResult) {
        val failure = result.failure
        if (failure != null) {
            fun dump(t: Throwable?, depth: Int) {
                if (t == null || depth > 6) return
                val msg = (t.message ?: t.javaClass.name).replace("\n", " | ")
                println("::error file=settings.gradle.kts,line=1::BFERR d=$depth cls=" + t.javaClass.name + " msg=" + msg.take(1500))
                for (sup in t.suppressed) dump(sup, depth + 1)
                dump(t.cause, depth + 1)
            }
            dump(failure, 0)
        }
    }
})
