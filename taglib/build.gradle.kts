import com.eterocell.gradle.android.RhythHausAndroidAbiContractExtension
import javax.inject.Inject
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("build-logic.android.abi-contract")
    alias(libs.plugins.kotlin.multiplatform)
    id("build-logic.android.kmp.library")
}

val nativeTagLibResourceRoot =
    layout.buildDirectory.dir("generated/nativeTagLibResources/jvmMain")
val macosTagLibResourceArch =
    when (System.getProperty("os.arch").lowercase()) {
        "aarch64",
        "arm64" -> "macos-aarch64"
        else -> "macos-x64"
    }
val macosCmakeArch =
    when (System.getProperty("os.arch").lowercase()) {
        "aarch64",
        "arm64" -> "arm64"
        else -> "x86_64"
    }
val macosTagLibHelperOutputFile =
    layout.buildDirectory
        .file(
            "generated/nativeTagLibResources/jvmMain/native/$macosTagLibResourceArch/librhythhaus_taglib.dylib")
        .get()
        .asFile
val nativeTagLibDirectory = layout.projectDirectory.dir("native").asFile
val macosTagLibHelperBuildDirectory =
    layout.buildDirectory
        .dir("native/macosTagLibHelper-$macosCmakeArch")
        .get()
        .asFile
val macosTagLibHelperBuiltFile =
    macosTagLibHelperBuildDirectory.resolve("librhythhaus_taglib.dylib")
val javaHomePath = providers.systemProperty("java.home").get()

val macosTagLibHelperOutputFileValue = macosTagLibHelperOutputFile
val buildMacosTagLibHelper =
    tasks.register("buildMacosTagLibHelper", Exec::class) {
        inputs.dir(nativeTagLibDirectory)
        outputs.file(macosTagLibHelperOutputFileValue)
        // The shell step below creates the output directory with cmake -E, so
        // no configuration-time mkdirs() (which also broke the config cache).
        environment("JAVA_HOME", javaHomePath)
        executable = "/bin/sh"
        args(
            "-c",
            """
        set -eu
        cmake -S '${nativeTagLibDirectory.absolutePath}' -B '${macosTagLibHelperBuildDirectory.absolutePath}' \
          -DCMAKE_BUILD_TYPE=Release \
          -DCMAKE_OSX_ARCHITECTURES='$macosCmakeArch' \
          -DCMAKE_LIBRARY_OUTPUT_DIRECTORY='${macosTagLibHelperBuildDirectory.absolutePath}' \
          -DCMAKE_EXPORT_COMPILE_COMMANDS=ON \
          -DRHYTHHAUS_TAGLIB_BUILD_JNI=ON
        cmake --build '${macosTagLibHelperBuildDirectory.absolutePath}' --target rhythhaus_taglib --config Release --parallel
        cmake -E make_directory '${macosTagLibHelperOutputFile.parentFile.absolutePath}'
        cmake -E copy_if_different '${macosTagLibHelperBuiltFile.absolutePath}' '${macosTagLibHelperOutputFile.absolutePath}'
        """
                .trimIndent(),
        )
    }

// iOS static TagLib builds for Kotlin/Native cinterop

data class IosTagLibBuild(
    val targetName: String,
    val sdk: String,
    val arch: String,
)

val iosTagLibDeploymentTarget =
    providers
        .environmentVariable("IPHONEOS_DEPLOYMENT_TARGET")
        .orElse(providers.gradleProperty("rhythhaus.ios.deploymentTarget"))

val iosTagLibBuilds =
    listOf(
        IosTagLibBuild(
            targetName = "iosArm64", sdk = "iphoneos", arch = "arm64"),
        IosTagLibBuild(
            targetName = "iosSimulatorArm64",
            sdk = "iphonesimulator",
            arch = "arm64"),
    )

val iosCinteropDirectory = project.file("src/nativeInterop/cinterop")

