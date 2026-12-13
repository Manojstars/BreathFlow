plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

println("::error file=app/build.gradle.kts,line=1::BFAPP after plugins block")

android {
    namespace = "com.breathflow.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.breathflow.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 7
        versionName = "1.6"
    }

    // Release signing uses ONE stable key (see RELEASE_SIGNING.md).
    // The keystore itself lives only as a GitHub Actions secret — never in
    // this repo. Locally these env vars are unset, so a local build simply
    // builds unsigned release (no signing config applied).
    signingConfigs {
        create("release") {
            val ksFile = System.getenv("KEYSTORE_FILE")
            if (ksFile != null) {
                storeFile = file(ksFile)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (System.getenv("KEYSTORE_FILE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.05.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")

    testImplementation("junit:junit:4.13.2")
}


// TEMPORARY CI diagnostic (removed once CI is green): report failure via
// file annotation + step summary, channels readable without log access.
gradle.buildFinished { result ->
    val failure = result.failure
    val sb = StringBuilder()
    if (failure != null) {
        var current: Throwable? = failure
        var depth = 0
        while (current != null && depth < 8) {
            val msg = (current.message ?: current.javaClass.name).replace("\n", " | ")
            println("::error file=app/build.gradle.kts,line=1::BFAPP depth=$depth $msg")
            sb.appendLine("BFAPP depth=$depth $msg")
            current = current.cause
            depth++
        }
    } else {
        sb.appendLine("BFAPP build succeeded")
    }
    val summaryPath = System.getenv("GITHUB_STEP_SUMMARY")
    if (summaryPath != null) {
        java.io.File(summaryPath).appendText("## BFAPP diagnostic\n\n" + sb.toString() + "\n")
    }
}
