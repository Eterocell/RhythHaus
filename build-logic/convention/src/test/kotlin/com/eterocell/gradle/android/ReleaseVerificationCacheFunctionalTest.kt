package com.eterocell.gradle.android

import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertTrue
import org.gradle.testkit.runner.GradleRunner

class ReleaseVerificationCacheFunctionalTest {
    @Test
    fun aabVerificationRechecksChangedAnalyzerImplementation() {
        val project = Files.createTempDirectory("release-verification-cache").toFile()
        project.resolve("settings.gradle").writeText("rootProject.name = 'verification-fixture'\n")
        project.resolve("build.gradle").writeText(
            """
            import com.eterocell.gradle.android.VerifyReleaseAabTask
            plugins { id 'build-logic.architecture-check' }
            tasks.register('verifyRelease', VerifyReleaseAabTask) {
                aabFile.set(layout.projectDirectory.file('release.aab'))
                expectedApplicationId.set('com.example.app')
                expectedVersionName.set('1.0')
                expectedVersionCode.set(1)
                aapt2Executable.set(layout.projectDirectory.file('aapt2'))
                apkAnalyzerExecutable.set(layout.projectDirectory.file('apkanalyzer'))
                reportFile.set(layout.buildDirectory.file('verification.txt'))
            }
            """.trimIndent(),
        )
        ZipOutputStream(project.resolve("release.aab").outputStream()).use { zip ->
            listOf("base/manifest/AndroidManifest.xml", "base/resources.pb").forEach {
                zip.putNextEntry(ZipEntry(it))
                zip.write(1)
                zip.closeEntry()
            }
        }
        project.resolve("aapt2").apply {
            writeText("#!/bin/sh\nexit 0\n")
            setExecutable(true)
        }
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
    }
}
