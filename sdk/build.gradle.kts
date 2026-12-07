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
        // Every other SDK module pins this. :sdk did not, so it compiled to Java 21 bytecode while
        // the Android app expects 17 — invisible until a :sdk type (SessionManager) first appeared
        // in KSP-generated Java and javac had to read the class file.
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        withHostTest {
            // moko-resources' generated accessors reference this module's R class, which host tests
            // only get on their classpath when Android resources are included.
            isIncludeAndroidResources = true

            // SessionManager takes an EventManager, whose Kermit logger reaches android.os.Process
            // on construction. These tests exercise session logic, not Android behaviour, so let
            // the unmocked framework calls return defaults rather than throwing.
            isReturnDefaultValues = true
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
            export(project(":sdk:features:games"))
            export(project(":sdk:features:players"))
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
            api(project(":sdk:features:games"))
            api(project(":sdk:features:players"))
            implementation(project(":sdk:core:storage"))
            implementation(libs.multiplatform.settings)
            implementation(libs.firebase.mpp.auth)
            implementation(libs.firebase.mpp.firestore)
            // Only so the init block can point Storage at the emulator; the actual avatar
            // reads and writes live in :sdk:core:storage.
            implementation(libs.firebase.mpp.storage)
            api(libs.kotlinx.datetime)
        }

        commonTest.dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
        }

        androidMain {
            dependencies {
                // GitLive declares Firebase deps unversioned on its compile variant; the BOM pins them.
                implementation(project.dependencies.platform(libs.firebase.bom))
            }
        }
    }
}

// iOS test binaries cannot be linked in this project.
//
// GitLive's Firebase modules bake `-framework FirebaseCore` (and friends) into their linker
// options, but those frameworks only exist inside the iOS app's SPM checkout — so `ld` fails with
// "framework 'FirebaseCore' not found" for any module that depends on them, directly or
// transitively. This predates TTC-67: the old :sdk:features:teetimes module always had it.
//
// The tests in these modules are platform-agnostic Kotlin with no expect/actual, so running them
// on the JVM gives equivalent coverage. Disabling the iOS test tasks is what keeps `./gradlew
// build` meaningful — otherwise it fails for a reason unrelated to the code under test, and a real
// failure would be indistinguishable from this one.
//
// Any module that gains tests and depends on GitLive Firebase will need the same block. The fix is
// to stop depending on GitLive in shared code, at which point all of this can go.
tasks.matching {
    (it.name.startsWith("link") && it.name.contains("TestIos")) ||
        it.name.matches(Regex("ios[A-Za-z0-9]*Test"))
}.configureEach {
    enabled = false
}
