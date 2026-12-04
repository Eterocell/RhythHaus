import com.eterocell.gradle.buildinfo.GenerateRhythHausBuildInfoTask
import com.eterocell.gradle.buildinfo.RhythHausBuildInfo
import com.eterocell.gradle.buildinfo.VerifyRhythHausVersionOverrideTask
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

// Resolved once during configuration: a throwing fallback provider cannot be
// serialized into the
// task state, which breaks the configuration cache for every module applying
// this convention.
val rhythHausVersionName: String =
    providers
        .gradleProperty("rhythhaus.versionName")
        .orNull
        ?.takeIf(String::isNotBlank)
        ?: throw GradleException(
            "Missing required Gradle property 'rhythhaus.versionName'")

val generatedBuildInfoRoot =
    layout.buildDirectory.dir("generated/rhythHausBuildInfo/commonMain/kotlin")
val generateRhythHausBuildInfo =
    tasks.register<GenerateRhythHausBuildInfoTask>(
        "generateRhythHausBuildInfo") {
            versionName.set(rhythHausVersionName)
            outputFile.set(
                generatedBuildInfoRoot.map {
                    it.file(
                        "${RhythHausBuildInfo.PACKAGE_PATH}/${RhythHausBuildInfo.FILE_NAME}")
                },
            )
        }

extensions.getByType<KotlinMultiplatformExtension>().sourceSets {
    commonMain { kotlin.srcDir(generatedBuildInfoRoot) }
}

tasks.withType<KotlinCompilationTask<*>>().configureEach {
    dependsOn(generateRhythHausBuildInfo)
}

// KSP reads the generated directory directly, but KSP's task types are not on
// this script's
// compile classpath; matching by name keeps the declared producer/consumer edge
// explicit.
tasks
    .matching { it.name.startsWith("ksp", ignoreCase = true) }
    .configureEach {
        dependsOn(generateRhythHausBuildInfo)
    }

tasks.register<VerifyRhythHausVersionOverrideTask>(
    "verifyRhythHausVersionOverride") {
        // Tolerate modules without a `jvm()` target instead of failing at
        // task-graph time.
        dependsOn(tasks.matching { it.name == "compileKotlinJvm" })
        expectedVersionName.set(rhythHausVersionName)
        generatedFile.set(generateRhythHausBuildInfo.flatMap { it.outputFile })
    }

tasks.withType<Test>().configureEach {
    systemProperty("rhythhaus.rootDir", rootProject.projectDir.absolutePath)
}
