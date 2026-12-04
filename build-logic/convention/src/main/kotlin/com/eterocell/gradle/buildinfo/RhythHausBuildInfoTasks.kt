package com.eterocell.gradle.buildinfo

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Identity of the generated build-info source; shared by generator, verifier and the script. */
public object RhythHausBuildInfo {
    public const val PACKAGE: String = "com.eterocell.rhythhaus.settings"
    public const val OBJECT_NAME: String = "RhythHausBuildInfo"
    public const val FILE_NAME: String = "$OBJECT_NAME.kt"
    public val PACKAGE_PATH: String = PACKAGE.replace('.', '/')

    /** One escaping implementation so the generator and the verifier cannot drift apart. */
    public fun asKotlinStringLiteral(value: String): String =
        "\"" +
            value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("$", "\\$")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t") +
            "\""

    public fun requireVersionName(value: String): String {
        if (value.any(Char::isISOControl)) {
            throw GradleException(
                "Gradle property 'rhythhaus.versionName' must not contain control characters, " +
                    "was ${asKotlinStringLiteral(value)}",
            )
        }
        return value
    }
}

/**
 * Top-level (not script-owned) task types: a class declared inside a precompiled Kotlin DSL script
 * becomes a non-static inner class of the script, which Gradle refuses to instantiate.
 */
@CacheableTask
public abstract class GenerateRhythHausBuildInfoTask : DefaultTask() {
    @get:Input public abstract val versionName: Property<String>

    @get:OutputFile public abstract val outputFile: RegularFileProperty

    @TaskAction
    public fun generate() {
        val literal =
            RhythHausBuildInfo.asKotlinStringLiteral(
                RhythHausBuildInfo.requireVersionName(versionName.get()),
            )
        val generatedFile = outputFile.get().asFile
        generatedFile.parentFile.mkdirs()
        generatedFile.writeText(
            """
            package ${RhythHausBuildInfo.PACKAGE}

            internal object ${RhythHausBuildInfo.OBJECT_NAME} {
                const val versionName: String = $literal
            }
            """
                .trimIndent() + "\n",
        )
    }
}

public abstract class VerifyRhythHausVersionOverrideTask : DefaultTask() {
    @get:Input public abstract val expectedVersionName: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val generatedFile: RegularFileProperty

    @TaskAction
    public fun verify() {
        val literal =
            RhythHausBuildInfo.asKotlinStringLiteral(
                RhythHausBuildInfo.requireVersionName(expectedVersionName.get()),
            )
        val expectedDeclaration = "const val versionName: String = $literal"
        val generated = generatedFile.get().asFile.readText()
        if (expectedDeclaration !in generated) {
            throw GradleException(
                "Generated ${RhythHausBuildInfo.OBJECT_NAME} does not contain the expected " +
                    "version declaration: $expectedDeclaration",
            )
        }
    }
}
