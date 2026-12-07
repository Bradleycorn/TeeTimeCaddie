import org.jetbrains.kotlin.gradle.dsl.JvmTarget

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    kotlin("plugin.serialization") version libs.versions.kotlin
}

kotlin {
    android {
        namespace = "net.bradball.teetimecaddie.core.analytics"
        compileSdk = 36
        minSdk = 24
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        withHostTest { }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        all {
            languageSettings {
                optIn("kotlin.experimental.ExperimentalObjCRefinement")
            }
        }

        commonMain.dependencies {
            implementation(libs.firebase.mpp.config)
            implementation(libs.firebase.mpp.crashlytics)
            implementation(libs.firebase.mpp.performance)
            implementation(libs.kermit.core)
            implementation(libs.kotlinx.serialization.core)
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-properties:1.9.0")
            implementation("org.jetbrains.kotlin:kotlin-reflect:2.0.21")
            implementation(project(":sdk:core:extensions"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }

        androidMain.dependencies {
            // GitLive declares Firebase deps unversioned on its compile variant; the BOM pins them.
            implementation(project.dependencies.platform(libs.firebase.bom))
        }
    }
}