val iosTagLibStaticLibraries = iosTagLibBuilds.associate { build ->
    build.targetName to
        layout.buildDirectory
            .file(
                "generated/iosTagLib/${build.targetName}/librhythhaus_taglib.a")
            .get()
            .asFile
}

val iosTagLibUpstreamLibraries = iosTagLibBuilds.associate { build ->
    build.targetName to
        layout.buildDirectory
            .file("generated/iosTagLib/${build.targetName}/libtag.a")
            .get()
            .asFile
}

val iosNativeBuildTasks = iosTagLibBuilds.associate { build ->
    val buildDirectory =
        layout.buildDirectory
            .dir("native/taglib-${build.targetName}")
            .get()
            .asFile
    val outputLibrary = iosTagLibStaticLibraries.getValue(build.targetName)
    val upstreamLib = iosTagLibUpstreamLibraries.getValue(build.targetName)
    val taskName =
        "buildIosTagLibHelper${build.targetName.replaceFirstChar { it.uppercase() }}"
    val upstreamTagLibDir = buildDirectory.absolutePath
    build.targetName to
        tasks.register(taskName, Exec::class) {
            inputs.dir(nativeTagLibDirectory)
            inputs.property(
                "iosTagLibDeploymentTarget", iosTagLibDeploymentTarget)
            outputs.file(outputLibrary)
            outputs.file(upstreamLib)
            doFirst {
                outputLibrary.parentFile.mkdirs()
            }
            executable = "/bin/sh"
            args(
                "-c",
                """
            set -eu
            SDK_PATH=$(xcrun --sdk ${build.sdk} --show-sdk-path)
            cmake -S '${nativeTagLibDirectory.absolutePath}' -B '${buildDirectory.absolutePath}' \
              -DCMAKE_BUILD_TYPE=Release \
              -DCMAKE_SYSTEM_NAME=iOS \
              -DCMAKE_OSX_SYSROOT="${'$'}SDK_PATH" \
              -DCMAKE_OSX_ARCHITECTURES='${build.arch}' \
              -DCMAKE_OSX_DEPLOYMENT_TARGET='${iosTagLibDeploymentTarget.get()}' \
              -DCMAKE_XCODE_ATTRIBUTE_ONLY_ACTIVE_ARCH=NO \
              -DCMAKE_LIBRARY_OUTPUT_DIRECTORY='${buildDirectory.absolutePath}' \
              -DCMAKE_ARCHIVE_OUTPUT_DIRECTORY='${buildDirectory.absolutePath}' \
              -DCMAKE_EXPORT_COMPILE_COMMANDS=ON \
              -DRHYTHHAUS_TAGLIB_BUILD_STATIC=ON
            cmake --build '${buildDirectory.absolutePath}' --target rhythhaus_taglib --config Release --parallel
            cmake -E copy_if_different '${buildDirectory.resolve("librhythhaus_taglib.a").absolutePath}' '${outputLibrary.absolutePath}'
            cmake -E copy_if_different '$upstreamTagLibDir/libtag.a' '${upstreamLib.absolutePath}'
            """
                    .trimIndent(),
            )
        }
}

// Android NDK native TagLib builds per ABI

val androidNdkVersion = "30.0.16248370"
val androidHome =
    providers
        .environmentVariable("ANDROID_HOME")
        .orElse(providers.environmentVariable("ANDROID_SDK_ROOT"))
        .orElse(
            providers.provider {
                val localProperties = project.file("local.properties")
                if (localProperties.isFile) {
                    localProperties
                        .readLines()
                        .firstOrNull { it.startsWith("sdk.dir=") }
                        ?.substringAfter("sdk.dir=")
                        ?.trim()
                } else {
                    null
                }
            },
        )
        .orElse("${System.getProperty("user.home")}/Library/Android/sdk")
val androidNdkDir = androidHome.map { file("$it/ndk/$androidNdkVersion") }
val androidTagLibToolchainFile = androidNdkDir.map {
    it.resolve("build/cmake/android.toolchain.cmake")
}

