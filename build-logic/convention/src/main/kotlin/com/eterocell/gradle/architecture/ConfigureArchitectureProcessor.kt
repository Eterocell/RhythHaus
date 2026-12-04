package com.eterocell.gradle.architecture

import com.google.devtools.ksp.gradle.KspExtension
import java.io.File
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

private const val ARCHITECTURE_PROCESSOR_PATH = ":architecture-processor"

/**
 * Applies KSP and registers the architecture processor for every non-metadata MAIN compilation.
 *
 * This is a no-op when the build does not include [ARCHITECTURE_PROCESSOR_PATH]: the conventions are
 * shared with consumers and functional-test fixtures that model a stripped-down build without the
 * processor, so an absent processor must not fail configuration.
 *
 * `architecture.packageRoots` comes from [ArchitectureAllowList]. An unregistered module receives an
 * empty list, which the processor treats as "nothing is allowed" and reports ARCH-PACKAGE for every
 * production file, so governance fails closed instead of silently validating nothing.
 *
 * Source roots are provided lazily so directories added during `afterEvaluate` are still observed.
 * The option carries absolute paths because the processor matches them against KSP's absolute file
 * paths, which keeps diagnostics exact at the cost of build-cache relocatability.
 *
 * The dependency is added through the target's `ksp<Target>` configuration with
 * [org.gradle.api.artifacts.ConfigurationContainer.named]: KSP creates that configuration when the
 * KSP plugin is applied, and a missing one must fail configuration loudly instead of silently
 * leaving the target uninstrumented.
 */
internal fun Project.configureArchitectureProcessor() {
    if (rootProject.findProject(ARCHITECTURE_PROCESSOR_PATH) == null) return
    pluginManager.apply("com.google.devtools.ksp")

    val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
    val sourceRoots = providers.provider {
        kotlin.targets.asSequence()
            .filterNot { it.platformType == KotlinPlatformType.common }
            .mapNotNull { it.compilations.findByName(KotlinCompilation.MAIN_COMPILATION_NAME) }
            .flatMap { it.allKotlinSourceSets.asSequence() }
            .distinct()
            .flatMap { it.kotlin.srcDirs.asSequence() }
            .map(File::getAbsolutePath)
            .distinct()
            .sorted()
            .joinToString(File.pathSeparator)
    }
    val ksp = extensions.getByType<KspExtension>()
    ksp.arg("architecture.module", path)
    ksp.arg("architecture.packageRoots", ArchitectureAllowList.packageRoots(path).sorted().joinToString(","))
    ksp.arg("architecture.sourceRoots", sourceRoots)

    val registry = ArchitectureModelRegistry.forRoot(this)
    kotlin.targets.configureEach {
        if (platformType != KotlinPlatformType.common) {
            val configurationName = "ksp${name.replaceFirstChar(Char::uppercaseChar)}"
            compilations.configureEach {
                if (name == KotlinCompilation.MAIN_COMPILATION_NAME) {
                    configurations.named(configurationName) {
                        dependencies.add(project.dependencies.project(mapOf("path" to ARCHITECTURE_PROCESSOR_PATH)))
                    }
                    registry.publishKspRegistration(
                        ArchitectureModelRegistry.KspRegistration(path, configurationName, ARCHITECTURE_PROCESSOR_PATH),
                    )
                }
            }
        }
    }
}
