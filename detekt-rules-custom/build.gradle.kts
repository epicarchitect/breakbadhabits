import org.gradle.api.plugins.jvm.JvmTestSuite

plugins {
    alias(libs.plugins.jetbrains.kotlinJvm)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    compileOnly(libs.detekt.api)
    testImplementation(libs.detekt.test)
}

testing {
    suites {
        named<JvmTestSuite>("test") {
            useJUnitJupiter()
        }
    }
}
