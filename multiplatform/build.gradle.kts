plugins {
    alias(libs.plugins.jetbrains.kotlinMultiplatform)
    alias(libs.plugins.jetbrains.composeCompiler)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.jetbrains.serialization)
    alias(libs.plugins.android.kotlinMultiplatformLibrary)
    alias(libs.plugins.android.room)
    alias(libs.plugins.google.ksp)
}

kotlin {
    jvmToolchain(21)

    android {
        namespace = "epicarchitect.breakbadhabits.multiplatform"
        minSdk = 31
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        androidResources.enable = true
        withHostTest {}
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach {
        it.binaries.framework {
            baseName = "KMPLib"
            freeCompilerArgs = listOf("-Xbinary=bundleId=$baseName")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.epicarchitect.epicCalendarCompose)
            implementation(libs.jetbrains.composeFoundation)
            implementation(libs.jetbrains.composeResources)
            implementation(libs.jetbrains.composeMaterial3)
            implementation(libs.material3Adaptive)
            implementation(libs.reorderable)
            implementation(libs.jetbrains.composeUiToolingPreview)
            implementation(libs.jetbrains.composeMaterialIconsExtended)
            implementation(libs.jetbrains.kotlinDatetime)
            implementation(libs.jetbrains.kotlinCoroutinesCore)
            implementation(libs.jetbrains.collectionsImmutable)
            implementation(libs.jetbrains.navigation3Ui)
            implementation(libs.jetbrains.serializationJson)
            implementation(libs.android.roomRuntime)
            implementation(libs.ktor.clientCore)
            implementation(libs.ktor.clientContentNegotiation)
            implementation(libs.ktor.serializationKotlinxJson)
        }
        androidMain.dependencies {
            implementation(libs.android.activityCompose)
            implementation(libs.jetbrains.composeUiTooling)
            implementation(libs.ktor.clientOkHttp)
        }
        iosMain.dependencies {
            implementation(libs.android.sqliteBundled)
            implementation(libs.ktor.clientDarwin)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        optIn.addAll("kotlin.uuid.ExperimentalUuidApi")
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

compose.resources {
    packageOfResClass = "epicarchitect.breakbadhabits.resources"
}

dependencies {
    add("kspAndroid", libs.android.roomCompiler)
    add("kspIosArm64", libs.android.roomCompiler)
    add("kspIosSimulatorArm64", libs.android.roomCompiler)
}
