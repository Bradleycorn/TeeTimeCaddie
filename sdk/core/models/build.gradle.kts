import org.jetbrains.kotlin.gradle.dsl.JvmTarget

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.mokoresources)
}

kotlin {
    android {
        namespace = "net.bradball.teetimecaddie.core.models"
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
            api(libs.kotlinx.datetime)
            api(libs.mokoresources.api)
            implementation(project(":sdk:core:analytics"))
            implementation(project(":sdk:core:extensions"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.mokoresources.test)
        }
    }
}

multiplatformResources {
    resourcesPackage.set("net.bradball.teetimecaddie.core.models")
    resourcesClassName.set("GR")
    iosBaseLocalizationRegion = "en"
}

//tasks.matching { it.name == "kspKotlinIosX64" }.configureEach {
//    dependsOn(tasks.getByName("generateMRiosX64Main"))
//}
//tasks.matching { it.name == "kspKotlinIosArm64" }.configureEach {
//    dependsOn(tasks.getByName("generateMRiosArm64Main"))
//}
//tasks.matching { it.name == "kspKotlinIosSimulatorArm64" }.configureEach {
//    dependsOn(tasks.getByName("generateMRiosSimulatorArm64Main"))
//}
