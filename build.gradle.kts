import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.build.logic.root.project)

    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.multiplatform.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.aboutlibraries) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false

    alias(libs.plugins.gradle.versions)
    alias(libs.plugins.version.catalog.update)
}

val rhythHausVersionName =
    findProperty("rhythhaus.versionName")?.toString()
        ?: throw GradleException(
            "Missing required Gradle property 'rhythhaus.versionName'")
val rhythHausVersionCode =
    findProperty("rhythhaus.versionCode")?.toString()
        ?: throw GradleException(
            "Missing required Gradle property 'rhythhaus.versionCode'")

@CacheableTask
abstract class SyncIosVersionXcconfigTask : DefaultTask() {
    @get:Input abstract val versionName: Property<String>

    @get:Input abstract val versionCode: Property<String>

    @get:OutputFile abstract val outputFile: RegularFileProperty

    @TaskAction
    fun writeXcconfig() {
        val code = versionCode.get()
        code.toIntOrNull()
            ?: throw GradleException(
                "Gradle property 'rhythhaus.versionCode' must be an integer, was '$code'")
        outputFile
            .get()
            .asFile
            .apply { parentFile?.mkdirs() }
            .writeText(
                """
            // Generated from root gradle.properties by ./gradlew syncIosVersionXcconfig.
            // Edit rhythhaus.versionName and rhythhaus.versionCode in ../../gradle.properties.
            RHYTHHAUS_VERSION_NAME = ${validatedVersionName(versionName.get())}
            RHYTHHAUS_VERSION_CODE = $code
            """
                    .trimIndent() + "\n",
            )
    }

    /** xcconfig treats `//` as a comment start and newlines split the value. */
    private fun validatedVersionName(raw: String): String {
        require(
            raw.isNotBlank() &&
                raw.none { it.isWhitespace() } &&
                "//" !in raw &&
                "/" != raw.first().toString()) {
                "Gradle property 'rhythhaus.versionName' is not safe for an xcconfig value: '$raw'"
            }
        return raw
    }
}

tasks.register<SyncIosVersionXcconfigTask>("syncIosVersionXcconfig") {
    versionName.set(rhythHausVersionName)
    versionCode.set(rhythHausVersionCode)
    outputFile.set(
        layout.projectDirectory.file("iosApp/Configuration/Version.xcconfig"))
}

private val STABLE_KEYWORDS = listOf("RELEASE", "FINAL", "GA")
private val STABLE_VERSION_PATTERN = "^[0-9,.v-]+(-r)?$".toRegex()

fun isNonStable(version: String): Boolean {
    val upperCased = version.uppercase()
    val stableKeyword = STABLE_KEYWORDS.any(upperCased::contains)
    val isStable = stableKeyword || STABLE_VERSION_PATTERN.matches(version)
    return isStable.not()
}

tasks.withType<DependencyUpdatesTask> {
    // Full group:name coordinates: the candidate module alone never matches a
    // coordinate.
    val nonStableModuleAllowList = listOf("androidx.security:security-state")
    val nonStableGroupAllowList =
        listOf(
            "com.squareup.okhttp3",
            "androidx.biometric",
            "androidx.camera",
            "androidx.metrics",
        )

    rejectVersionIf {
        val identifier = candidate.moduleIdentifier
        if (identifier.toString() == "com.google.guava:guava") {
            return@rejectVersionIf "-jre" in candidate.version
        }
        !nonStableGroupAllowList.contains(identifier.group) &&
            !nonStableModuleAllowList.contains(identifier.toString()) &&
            isNonStable(candidate.version)
    }
}

versionCatalogUpdate {
    sortByKey = true
    keep {
        keepUnusedVersions = true
    }
}
