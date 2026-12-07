@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.mokoresources)
    alias(libs.plugins.skie)
}

kotlin {
    android {
        namespace = "net.bradball.teetimecaddie"
        compileSdk = 36
        minSdk = 24
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        androidResources {
            enable = true
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach {
        it.binaries.framework {
            baseName = "TeeTimeCaddieKit"
            isStatic = true
            binaryOption("bundleId", "${project.group}.teetimecaddiekit")

            export(project(":sdk:core:analytics"))
            export(project(":sdk:core:extensions"))
            export(project(":sdk:core:models"))
            export(project(":sdk:features:auth"))
            export(project(":sdk:features:teetimes"))
            export(libs.mokoresources.api)
            export(libs.kotlinx.datetime)
            export(libs.nsexceptionkt)
        }
    }

    sourceSets {

        appleMain.dependencies {
            api(libs.nsexceptionkt)
        }

        commonMain.dependencies {
            api(project(":sdk:core:analytics"))
            api(project(":sdk:core:extensions"))
            api(project(":sdk:core:models"))
            api(project(":sdk:features:auth"))
            api(project(":sdk:features:teetimes"))
            implementation(project(":sdk:core:storage"))
            implementation(libs.multiplatform.settings)
            implementation(libs.firebase.mpp.auth)
            implementation(libs.firebase.mpp.firestore)
            api(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
                implementation(kotlin("test"))
        }

        androidMain {
            dependencies {
                // GitLive declares Firebase deps unversioned on its compile variant; the BOM pins them.
                implementation(project.dependencies.platform(libs.firebase.bom))
            }
        }
    }
}
