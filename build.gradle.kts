plugins {
    // AGP 8.7.3 is the newest line the current CI workflow (Gradle 8.9) can
    // run; bump to 8.11.x together with the workflow's Gradle version.
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.1.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.20" apply false
}

println("::error file=build.gradle.kts,line=1::BFROOT root script end")