val androidTagLibAbis =
    extensions.getByType<RhythHausAndroidAbiContractExtension>().abis.get()
val androidTagLibMinSdk = libs.versions.android.minSdk.get().toInt()

val androidTagLibOutputRoot =
    layout.buildDirectory.dir("generated/androidNativeLibs").get().asFile

// NDK ABI names the helper can build; validated once so an unexpected ABI
// fails with its own message instead of inside a lazy per-ABI mapping.
val androidNdAbiByGradleAbi =
    mapOf(
        "arm64-v8a" to "aarch64-linux-android",
        "armeabi-v7a" to "armv7a-linux-androideabi",
        "x86_64" to "x86_64-linux-android",
    )
val unsupportedAndroidTagLibAbis =
    androidTagLibAbis - androidNdAbiByGradleAbi.keys

require(unsupportedAndroidTagLibAbis.isEmpty()) {
    "Android TagLib helper cannot build ABI(s) $unsupportedAndroidTagLibAbis; " +
        "supported: ${androidNdAbiByGradleAbi.keys}"
}

val androidNativeBuildTasks =
    androidTagLibAbis
        .map { abi ->
            // CMake caches the compiler selection in its build directory.
            val buildDir =
                layout.buildDirectory
                    .dir("native/androidTagLibHelper-$abi/$androidNdkVersion")
                    .get()
                    .asFile
            val outputSo =
                androidTagLibOutputRoot.resolve("$abi/librhythhaus_taglib.so")

            abi to
                tasks.register("buildAndroidTagLibHelper-$abi", Exec::class) {
                    inputs.dir(nativeTagLibDirectory)
                    inputs.property("ndkVersion", androidNdkVersion)
                    inputs.property("abi", abi)
                    inputs.property(
                        "ndkToolchainPath",
                        androidTagLibToolchainFile.map { it.absolutePath },
                    )
                    outputs.file(outputSo)
                    executable = "/bin/sh"
                    args(
                        "-c",
                        """
            set -eu
            if [ ! -f '${androidTagLibToolchainFile.get().absolutePath}' ]; then
              echo 'Android NDK $androidNdkVersion not found at ${androidNdkDir.get()}; set ANDROID_HOME or ANDROID_SDK_ROOT to a valid SDK' >&2
              exit 1
            fi
            cmake -E make_directory '${outputSo.parentFile.absolutePath}'
            cmake -S '${nativeTagLibDirectory.absolutePath}' -B '${buildDir.absolutePath}' \
              -DCMAKE_BUILD_TYPE=Release \
              -DCMAKE_TOOLCHAIN_FILE='${androidTagLibToolchainFile.get().absolutePath}' \
              -DANDROID_ABI=$abi \
              -DANDROID_PLATFORM=android-$androidTagLibMinSdk \
              -DANDROID_STL=c++_static \
              -DCMAKE_LIBRARY_OUTPUT_DIRECTORY='${buildDir.absolutePath}' \
              -DCMAKE_EXPORT_COMPILE_COMMANDS=ON \
              -DRHYTHHAUS_TAGLIB_BUILD_JNI=ON
            cmake --build '${buildDir.absolutePath}' --target rhythhaus_taglib --config Release --parallel
            cmake -E copy_if_different '${buildDir.resolve("librhythhaus_taglib.so").absolutePath}' '${outputSo.absolutePath}'
            """
                            .trimIndent(),
                    )
                }
        }
        .toMap()

val buildAllAndroidTagLibHelpers =
    tasks.register("buildAllAndroidTagLibHelpers") {
        dependsOn(androidNativeBuildTasks.values)
    }

abstract class PackageAndroidTagLibJniLibs : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val nativeLibs: DirectoryProperty

    @get:OutputDirectory abstract val jniLibs: DirectoryProperty

    @get:Inject abstract val fileSystem: FileSystemOperations

    @TaskAction
    fun syncLibraries() {
        fileSystem.sync {
            from(nativeLibs)
            into(jniLibs)
            include("*/librhythhaus_taglib.so")
        }
    }
}

