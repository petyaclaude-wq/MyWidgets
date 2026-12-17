plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appVersion = (project.findProperty("appVersion") as String?) ?: "2.8.18"

android {
    namespace = "com.petya.mywidgets"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.petya.mywidgets"
        minSdk = 26
        targetSdk = 34
        val vc = (project.findProperty("versionCode") as String?)?.toInt() ?: 1
        versionCode = vc
        versionName = appVersion
    }

    signingConfigs {
        create("release") {
            // Release APKs must be signed with the key supplied by GitHub Actions Secrets.
            val ksFile = System.getenv("KS_FILE")
                ?: error("KS_FILE is missing. Configure GitHub Actions Secrets.")
            storeFile = file(ksFile)
            storePassword = System.getenv("KS_PASSWORD")
                ?: error("KS_PASSWORD is missing. Configure GitHub Actions Secrets.")
            keyAlias = System.getenv("KS_ALIAS")
                ?: error("KS_ALIAS is missing. Configure GitHub Actions Secrets.")
            keyPassword = System.getenv("KS_KEY_PASSWORD")
                ?: error("KS_KEY_PASSWORD is missing. Configure GitHub Actions Secrets.")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
}
