plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appVersion = (project.findProperty("appVersion") as String?) ?: "2.8.27"
val signingKeyPath = providers.environmentVariable("KS_FILE").orNull
val signingStorePassword = providers.environmentVariable("KS_PASSWORD").orNull
val signingKeyPassword = providers.environmentVariable("KS_KEY_PASSWORD").orNull
val signingAlias = providers.environmentVariable("KS_ALIAS").orNull
val signingReady = !signingKeyPath.isNullOrBlank() &&
    !signingStorePassword.isNullOrBlank() &&
    !signingKeyPassword.isNullOrBlank() &&
    !signingAlias.isNullOrBlank() &&
    file(signingKeyPath).isFile

dependencyLocking {
    lockAllConfigurations()
}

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
        if (signingReady) {
            create("release") {
                storeFile = file(signingKeyPath!!)
                storePassword = signingStorePassword!!
                keyAlias = signingAlias!!
                keyPassword = signingKeyPassword!!
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (signingReady) signingConfigs.getByName("release") else null
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
}
