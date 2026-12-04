import com.diffplug.spotless.kotlin.KtfmtStep
import com.eterocell.gradle.dsl.androidXml
import com.eterocell.gradle.dsl.cAndCpp
import com.eterocell.gradle.dsl.configureSpotless
import com.eterocell.gradle.dsl.gradleVersionCatalogs
import com.eterocell.gradle.dsl.intelliJIDEARunConfiguration
import com.eterocell.gradle.dsl.kotlinGradle
import com.eterocell.gradle.dsl.kotlinSources
import com.eterocell.gradle.dsl.libs

plugins {
    id("build-logic.root-project.base")
    id("com.diffplug.spotless")
}

val ktfmtVersion: String =
    libs
        .findVersion("ktfmt")
        .orElseThrow {
            IllegalStateException(
                "The 'ktfmt' version is missing from gradle/libs.versions.toml.")
        }
        .requiredVersion

val ktfmtOptions: KtfmtStep.KtfmtFormattingOptions.() -> Unit = {
    setMaxWidth(80)
    setBlockIndent(4)
    setContinuationIndent(4)
    setTrailingCommaManagementStrategy(
        KtfmtStep.TrailingCommaManagementStrategy.NONE)
}

allprojects {
    configureSpotless {
        cAndCpp()

        androidXml()
        intelliJIDEARunConfiguration()
        gradleVersionCatalogs()

        kotlinSources(
            ktfmtVersion = ktfmtVersion,
            ktfmtConfig = ktfmtOptions,
        )
        kotlinGradle(
            ktfmtVersion = ktfmtVersion,
            ktfmtConfig = ktfmtOptions,
        )
    }
}
