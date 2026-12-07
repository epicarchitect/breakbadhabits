import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.FailOnSeverity
import org.gradle.api.artifacts.VersionCatalogsExtension

val libsCatalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

plugins {
    alias(libs.plugins.jetbrains.kotlinMultiplatform) apply false
    alias(libs.plugins.jetbrains.composeCompiler) apply false
    alias(libs.plugins.jetbrains.compose) apply false
    alias(libs.plugins.jetbrains.serialization) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlinMultiplatformLibrary) apply false
    alias(libs.plugins.google.ksp) apply false
    alias(libs.plugins.appmetrica) apply false
    alias(libs.plugins.detekt) apply false
}

subprojects {
    plugins.withId("com.android.application") { apply(plugin = "dev.detekt") }
    plugins.withId("org.jetbrains.kotlin.multiplatform") { apply(plugin = "dev.detekt") }

    plugins.withId("dev.detekt") {
        dependencies {
            add("detektPlugins", libsCatalog.findLibrary("detekt-ktlintWrapper").get())
            add("detektPlugins", libsCatalog.findLibrary("detekt-composeRules").get())
        }

        tasks.withType<Detekt>().configureEach {
            buildUponDefaultConfig.set(true)
            config.setFrom(rootProject.file("config/detekt/detekt.yml"))
            basePath.set(rootProject.projectDir.absolutePath)
            jvmTarget.set("21")
            failOnSeverity.set(FailOnSeverity.Warning)
            parallel.set(true)
        }

        tasks.named<Detekt>("detekt") {
            source = fileTree(projectDir) {
                include("src/**/*.kt")
            }
        }
    }
}
