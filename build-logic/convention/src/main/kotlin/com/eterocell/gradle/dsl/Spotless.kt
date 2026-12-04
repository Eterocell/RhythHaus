package com.eterocell.gradle.dsl

import com.diffplug.gradle.spotless.FormatExtension
import com.diffplug.gradle.spotless.SpotlessExtension
import com.diffplug.gradle.spotless.SpotlessPlugin
import com.diffplug.spotless.kotlin.KtfmtStep
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

/** Generated outputs and IDE caches are formatted by Gradle tasks; never rewrite them here. */
private val GENERATED_EXCLUDES =
    setOf(
        "**/build/**",
        "**/.gradle/**",
        "**/.kotlin/**",
    )

fun Project.configureSpotless(block: SpotlessExtension.() -> Unit) {
    apply<SpotlessPlugin>()
    plugins.withId("com.diffplug.spotless") { configure(block) }
}

private fun FormatExtension.excludeGenerated() = targetExclude(GENERATED_EXCLUDES)

fun SpotlessExtension.androidXml(
    block: FormatExtension.() -> Unit = {
        target(
            "**/AndroidManifest.xml",
            "src/**/*.xml",
        )
        excludeGenerated()
        leadingTabsToSpaces()
        trimTrailingWhitespace()
        endWithNewline()
    },
) = format("androidXml", block)

fun SpotlessExtension.gradleVersionCatalogs(
    block: FormatExtension.() -> Unit = {
        target(
            "**/*.versions.toml",
        )
        excludeGenerated()
        leadingTabsToSpaces()
        trimTrailingWhitespace()
        endWithNewline()
    },
) = format("gradleVersionCatalogs", block)

fun SpotlessExtension.intelliJIDEARunConfiguration(
    block: FormatExtension.() -> Unit = {
        target(
            "**/.run/*.xml",
            "**/.idea/runConfigurations/*.xml",
        )
        leadingTabsToSpaces()
        trimTrailingWhitespace()
        endWithNewline()
    },
) = format("intelliJIDEARunConfiguration", block)

/** Kotlin sources. Named distinctly from Spotless' own `kotlin {}` step configuration. */
fun SpotlessExtension.kotlinSources(
    targets: List<String> = listOf("src/**/*.kt"),
    excludeTargets: List<String> = emptyList(),
    ktfmtVersion: String = KtfmtStep.defaultVersion(),
    ktfmtConfig: KtfmtStep.KtfmtFormattingOptions.() -> Unit = {},
) = kotlin {
    target(targets)
    targetExclude(excludeTargets + GENERATED_EXCLUDES)
    leadingTabsToSpaces()
    trimTrailingWhitespace()
    endWithNewline()
    ktfmt(ktfmtVersion).googleStyle().configure(ktfmtConfig)
}

fun SpotlessExtension.kotlinGradle(
    targets: List<String> = listOf("**/*.gradle.kts"),
    excludeTargets: List<String> = emptyList(),
    ktfmtVersion: String = KtfmtStep.defaultVersion(),
    ktfmtConfig: KtfmtStep.KtfmtFormattingOptions.() -> Unit = {},
) = kotlinGradle {
    target(targets)
    targetExclude(excludeTargets + GENERATED_EXCLUDES)
    leadingTabsToSpaces()
    trimTrailingWhitespace()
    endWithNewline()
    ktfmt(ktfmtVersion).googleStyle().configure(ktfmtConfig)
}

fun SpotlessExtension.cAndCpp(
    clangFormatVersion: String = "*",
    style: String = "Google",
    block: FormatExtension.() -> Unit = {
        target("src/**/*.c", "src/**/*.cpp", "src/**/*.cc", "src/**/*.h", "src/**/*.hpp")
        excludeGenerated()
        clangFormat(clangFormatVersion).style(style)
    },
) = format("c", block)

fun SpotlessExtension.protobuf(
    clangFormatVersion: String = "*",
    style: String = "Google",
    block: FormatExtension.() -> Unit = {
        target("src/**/*.proto")
        excludeGenerated()
        clangFormat(clangFormatVersion).style(style)
    },
) = format("protobuf", block)
