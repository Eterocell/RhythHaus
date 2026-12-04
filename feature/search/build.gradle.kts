import com.eterocell.gradle.architecture.ControlledComposeResourcesExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("build-logic.kmp.feature.impl")
    id("build-logic.android.kmp.library")
    id("build-logic.compose-resources")
    alias(libs.plugins.compose.compiler)
}

extensions.configure<ControlledComposeResourcesExtension>(
    "architectureComposeResources") {
        namespace("rhythhaus.feature.search.generated.resources")
    }

kotlin {
    android {
        namespace = "com.eterocell.rhythhaus.search"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions.jvmTarget.set(JvmTarget.JVM_11)
        withHostTest {}
        androidResources { enable = true }
    }
    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(projects.feature.library.api)
            api(libs.compose.runtime)
            api(libs.compose.ui)
            implementation(projects.core.ui)
            implementation(libs.compose.foundation)
            // SearchScreen.kt calls withContext/Dispatchers directly; do not
            // rely on core:ui leaking coroutines transitively.
            implementation(libs.kotlinx.coroutinesCore)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.material3)
            implementation(libs.miuix.ui)
        }
        commonTest.dependencies { implementation(libs.kotlin.test) }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
    }
}
