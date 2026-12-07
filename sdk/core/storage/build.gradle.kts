import org.jetbrains.kotlin.gradle.dsl.JvmTarget

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    kotlin("plugin.serialization") version libs.versions.kotlin
}

kotlin {
    android {
        namespace = "net.bradball.teetimecaddie.core.storage"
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
            implementation(libs.kotlinx.coroutines)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kermit.core)
            implementation(libs.multiplatform.settings)
            implementation(libs.firebase.mpp.firestore)
            implementation(libs.firebase.mpp.storage)
            implementation(project(":sdk:core:models"))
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
