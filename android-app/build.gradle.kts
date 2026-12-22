import io.appmetrica.analytics.gradle.agp8.appmetrica
import java.util.Properties

val secrets = Properties().apply {
    val file = rootProject.file("secrets.properties")
    file.reader().use { load(it) }
}

fun secret(property: String): String =
    secrets.getProperty(property)?.takeIf { it.isNotBlank() } ?: ""

val signingStoreFilePath = secret("signing.storeFile")
val signingKeyAlias = secret("signing.keyAlias")
val signingStorePassword = secret("signing.storePassword")
val signingKeyPassword = secret("signing.keyPassword")
val signingStoreFile = rootProject.file(signingStoreFilePath)
val rustoreConsoleAppId = secret("rustore.consoleAppId")
val appMetricaApiKey = secret("appmetrica.apiKey")
val appMetricaPostApiKey = secret("appmetrica.postApiKey")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.composeCompiler)
    alias(libs.plugins.appmetrica)
}

kotlin {
    jvmToolchain(21)
}

android {
    namespace = "epicarchitect.breakbadhabits"
    bundle.storeArchive.enable = true
    compileSdk = 37
    compileSdkMinor = 2
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "kolmachikhin.alexander.breakbadhabits"
        minSdk = 31
        targetSdk = 37
        versionCode = 97
        versionName = "5.0.10"
        base.archivesName.set("breakbadhabits-$versionName")
        buildConfigField("String", "APPMETRICA_API_KEY", "\"$appMetricaApiKey\"")
    }

    flavorDimensions += "store"

    productFlavors {
        create("googleplay") {
            dimension = "store"
            buildConfigField("String", "TARGET_STORE", "\"googleplay\"")
        }

        create("rustore") {
            dimension = "store"
            buildConfigField("String", "TARGET_STORE", "\"rustore\"")
            manifestPlaceholders["consoleAppId"] = rustoreConsoleAppId
            manifestPlaceholders["payScheme"] = "kolmachikhin.alexander.breakbadhabits.pay"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    lint {
        warningsAsErrors = true
        checkDependencies = true
        disable.addAll(listOf("GradleDependency", "NewerVersionAvailable"))
    }

    signingConfigs {
        getByName("debug") {
            storeFile = signingStoreFile
            keyAlias = signingKeyAlias
            storePassword = signingStorePassword
            keyPassword = signingKeyPassword
        }
        create("release") {
            storeFile = signingStoreFile
            keyAlias = signingKeyAlias
            storePassword = signingStorePassword
            keyPassword = signingKeyPassword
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
            ndk {
                debugSymbolLevel = "FULL"
            }
            signingConfig = signingConfigs.getByName("release")
            appmetrica {
                enable.set(true)
                enableAnalytics.set(false)
                postApiKey.set(appMetricaPostApiKey)
            }
        }

        debug {
            signingConfig = signingConfigs.getByName("debug")
            appmetrica {
                enable.set(false)
                enableAnalytics.set(false)
            }
        }
    }
}

dependencies {
    implementation(projects.multiplatform)
    implementation(libs.android.activityCompose)
    implementation(libs.android.navigation3Runtime)
    implementation(libs.jetbrains.composeResources)
    implementation(libs.android.roomRuntime)
    implementation(libs.android.sqliteBundled)
    implementation(libs.android.fragment)
    implementation(libs.appmetrica.analytics)
    debugImplementation(libs.leakcanary.android)
    "googleplayImplementation"(libs.google.play.reviewKtx)
    "googleplayImplementation"(libs.google.play.appUpdate)
    "rustoreImplementation"(libs.rustore.pay)
    "rustoreImplementation"(libs.rustore.review)
    "rustoreImplementation"(libs.rustore.appupdate)
}

configurations.configureEach {
    if (name.endsWith("ReleaseRuntimeClasspath") || name.endsWith("ReleaseCompileClasspath")) {
        exclude(group = "org.jetbrains.compose.ui", module = "ui-tooling")
    }

    exclude(group = "io.appmetrica.analytics", module = "analytics-ad-revenue")
    exclude(group = "io.appmetrica.analytics", module = "analytics-apphud")
    exclude(group = "io.appmetrica.analytics", module = "analytics-billing")
    exclude(group = "io.appmetrica.analytics", module = "analytics-identifiers")
    exclude(group = "io.appmetrica.analytics", module = "analytics-id-sync")
    exclude(group = "io.appmetrica.analytics", module = "analytics-location")
    exclude(group = "io.appmetrica.analytics", module = "analytics-ndkcrashes")
    exclude(group = "io.appmetrica.analytics", module = "analytics-screenshot")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk8")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk7")
}

tasks.named("check") {
    dependsOn("lintGoogleplayDebug", "lintRustoreDebug")
}
