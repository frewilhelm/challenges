plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())
}

android {
    namespace = "io.github.frewilhelm.challenges"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "io.github.frewilhelm.challenges"
        minSdk = 37
        targetSdk = 37
        versionCode = 1
        versionName = "0.9"
    }

    buildTypes {
        debug {
            // Can be installed next to the app for daily use and has its own data
            applicationIdSuffix = ".dev"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    lint {
        warningsAsErrors = true
        // These report new versions. Updates are made when needed, and a new
        // version somewhere must not make the build fail.
        disable += listOf(
            "AndroidGradlePluginVersion",
            "GradleDependency",
            "NewerVersionAvailable",
            "OldTargetApi",
        )
    }
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.material3)

    testImplementation(libs.junit)
    // Android has its own version of it, which does not run on a computer
    testImplementation(libs.org.json)
}

// Version 9.5.3 of the Android Gradle plugin does not notice when only the
// manifest has changed. Without this, lint repeats its old result.
tasks.matching { it.name.startsWith("lintReport") }.configureEach {
    inputs.dir("src").withPathSensitivity(PathSensitivity.RELATIVE)
}
