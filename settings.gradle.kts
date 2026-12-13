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
            var current: Throwable? = failure
            var depth = 0
            while (current != null && depth < 8) {
                val msg = (current.message ?: current.javaClass.name).replace("\n", " | ")
                println("::error file=settings.gradle.kts,line=1::BFSETFAIL depth=$depth $msg")
                current = current.cause
                depth++
            }
            // Dump Kotlin daemon log tail: compiler errors live there.
            val home = System.getProperty("user.home")
            val daemonDir = java.io.File(home, ".kotlin/daemon")
            val logs = daemonDir.listFiles()?.filter { it.name.endsWith(".log") }?.sortedByDescending { it.lastModified() } ?: emptyList()
            val tail = logs.firstOrNull()?.readLines()?.takeLast(60) ?: emptyList()
            var n = 0
            for (line in tail) {
                if (line.contains("error:") || line.contains("e: ") || line.contains("warning:")) {
                    println("::error file=settings.gradle.kts,line=1::BFKOTLIN " + line.replace("\n", " | ").take(900))
                    n++
                    if (n >= 25) break
                }
            }
            if (n == 0) println("::error file=settings.gradle.kts,line=1::BFKOTLIN no daemon log errors found; logs=" + logs.map { it.name })
        }
    }
})
