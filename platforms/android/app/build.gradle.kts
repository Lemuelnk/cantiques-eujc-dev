import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val versionProps = Properties().apply {
    val file = rootProject.file("version.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

val appVersionCode = (project.findProperty("VERSION_CODE")?.toString()?.toIntOrNull())
    ?: versionProps.getProperty("VERSION_CODE")?.toIntOrNull()
    ?: 1
val appVersionName = (project.findProperty("VERSION_NAME")?.toString())
    ?: versionProps.getProperty("VERSION_NAME")
    ?: "2.0.0"

val otaManifestUrlDev = (project.findProperty("OTA_MANIFEST_URL_DEV")?.toString()
    ?: System.getenv("OTA_MANIFEST_URL_DEV")
    ?: "").trim()
val otaManifestUrlProd = (project.findProperty("OTA_MANIFEST_URL_PROD")?.toString()
    ?: System.getenv("OTA_MANIFEST_URL_PROD")
    ?: "").trim()
val otaFallbackUrlDev = (project.findProperty("OTA_FALLBACK_MANIFEST_URL_DEV")?.toString()
    ?: System.getenv("OTA_FALLBACK_MANIFEST_URL_DEV")
    ?: "").trim()
val otaFallbackUrlProd = (project.findProperty("OTA_FALLBACK_MANIFEST_URL_PROD")?.toString()
    ?: System.getenv("OTA_FALLBACK_MANIFEST_URL_PROD")
    ?: "").trim()
val disableSelfUpdate = (project.findProperty("DISABLE_SELF_UPDATE")?.toString() == "true")

// Resolve release signing outside the android block so task-graph validation can access it.
val releaseKeystorePath = (project.findProperty("ANDROID_KEYSTORE_PATH")?.toString()
    ?: System.getenv("ANDROID_KEYSTORE_PATH"))
val releaseKeystoreFile = releaseKeystorePath?.let { project.file(it) }
val releaseKeystoreConfigured = releaseKeystoreFile?.exists() == true

android {
    namespace = "com.eujc.cantiques"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.eujc.cantiques"
        minSdk = 24
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("release") {
            if (releaseKeystoreConfigured) {
                storeFile = releaseKeystoreFile
                storePassword = project.findProperty("ANDROID_KEYSTORE_PASSWORD")?.toString()
                    ?: System.getenv("ANDROID_KEYSTORE_PASSWORD")
                    ?: ""
                keyAlias = project.findProperty("ANDROID_KEY_ALIAS")?.toString()
                    ?: System.getenv("ANDROID_KEY_ALIAS")
                    ?: ""
                keyPassword = project.findProperty("ANDROID_KEY_PASSWORD")?.toString()
                    ?: System.getenv("ANDROID_KEY_PASSWORD")
                    ?: ""
            }
        }
    }

    flavorDimensions += "env"
    productFlavors {
        create("dev") {
            dimension = "env"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "Cantiques EUJC DEV")
            buildConfigField("String", "ENV_NAME", "\"development\"")
            buildConfigField("String", "PWA_BASE_URL", "\"https://dev-cantiques-eujc.lnk-studio.com\"")
            buildConfigField("String", "REPORT_API_URL", "\"https://dev.lnk-studio.com/api/cantiques-reports\"")
            buildConfigField("Boolean", "ENABLE_SELF_UPDATE", "${!disableSelfUpdate}")
            buildConfigField("String", "OTA_MANIFEST_URL", "\"$otaManifestUrlDev\"")
            buildConfigField("String", "OTA_FALLBACK_MANIFEST_URL", "\"$otaFallbackUrlDev\"")
        }
        create("prod") {
            dimension = "env"
            resValue("string", "app_name", "Cantiques EUJC")
            buildConfigField("String", "ENV_NAME", "\"production\"")
            buildConfigField("String", "PWA_BASE_URL", "\"https://cantiques-eujc.lnk-studio.com\"")
            buildConfigField("String", "REPORT_API_URL", "\"https://lnk-studio.com/api/cantiques-reports\"")
            buildConfigField("Boolean", "ENABLE_SELF_UPDATE", "${!disableSelfUpdate}")
            buildConfigField("String", "OTA_MANIFEST_URL", "\"$otaManifestUrlProd\"")
            buildConfigField("String", "OTA_FALLBACK_MANIFEST_URL", "\"$otaFallbackUrlProd\"")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val releaseSigning = signingConfigs.getByName("release")
            // Keep project configuration and Debug unit tests independent of release secrets.
            // Release tasks are guarded after task graph creation below.
            signingConfig = if (releaseKeystoreConfigured) {
                releaseSigning
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    sourceSets {
        getByName("main") {
            kotlin.srcDirs("src/main/java", "../shared-tokens")
        }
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Require the private keystore only when a Release variant is actually requested.
gradle.taskGraph.whenReady {
    val releaseTasks = allTasks.filter { it.name.contains("Release", ignoreCase = true) }
    if (releaseTasks.isNotEmpty() && !releaseKeystoreConfigured) {
        throw GradleException(
            "Release signing keystore missing. Configure ANDROID_KEYSTORE_PATH/PASSWORD/ALIAS."
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.browser)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.datasource)
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.androidx.media3.database)
    implementation(libs.squareup.okhttp)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.ui.tooling)
}
