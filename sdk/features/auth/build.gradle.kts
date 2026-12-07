import org.jetbrains.kotlin.gradle.dsl.JvmTarget

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.mokoresources)
}

kotlin {
    android {
        namespace = "net.bradball.teetimecaddie.features.auth"
        compileSdk = 36
        minSdk = 24
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        withHostTest {
            // moko-resources' generated accessors reference this module's R class, which host tests
            // only get on their classpath when Android resources are included.
            isIncludeAndroidResources = true
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines)
            implementation(libs.firebase.mpp.auth)
            implementation(libs.kermit.core)
            api(libs.mokoresources.api)
            implementation(project(":sdk:core:extensions"))
            implementation(project(":sdk:core:analytics"))
            implementation(project(":sdk:core:models"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.mokoresources.test)
        }

        androidMain {
            dependencies {
                // GitLive declares Firebase deps unversioned on its compile variant; the BOM pins them.
                implementation(project.dependencies.platform(libs.firebase.bom))
                implementation("com.google.firebase:firebase-auth-ktx:23.2.1")
            }
        }
    }
}

multiplatformResources {
    resourcesPackage.set("net.bradball.teetimecaddie.features.auth")
    resourcesClassName.set("AR")
    iosBaseLocalizationRegion = "en"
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
