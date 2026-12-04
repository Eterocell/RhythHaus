import java.nio.file.Files
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.CommandLineArgumentProvider
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val nativeAudioResourceRoot =
    layout.buildDirectory.dir("generated/nativeAudioResources/jvmMain")
val macosAudioResourceArch =
    when (System.getProperty("os.arch").lowercase()) {
        "aarch64",
        "arm64" -> "macos-aarch64"
        else -> "macos-x64"
    }
val macosAudioHelperOutputFile =
    layout.buildDirectory
        .file(
            "generated/nativeAudioResources/jvmMain/native/$macosAudioResourceArch/librhythhaus_audio.dylib",
        )
        .get()
        .asFile
val macosAudioHelperSourceFile =
    layout.projectDirectory
        .file("src/nativeInterop/macos/rhythhaus_audio.mm")
        .asFile
val macosJniIncludeDirectory =
    providers.systemProperty("java.home").map { File(it, "include") }
val buildMacosAudioHelper =
    tasks.register("buildMacosAudioHelper", Exec::class) {
        val jniIncludeDirectory = macosJniIncludeDirectory
        val outputDirectory = macosAudioHelperOutputFile.parentFile
        inputs.file(macosAudioHelperSourceFile)
        inputs
            .dir(jniIncludeDirectory)
            .withPropertyName("jniIncludeDirectory")
            .withPathSensitivity(PathSensitivity.RELATIVE)
        outputs.file(macosAudioHelperOutputFile)
        executable = "clang++"
        argumentProviders.add(
            CommandLineArgumentProvider {
                val include = jniIncludeDirectory.get()
                listOf(
                    "-I${include.absolutePath}",
                    "-I${include.resolve("darwin").absolutePath}",
                )
            },
        )
        args(
            "-dynamiclib",
            "-std=c++17",
            "-fobjc-arc",
            "-framework",
            "Foundation",
            "-framework",
            "AVFoundation",
            "-framework",
            "MediaPlayer",
            "-framework",
            "AppKit",
            "-framework",
            "CoreAudio",
            macosAudioHelperSourceFile.absolutePath,
            "-o",
            macosAudioHelperOutputFile.absolutePath)
        doFirst { Files.createDirectories(outputDirectory.toPath()) }
    }

plugins {
    id("build-logic.kmp.core")
    id("build-logic.android.kmp.library")
}

kotlin {
    jvm()
    iosArm64()
    iosSimulatorArm64()
    android {
        namespace = "com.eterocell.rhythhaus.playback"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
        withHostTest {}
    }
    sourceSets {
        jvmMain {
            resources.srcDir(
                files(nativeAudioResourceRoot).builtBy(buildMacosAudioHelper))
        }
        commonMain.dependencies {
            api(projects.core.model)
            api(libs.kotlinx.coroutinesCore)
            implementation(projects.core.platform)
            implementation(libs.kermit)
        }
        androidMain.dependencies {
            implementation(libs.androidx.media3.exoplayer)
            implementation(libs.androidx.media3.session)
        }
        commonTest.dependencies { implementation(libs.kotlin.test) }
    }
}

// The JVM bridge releases its native player through java.lang.ref.Cleaner
// rather than finalization (JEP 421). Disable finalization for the JVM tests
// so a regression back to finalize-based cleanup fails here.
tasks.withType<Test>().configureEach {
    jvmArgs("--finalization=disabled")
}
