import org.jetbrains.kotlin.gradle.dsl.JvmTarget

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.mokoresources)
}

kotlin {
    android {
        namespace = "net.bradball.teetimecaddie.features.teetimes"
        compileSdk = 36
        minSdk = 24
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        androidResources {
            enable = true
        }
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines)
            implementation(libs.kermit.core)
            api(libs.mokoresources.api)
            implementation(libs.kotlinx.datetime)
            implementation(project(":sdk:core:analytics"))
            implementation(project(":sdk:core:models"))
            implementation(project(":sdk:core:storage"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.mokoresources.test)
        }
    }
}

multiplatformResources {
    resourcesPackage.set("net.bradball.teetimecaddie.features.teetimes")
    resourcesClassName.set("TTR")
    iosBaseLocalizationRegion = "en"
}
