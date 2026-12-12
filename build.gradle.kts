import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.FailOnSeverity

val libsCatalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

plugins {
    alias(libs.plugins.jetbrains.kotlinMultiplatform) apply false
    alias(libs.plugins.jetbrains.kotlinJvm) apply false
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
    afterEvaluate {
        tasks.withType<Detekt>().configureEach {
            source = source.matching {
                exclude { element ->
                    element.file.invariantSeparatorsPath.contains("/build/")
                }
            }
            // detekt анализирует expect/actual из commonMain и androidMain как один модуль.
            // https://github.com/detekt/detekt/issues/9602
            if (name == "detektMainAndroid") {
                source = source.matching {
                    exclude { element ->
                        element.file.invariantSeparatorsPath.contains("/androidMain/")
                    }
                }
            }
        }
    }

    plugins.withId("com.android.application") { apply(plugin = "dev.detekt") }
    plugins.withId("org.jetbrains.kotlin.multiplatform") { apply(plugin = "dev.detekt") }
    plugins.withId("org.jetbrains.kotlin.jvm") { apply(plugin = "dev.detekt") }

    plugins.withId("dev.detekt") {
        dependencies {
            add("detektPlugins", libsCatalog.findLibrary("detekt-ktlintWrapper").get())
            add("detektPlugins", libsCatalog.findLibrary("detekt-composeRules").get())
            add("detektPlugins", project(":detekt-rules-custom"))
        }

        tasks.withType<Detekt>().configureEach {
            dependsOn(":detekt-rules-custom:assemble")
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

        tasks.matching { it.name == "check" }.configureEach {
            dependsOn(
                tasks.matching { task ->
                    task.name == "detektMain" || task.name == "detektMainAndroid"
                },
            )
        }
    }
}
