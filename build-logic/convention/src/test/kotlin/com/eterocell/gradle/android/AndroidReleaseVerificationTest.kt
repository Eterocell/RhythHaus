package com.eterocell.gradle.android

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.outputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AndroidReleaseVerificationTest {
    private val supportedAbis = listOf("arm64-v8a", "armeabi-v7a", "x86_64")

    @Test
    fun splitModeAcceptsExactlyThreeAbiOutputsAndOneUnfilteredOutput() {
        validateReleaseApkSet(
            descriptors = splitDescriptors(),
            supportedAbis = supportedAbis,
            splitApkEnabled = true,
        )
    }

    @Test
    fun ordinaryModeAcceptsExactlyOneUnfilteredOutput() {
        validateReleaseApkSet(
            descriptors = listOf(descriptor(null)),
            supportedAbis = supportedAbis,
            splitApkEnabled = false,
        )
    }

    @Test
    fun outputMatrixRejectsMissingDuplicateUnsupportedAndUnexpectedFilters() {
        val invalidSets = listOf(
            splitDescriptors().dropLast(1),
            splitDescriptors() + descriptor("arm64-v8a"),
            splitDescriptors().drop(1) + descriptor("x86"),
            listOf(descriptor("arm64-v8a")),
        )

        invalidSets.forEach { descriptors ->
            val error = assertFailsWith<IllegalArgumentException> {
                validateReleaseApkSet(descriptors, supportedAbis, descriptors.size != 1)
            }
            assertTrue(error.message.orEmpty().contains("expected filters"))
            assertTrue(error.message.orEmpty().contains("actual filters"))
        }
    }

    @Test
    fun metadataFilterConversionRejectsDensityUnknownAndMultipleFilters() {
        assertFailsWith<IllegalArgumentException> {
            releaseApkAbiFilter(listOf(ReleaseApkFilter("DENSITY", "xxhdpi")), supportedAbis)
        }
        assertFailsWith<IllegalArgumentException> {
            releaseApkAbiFilter(listOf(ReleaseApkFilter("ABI", "x86")), supportedAbis)
        }
        assertFailsWith<IllegalArgumentException> {
            releaseApkAbiFilter(
                listOf(
                    ReleaseApkFilter("ABI", "arm64-v8a"),
                    ReleaseApkFilter("ABI", "x86_64"),
                ),
                supportedAbis,
            )
        }
        assertEquals(null, releaseApkAbiFilter(emptyList(), supportedAbis))
    }

    @Test
    fun expectedTagLibEntriesAreExactForAbiAndUniversalOutputs() {
        assertEquals(
            setOf("lib/arm64-v8a/librhythhaus_taglib.so"),
            expectedTagLibEntries("arm64-v8a", supportedAbis),
        )
        assertEquals(
            supportedAbis.mapTo(linkedSetOf()) { "lib/$it/librhythhaus_taglib.so" },
            expectedTagLibEntries(null, supportedAbis),
        )
    }

    @Test
    fun zipInspectionReadsOnlyExactTagLibEntriesAndIgnoresOtherNativeLibraries() {
        val apk = zip(
            "lib/arm64-v8a/librhythhaus_taglib.so",
            "lib/arm64-v8a/libunrelated.so",
            "lib/x86_64/not-librhythhaus_taglib.so",
            "assets/librhythhaus_taglib.so",
        )

        assertEquals(
            setOf("lib/arm64-v8a/librhythhaus_taglib.so"),
            readTagLibEntries(apk),
        )
    }

    @Test
    fun nativeSliceValidationRejectsMissingAndExtraTagLibSlices() {
        val missing = zip("lib/arm64-v8a/libunrelated.so")
        val extra = zip(
            "lib/arm64-v8a/librhythhaus_taglib.so",
            "lib/x86_64/librhythhaus_taglib.so",
        )

        assertFailsWith<IllegalArgumentException> {
            validateApkTagLibEntries(descriptor("arm64-v8a", missing), supportedAbis)
        }
        assertFailsWith<IllegalArgumentException> {
            validateApkTagLibEntries(descriptor("arm64-v8a", extra), supportedAbis)
        }
    }

    @Test
    fun zipInspectionRejectsDuplicateExactTagLibEntries() {
        val apk = zip(
            "lib/arm64-v8a/librhythhaus_taglib.so",
            "lib/arm64-v8b/librhythhaus_taglib.so",
        )
        val bytes = Files.readAllBytes(apk)
        val placeholder = "lib/arm64-v8b/librhythhaus_taglib.so".encodeToByteArray()
        val duplicate = "lib/arm64-v8a/librhythhaus_taglib.so".encodeToByteArray()
        replaceAll(bytes, placeholder, duplicate)
        Files.write(apk, bytes)

        assertFailsWith<IllegalArgumentException> {
            readTagLibEntries(apk)
        }
    }

    @Test
    fun analyzerIdentityIsTrimmedAndCanonicalNumericVersionCodeIsCompared() {
        val identity = parseApkAnalyzerIdentity(
            applicationIdOutput = "  com.eterocell.rhythhaus\n",
            versionNameOutput = " 0.1.0 \n",
            versionCodeOutput = " 000100 \n",
        )

        assertEquals(
            ReleaseArtifactIdentity("com.eterocell.rhythhaus", "0.1.0", 100),
            identity,
        )
        validateReleaseArtifactIdentity(
            actual = identity,
            expected = ReleaseArtifactIdentity("com.eterocell.rhythhaus", "0.1.0", 100),
        )
    }

    @Test
    fun analyzerIdentityRejectsNonintegerVersionCodeAndMetadataMismatches() {
        assertFailsWith<IllegalArgumentException> {
            parseApkAnalyzerIdentity("com.eterocell.rhythhaus", "0.1.0", "one hundred")
        }

        val expected = ReleaseArtifactIdentity("com.eterocell.rhythhaus", "0.1.0", 100)
        listOf(
            expected.copy(applicationId = "example.invalid"),
            expected.copy(versionName = "9.9.9"),
            expected.copy(versionCode = 101),
        ).forEach { actual ->
            assertFailsWith<IllegalArgumentException> {
                validateReleaseArtifactIdentity(actual, expected)
            }
        }
    }

    @Test
    fun agpMetadataMapsToReleaseArtifactIdentity() {
        assertEquals(
            ReleaseArtifactIdentity("com.eterocell.rhythhaus", "0.1.0", 100),
            releaseArtifactIdentityFromAgpMetadata(
                applicationId = "com.eterocell.rhythhaus",
                versionName = "0.1.0",
                versionCode = 100,
            ),
        )
    }

    @Test
    fun agpMetadataApplicationIdMismatchIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            validateReleaseArtifactIdentity(
                source = "APK metadata",
                actual = releaseArtifactIdentityFromAgpMetadata("example.invalid", "0.1.0", 100),
                expected = ReleaseArtifactIdentity("com.eterocell.rhythhaus", "0.1.0", 100),
            )
        }
    }

    @Test
    fun agpMetadataVersionNameMismatchIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            validateReleaseArtifactIdentity(
                source = "APK metadata",
                actual = releaseArtifactIdentityFromAgpMetadata("com.eterocell.rhythhaus", "9.9.9", 100),
                expected = ReleaseArtifactIdentity("com.eterocell.rhythhaus", "0.1.0", 100),
            )
        }
    }

    @Test
    fun agpMetadataVersionCodeMismatchIsRejected() {
        assertFailsWith<IllegalArgumentException> {
            validateReleaseArtifactIdentity(
                source = "APK metadata",
                actual = releaseArtifactIdentityFromAgpMetadata("com.eterocell.rhythhaus", "0.1.0", 101),
                expected = ReleaseArtifactIdentity("com.eterocell.rhythhaus", "0.1.0", 100),
            )
        }
    }

    @Test
    fun signingMatrixRequiresSuccessfulApksignerOnlyWhenSigningIsConfigured() {
        assertEquals("verified", releaseSigningStatus(true, toolAvailable = true, verificationSucceeded = true))
        assertEquals("verified", releaseSigningStatus(false, toolAvailable = true, verificationSucceeded = true))
        assertFailsWith<IllegalArgumentException> {
            releaseSigningStatus(true, toolAvailable = true, verificationSucceeded = false)
        }
        assertFailsWith<IllegalArgumentException> {
            releaseSigningStatus(true, toolAvailable = false, verificationSucceeded = false)
        }
        assertEquals(
            "unsigned local release",
            releaseSigningStatus(false, toolAvailable = true, verificationSucceeded = false),
        )
        assertEquals(
            "unsigned local release",
            releaseSigningStatus(false, toolAvailable = false, verificationSucceeded = false),
        )
    }

    @Test
    fun validatorFailuresDoNotContainEnvironmentCredentialsOrCertificateOutput() {
        val marker = "DO_NOT_LEAK_SECRET_MARKER"
        val error = assertFailsWith<IllegalArgumentException> {
            sanitizedToolFailure("apkanalyzer", marker)
        }

        assertFalse(error.message.orEmpty().contains(marker))
        assertFalse(error.message.orEmpty().contains("environment", ignoreCase = true))
        assertFalse(error.message.orEmpty().contains("certificate", ignoreCase = true))
        assertTrue(error.message.orEmpty().contains("apkanalyzer"))
    }

    private fun splitDescriptors(): List<ReleaseApkDescriptor> =
        supportedAbis.map(::descriptor) + descriptor(null)

    private fun descriptor(abi: String?, path: Path = Path.of("release.apk")) =
        ReleaseApkDescriptor(path = path, abi = abi)

    private fun zip(vararg entries: String): Path {
        val path = Files.createTempFile("release-verification", ".apk")
        ZipOutputStream(path.outputStream()).use { output ->
            entries.forEach { name ->
                output.putNextEntry(ZipEntry(name))
                output.write(byteArrayOf(1))
                output.closeEntry()
            }
        }
        return path
    }

    private fun replaceAll(bytes: ByteArray, old: ByteArray, new: ByteArray) {
        require(old.size == new.size)
        for (index in 0..bytes.size - old.size) {
            if (old.indices.all { offset -> bytes[index + offset] == old[offset] }) {
                new.copyInto(bytes, destinationOffset = index)
            }
        }
    }

    @Test
    fun releaseSignerDigestMatchesKeytoolFingerprintForTheConfiguredAlias() {
        val keystore = newSigningKeystore("release")
        assertEquals(
            keytoolSha256Fingerprint(keystore, "release"),
            releaseSignerCertificateSha256(keystore, "release", KEYSTORE_PASSWORD),
        )
    }

    @Test
    fun apkSignerPinningRejectsForeignCertificateAndAcceptsExpectedOne() {
        val expected = "0f".repeat(32)
        val foreign = "a1".repeat(32)

        verifyApkSignerCertificate(expected, listOf(expected))
        val error = assertFailsWith<IllegalArgumentException> {
            verifyApkSignerCertificate(expected, listOf(foreign))
        }
        assertTrue(error.message.orEmpty().contains("signer certificate mismatch"), error.message)
        assertFalse(error.message.orEmpty().contains(KEYSTORE_PASSWORD), error.message)
    }

    @Test
    fun apkSignerPrintCertsOutputIsParsedAndMissingSignersFailClosed() {
        val digest =
            "05:d9:ec:a2:57:a1:26:d1:ab:2f:78:fc:41:f4:0d:6b:89:" +
                "e1:49:75:95:10:3b:97:8f:0a:fb:71:71:fb:4c:d3"
        val output =
            """
            Verified using v1 scheme (JAR signing): false
            Signer #1 certificate DN: CN=RhythHaus
            Signer #1 certificate SHA-256 digest: $digest
            """.trimIndent()

        assertEquals(listOf(digest.replace(":", "")), parseApkSignerCertificateSha256(output))
        assertTrue(parseApkSignerCertificateSha256("Verified using v1 scheme: false").isEmpty())
        assertFailsWith<IllegalArgumentException> {
            verifyApkSignerCertificate("0f".repeat(32), parseApkSignerCertificateSha256(""))
        }
    }

    @Test
    fun missingKeystoreAliasFailsClosed() {
        val keystore = newSigningKeystore("release")
        assertFailsWith<org.gradle.api.GradleException> {
            releaseSignerCertificateSha256(keystore, "missing-alias", KEYSTORE_PASSWORD)
        }
    }

    private fun newSigningKeystore(alias: String): File {
        val directory = Files.createTempDirectory("rhythhaus-signer").toFile()
        val keystore = directory.resolve("release.p12")
        runKeytool(
            "-genkeypair",
            "-alias", alias,
            "-keyalg", "RSA",
            "-keysize", "2048",
            "-validity", "36500",
            "-dname", "CN=RhythHaus Test Signer, O=RhythHaus, C=US",
            "-storetype", "PKCS12",
            "-keystore", keystore.absolutePath,
            "-storepass", KEYSTORE_PASSWORD,
            "-keypass", KEYSTORE_PASSWORD,
        )
        return keystore
    }

    private fun keytoolSha256Fingerprint(keystore: File, alias: String): String =
        runKeytool(
            "-list",
            "-v",
            "-alias", alias,
            "-keystore", keystore.absolutePath,
            "-storepass", KEYSTORE_PASSWORD,
        ).lineSequence()
            .first { it.contains("SHA256:") }
            .substringAfter("SHA256:")
            .trim()
            .replace(":", "")
            .lowercase()

    private fun runKeytool(vararg arguments: String): String {
        val keytool = File(System.getProperty("java.home"), "bin/keytool")
        val process = ProcessBuilder(listOf(keytool.absolutePath) + arguments)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        check(process.waitFor() == 0) { "keytool failed: $output" }
        return output
    }

    private companion object {
        const val KEYSTORE_PASSWORD = "fixture" + "Pass-" + "2026"
    }

}