val packageAndroidTagLibJniLibs =
    tasks.register<PackageAndroidTagLibJniLibs>("packageAndroidTagLibJniLibs") {
        dependsOn(buildAllAndroidTagLibHelpers)
        nativeLibs.set(androidTagLibOutputRoot)
    }

androidComponents.onVariants { variant ->
    checkNotNull(variant.sources.jniLibs)
        .addGeneratedSourceDirectory(
            packageAndroidTagLibJniLibs, PackageAndroidTagLibJniLibs::jniLibs)
}

kotlin {
    jvm()

    android {
        namespace = "com.eterocell.rhythhaus.taglib"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        // Android native TagLib packaging uses the same native/CMake
        // FetchContent-pinned upstream
        // github.com/taglib/taglib source as JVM/macOS (v2.3 commit
        // 1b94b93762636ebe5733180c3e825be4621e4c7f).
        androidResources {
            enable = true
        }

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {}
    }

    sourceSets.androidMain {
        // AGP 9.5.3 adds a jniLibs sibling for each resources directory after
        // onVariants.
        // TagLib has no static Android resources. Omit that default root so old
        // local
        // JNI binaries cannot take precedence over the generated JNI source.
        resources.setSrcDirs(emptyList<String>())
    }

    listOf(
            iosArm64(),
            iosSimulatorArm64(),
        )
        .forEach { iosTarget ->
            val targetName = iosTarget.name
            val staticLibrary = iosTagLibStaticLibraries.getValue(targetName)
            val upstreamLibrary =
                iosTagLibUpstreamLibraries.getValue(targetName)
            val nativeBuildTask = iosNativeBuildTasks.getValue(targetName)
            val generatedDefFile =
                layout.buildDirectory.file(
                    "generated/cinteropDefs/$targetName/rh_taglib.def")
            val templateFile =
                project.file("src/nativeInterop/cinterop/rh_taglib.def")
            val generateDefTask =
                tasks.register("generateDef$targetName") {
                    dependsOn(nativeBuildTask)
                    inputs.file(templateFile)
                    outputs.file(generatedDefFile)
                    val targetOutputFile = generatedDefFile.get().asFile
                    val libDir = staticLibrary.parentFile.absolutePath
                    doLast {
                        val template = templateFile.readText()
                        check(
                            template.contains("# GENERATED_LIBRARY_PATH") &&
                                template.contains(
                                    "# GENERATED_STATIC_LIBRARY")) {
                                "cinterop def template is missing a generated marker: ${templateFile.path}"
                            }
                        targetOutputFile.parentFile.mkdirs()
                        val resolved =
                            template
                                .replace(
                                    "# GENERATED_LIBRARY_PATH",
                                    "libraryPaths = $libDir",
                                )
                                .replace(
                                    "# GENERATED_STATIC_LIBRARY",
                                    "staticLibraries = librhythhaus_taglib.a libtag.a",
                                )
                        targetOutputFile.writeText(resolved)
                    }
                }
            iosTarget.compilations.getByName("main") {
                cinterops.create("rh_taglib") {
                    defFile(generatedDefFile)
                    includeDirs(project.file("native/include"))
                }
            }
            iosTarget.binaries.all {
                linkerOpts("-lc++")
            }
            iosTarget.compilations.configureEach {
                compileTaskProvider.configure {
                    dependsOn(generateDefTask, nativeBuildTask)
                }
            }
            tasks
                .named(
                    "cinteropRh_taglib${targetName.replaceFirstChar { it.uppercase() }}")
                .configure { dependsOn(generateDefTask) }
        }

    sourceSets {
        jvmMain {
            resources.srcDir(nativeTagLibResourceRoot)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

tasks
    .matching {
        it.name in setOf("jvmProcessResources", "processJvmMainResources")
    }
    .configureEach {
        dependsOn(buildMacosTagLibHelper)
    }
