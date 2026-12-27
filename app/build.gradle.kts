import groovy.json.JsonSlurper

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// metadata.json is the single source of truth for app versioning.
val metadata = JsonSlurper().parse(rootProject.file("metadata.json")) as Map<*, *>
val appVersionName = metadata["version"] as? String
    ?: error("metadata.json must contain a string version")
val versionParts = appVersionName.split(".")
require(versionParts.size == 3 && versionParts.all { it.matches(Regex("\\d+")) }) {
    "metadata.json version must use MAJOR.MINOR.PATCH"
}
val appVersionCode = versionParts[0].toInt() * 10000 +
    versionParts[1].toInt() * 100 + versionParts[2].toInt()

fun env(name: String): String? =
    providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }

android {
    namespace = "com.mux.phone.messages"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mux.phone.messages"
        minSdk = 26
        targetSdk = 34
        versionName = appVersionName
        versionCode = appVersionCode
    }

    // Same debug key on every CI build, so a new APK installs over the old one as an update.
    // app/debug.keystore is used when present, so updates install over old builds.
    val ks = file("debug.keystore")
    if (ks.exists()) {
        signingConfigs {
            getByName("debug") {
                storeFile = ks
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    val releaseStore = env("MESSAGES_KEYSTORE_FILE")
    signingConfigs {
        if (releaseStore != null) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = env("MESSAGES_KEYSTORE_PASSWORD")
                keyAlias = env("MESSAGES_KEY_ALIAS")
                keyPassword = env("MESSAGES_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation-core")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
}
