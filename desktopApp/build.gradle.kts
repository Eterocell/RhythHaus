import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

dependencies {
    implementation(projects.shared)

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)

    testImplementation(libs.kotlin.testJunit)
}

val rhythHausVersionName =
    providers
        .gradleProperty("rhythhaus.versionName")
        .orElse(
            provider {
                throw GradleException(
                    "Missing required Gradle property 'rhythhaus.versionName'")
            })

// jpackage derives CFBundleShortVersionString from this value and rejects a
// non-numeric version only at packaging time, so validate it up front with a
// message that names the property.
val validatedPackageVersion =
    rhythHausVersionName.map { raw ->
        val normalized = raw.trim().removePrefix("v")
        val parts = normalized.split('.')
        require(
            parts.size in 2..3 &&
                parts.all { part -> part.isNotEmpty() && part.all(Char::isDigit) },
        ) {
            "Gradle property 'rhythhaus.versionName' must be numeric (x.y or x.y.z), was '$raw'"
        }
        normalized
    }

compose.desktop {
    application {
        mainClass = "com.eterocell.rhythhaus.MainKt"

        nativeDistributions {
            // Product scope for now: Android, iOS, and macOS. Keep
            // Windows/Linux packaging for later.
            targetFormats(TargetFormat.Dmg)
            packageName = "RhythHaus"
            packageVersion = validatedPackageVersion.get()
        }
    }
}
