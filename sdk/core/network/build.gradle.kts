import org.jetbrains.kotlin.gradle.dsl.JvmTarget

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    kotlin("plugin.serialization") version libs.versions.kotlin
}

kotlin {
    android {
        namespace = "net.bradball.teetimecaddie.core.network"
        compileSdk = 36
        minSdk = 24
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        all {
            languageSettings {
                optIn("kotlinx.serialization.ExperimentalSerializationApi")
            }
        }

        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.bundles.ktor.common)
            implementation(libs.kermit.core)
            implementation(project(":sdk:core:analytics"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
