plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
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
        versionName = "1.$vc"
    }

    signingConfigs {
        create("main") {
            // Если задан секретный ключ (GitHub Secrets), берём его. Иначе запасной ключ из репозитория.
            val extKs = System.getenv("KS_FILE")
            storeFile = if (extKs != null && file(extKs).exists()) file(extKs) else file("mywidgets.jks")
            storePassword = System.getenv("KS_PASSWORD") ?: "mywidgets"
            keyAlias = System.getenv("KS_ALIAS") ?: "mywidgets"
            keyPassword = System.getenv("KS_KEY_PASSWORD") ?: System.getenv("KS_PASSWORD") ?: "mywidgets"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("main")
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
}
