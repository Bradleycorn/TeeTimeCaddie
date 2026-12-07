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
        androidResources {
            enable = true
        }
        withHostTest { }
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
            implementation(project(":sdk:core:storage"))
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
