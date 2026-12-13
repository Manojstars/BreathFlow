plugins {
    // AGP 8.7.3 is the newest line the current CI workflow (Gradle 8.9) can
    // run; bump to 8.11.x together with the workflow's Gradle version.
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.1.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.20" apply false
}

// TEMPORARY CI diagnostic: surface build failure text as GitHub annotations
// (removed once CI is green).
gradle.buildFinished { result ->
    val failure = result.failure
    if (failure != null) {
        var current: Throwable? = failure
        var depth = 0
        while (current != null && depth < 6) {
            val msg = (current.message ?: current.javaClass.name).replace("\n", " | ")
            println("::error::BF depth=$depth $msg")
            current = current.cause
            depth++
        }
    }
}
