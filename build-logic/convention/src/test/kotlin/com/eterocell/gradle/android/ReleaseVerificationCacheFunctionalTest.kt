package com.eterocell.gradle.android

import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertTrue
import org.gradle.testkit.runner.GradleRunner

class ReleaseVerificationCacheFunctionalTest {
    @Test
    fun aabVerificationRechecksChangedAnalyzerImplementation() {
        verifyChangedAnalyzer(
            "VerifyReleaseAabTask",
            """
            aabFile.set(layout.projectDirectory.file('release.aab'))
            aapt2Executable.set(layout.projectDirectory.file('aapt2'))
            """.trimIndent(),
        ) { project ->
            writeArchive(
                project.resolve("release.aab"),
                "base/manifest/AndroidManifest.xml", "base/resources.pb",
            )
            project.resolve("aapt2").apply {
                writeText("#!/bin/sh\nexit 0\n")
                setExecutable(true)
            }
        }
    }

    @Test
    fun apkVerificationRechecksChangedAnalyzerImplementation() {
        verifyChangedAnalyzer(
            "VerifyReleaseApksTask",
            """
            apkDirectory.set(layout.projectDirectory.dir('apks'))
            builtArtifactsLoader.set(new com.android.build.api.variant.impl.BuiltArtifactsLoaderImpl())
            supportedAbis.set(['arm64-v8a'])
            splitApkEnabled.set(false)
            releaseSigningConfigured.set(false)
            """.trimIndent(),
        ) { project ->
            val apks = project.resolve("apks").apply { mkdir() }
            writeArchive(apks.resolve("release.apk"), "lib/arm64-v8a/librhythhaus_taglib.so")
            apks.resolve("output-metadata.json").writeText(
                """
                {
                  "version": 3,
                  "artifactType": {"type": "APK", "kind": "Directory"},
                  "applicationId": "com.example.app",
                  "variantName": "release",
                  "elements": [{
                    "type": "SINGLE", "filters": [], "attributes": [],
                    "versionCode": 1, "versionName": "1.0", "outputFile": "release.apk"
                  }],
                  "elementType": "File"
                }
                """.trimIndent(),
            )
        }
    }

    private fun verifyChangedAnalyzer(
        taskType: String,
        inputs: String,
        prepareArtifact: (File) -> Unit,
    ) {
        val project = Files.createTempDirectory("release-verification-cache").toFile()
        try {
            project.resolve("settings.gradle").writeText("rootProject.name = 'verification-fixture'\n")
            project.resolve("build.gradle").writeText(
                """
                import com.eterocell.gradle.android.$taskType
                plugins { id 'build-logic.architecture-check' }
                tasks.register('verifyRelease', $taskType) {
                    $inputs
                    expectedApplicationId.set('com.example.app')
                    expectedVersionName.set('1.0')
                    expectedVersionCode.set(1)
                    apkAnalyzerExecutable.set(layout.projectDirectory.file('apkanalyzer'))
                    reportFile.set(layout.buildDirectory.file('verification.txt'))
                }
                """.trimIndent(),
            )
            prepareArtifact(project)
            project.resolve("apkanalyzer").apply {
                writeText("#!/bin/sh\nexec \"\$(dirname \"\$0\")/analyzer-impl\" \"\$@\"\n")
                setExecutable(true)
            }
            val implementation = project.resolve("analyzer-impl")
            fun analyzer(applicationId: String) {
                implementation.writeText(
                    "#!/bin/sh\ncase \"\$2\" in\napplication-id) echo $applicationId;;\n" +
                        "version-name) echo 1.0;;\nversion-code) echo 1;;\nesac\n",
                )
                implementation.setExecutable(true)
            }
            val runner = GradleRunner.create().withProjectDir(project).withPluginClasspath()
                .withArguments("verifyRelease", "--build-cache", "--stacktrace")
            analyzer("com.example.app")
            runner.build()
            analyzer("com.example.changed")

            val result = runner.buildAndFail()
            assertTrue(result.output.contains("com.example.changed"), result.output)
        } finally {
            project.deleteRecursively()
        }
    }

    private fun writeArchive(file: File, vararg entries: String) {
        ZipOutputStream(file.outputStream()).use { zip ->
            entries.forEach { entry ->
                zip.putNextEntry(ZipEntry(entry))
                zip.write(1)
                zip.closeEntry()
            }
        }
    }
}
