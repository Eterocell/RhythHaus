import com.eterocell.gradle.architecture.configureArchitectureProcessor

plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

kotlin {
    explicitApi()
}

configureArchitectureProcessor()
