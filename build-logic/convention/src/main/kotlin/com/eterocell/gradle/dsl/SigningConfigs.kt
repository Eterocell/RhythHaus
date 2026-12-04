package com.eterocell.gradle.dsl

import com.android.build.api.dsl.ApplicationExtension
import com.eterocell.gradle.android.VerifyReleaseApksTask
import com.eterocell.gradle.android.releaseSignerCertificateSha256
import java.util.Properties
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

private val SIGNING_PROPERTIES =
    listOf("store.file", "store.password", "key.alias", "key.password")

fun Project.configureAppSigningConfigsForRelease(
    properties: Properties = localProperties,
) {
    val missing = SIGNING_PROPERTIES.filter { properties.getProperty(it).isNullOrBlank() }
    if (missing.isNotEmpty()) {
        logger.warn(
            "========================== Notice ==========================\n" +
                "You should set $missing in your properties file. \n" +
                "Otherwise this signingConfig will not be applied.\n" +
                "The default properties file is ${rootProject.file("local.properties")}.\n" +
                "============================================================",
        )
        return
    }
    val storeFileValue = properties.getProperty("store.file")
    val storeFile = rootProject.file(storeFileValue)
    if (!storeFile.isFile) {
        throw GradleException(
            "Release keystore '$storeFileValue' resolved to $storeFile, which does not exist.",
        )
    }
    // Fail closed: a configured release signing config must identify a usable certificate.
    // Only the digest leaves this scope; the password never becomes a task input.
    val expectedSignerSha256 =
        releaseSignerCertificateSha256(
            keystore = storeFile,
            alias = properties.getProperty("key.alias"),
            storePassword = properties.getProperty("store.password"),
        )
    withAndroidApplication {
        configure<ApplicationExtension> {
            signingConfigs {
                // Registered once per build: applying the convention twice must not fail.
                maybeCreate("release").apply {
                    this.storeFile = storeFile
                    storePassword = properties.getProperty("store.password")
                    keyAlias = properties.getProperty("key.alias")
                    keyPassword = properties.getProperty("key.password")

                    enableV1Signing = true
                    enableV2Signing = true
                    enableV3Signing = true
                    enableV4Signing = true
                }
            }
            buildTypes {
                // Only the release build type is signed with the release key; debug keeps
                // the standard debug key so profiling builds stay installable side by side.
                release { signingConfig = signingConfigs.findByName("release") }
            }
        }
    }
    tasks.withType(VerifyReleaseApksTask::class.java).configureEach {
        this.expectedSignerSha256.set(expectedSignerSha256)
    }
}
