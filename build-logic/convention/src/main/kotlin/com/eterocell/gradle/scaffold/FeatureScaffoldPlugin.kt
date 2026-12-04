package com.eterocell.gradle.scaffold

import java.io.File
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.kotlin.dsl.register

private val PACKAGE_PATTERN = Regex("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)*")
private val CONTRACT_PATTERN = Regex("[A-Z][A-Za-z0-9_]*")
private val MODULE_NAME_PATTERN = Regex("[a-z][a-z0-9]*")

/**
 * Generates a real requested feature-module structure and nothing else. The task creates the
 * module build file, the Kotlin source skeleton, and a README, and — only when an API contract
 * name is supplied — a minimal API module. It never generates speculative empty
 * `UiState`/`UiEvent`/`UiEffect`/Presenter/ViewModel scaffolding.
 */
public abstract class GenerateFeatureModuleTask : DefaultTask() {
    @get:Input
    @get:Option(option = "module-name", description = "Feature module name (e.g. player).")
    public abstract val moduleName: Property<String>

    @get:Input
    @get:Option(option = "package-name", description = "Kotlin package (e.g. com.eterocell.rhythhaus.player).")
    public abstract val packageName: Property<String>

    @get:Input
    @get:Optional
    @get:Option(option = "api-contract", description = "Optional API contract name; generates an API module when present.")
    public abstract val apiContract: Property<String>

    /** Captured at configuration time: `project` may not be touched from a task action. */
    @get:Internal public abstract val rootDirectory: DirectoryProperty

    @TaskAction
    public fun generate() {
        val name = moduleName.orNull?.trim()
            ?: throw GradleException("--module-name is required.")
        val pkg = packageName.orNull?.trim()
            ?: throw GradleException("--package-name is required.")
        require(name.isNotEmpty()) { "module name is required" }
        require(pkg.isNotEmpty()) { "package name is required" }
        require(MODULE_NAME_PATTERN.matches(name)) {
            "moduleName must be lowercase alphanumeric, got: $name"
        }
        require(PACKAGE_PATTERN.matches(pkg)) {
            "packageName must be a lowercase Kotlin package, got: $pkg"
        }

        val rootDir = rootDirectory.get().asFile
        val moduleDir = rootDir.resolve("feature/$name")
        val pkgPath = pkg.replace('.', '/')

        moduleDir.writeFile(
            "build.gradle.kts",
            """
            plugins {
                id("build-logic.kmp.feature.impl")
                id("build-logic.android.kmp.library")
            }

            kotlin {
                android {
                    namespace = "$pkg"
                    compileSdk = libs.versions.android.compileSdk.get().toInt()
                    minSdk = libs.versions.android.minSdk.get().toInt()
                    withHostTest {}
                    androidResources { enable = true }
                }
                jvm()
                iosArm64()
                iosSimulatorArm64()
            }
            """,
        )
        moduleDir.writeFile(
            "src/commonMain/kotlin/$pkgPath/Feature.kt",
            """
            package $pkg

            /** Public surface placeholder for the `$name` feature. */
            public object Feature
            """,
        )
        moduleDir.writeFile("README.md", "# $name\n\nReal requested `$name` feature module.\n")

        val contract = apiContract.orNull?.trim()
        if (contract != null) {
            require(contract.isNotEmpty()) { "api-contract must be a non-blank name when supplied" }
            require(CONTRACT_PATTERN.matches(contract)) {
                "api-contract must be a Kotlin type name, got: $contract"
            }
            val apiDir = rootDir.resolve("feature/$name-api")
            val apiPackage = "$pkg.api"
            apiDir.writeFile(
                "build.gradle.kts",
                """
                plugins {
                    id("build-logic.kmp.feature.api")
                    id("build-logic.android.kmp.library")
                }

                kotlin {
                    android {
                        namespace = "$apiPackage"
                        compileSdk = libs.versions.android.compileSdk.get().toInt()
                        minSdk = libs.versions.android.minSdk.get().toInt()
                        withHostTest {}
                    }
                    jvm()
                    iosArm64()
                    iosSimulatorArm64()
                }
                """,
            )
            apiDir.writeFile(
                "src/commonMain/kotlin/$pkgPath/$contract.kt",
                """
                package $pkg

                /** Requested API contract. */
                public interface $contract
                """,
            )
        }

        val settings = rootDir.resolve("settings.gradle.kts")
        val includes = buildList {
            add(":feature:$name")
            if (contract != null) add(":feature:$name-api")
        }
        val missing = includes.filterNot { include -> "include(\"$include\")" in settings.readText() }
        if (missing.isNotEmpty()) {
            // Registration stays a human decision, but the omission must not be silent.
            logger.warn(
                "Generated $moduleDir but settings.gradle.kts does not include it yet. " +
                    "Add: " + missing.joinToString { "include(\"$it\")" },
            )
        }
    }

    private fun File.writeFile(relativePath: String, content: String) {
        val target = resolve(relativePath)
        if (target.exists()) {
            throw GradleException(
                "Refusing to overwrite $target; remove it first to regenerate the module.",
            )
        }
        target.parentFile?.mkdirs()
        target.writeText(content.trimIndent() + "\n")
    }
}

/** Generates only real requested feature-module structure; no speculative empty scaffolding. */
public class FeatureScaffoldPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        require(project == project.rootProject) { "build-logic.feature-scaffold must be applied to the root project" }
        project.tasks.register<GenerateFeatureModuleTask>("generateFeatureModule") {
            group = "scaffold"
            description = "Generates a real requested feature-module structure."
            rootDirectory.set(project.layout.projectDirectory)
        }
    }
}
