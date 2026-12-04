package com.eterocell.gradle.android

import java.io.File
import java.nio.file.Path
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.Certificate
import java.util.Locale
import java.util.zip.ZipFile
import org.gradle.api.GradleException

data class ReleaseArtifactIdentity(
    val applicationId: String,
    val versionName: String,
    val versionCode: Int,
)

data class ReleaseApkDescriptor(
    val path: Path,
    val abi: String?,
)

data class ReleaseApkFilter(
    val type: String,
    val identifier: String,
)

fun releaseApkAbiFilter(
    filters: List<ReleaseApkFilter>,
    supportedAbis: List<String>,
): String? {
    if (filters.isEmpty()) return null
    require(filters.size == 1) { "Release APK metadata must contain at most one ABI filter." }
    val filter = filters.single()
    require(filter.type == "ABI") { "Unsupported release APK filter type '${filter.type}'." }
    require(filter.identifier in supportedAbis) {
        "Unsupported release APK ABI filter '${filter.identifier}'; expected one of $supportedAbis."
    }
    return filter.identifier
}

fun validateReleaseApkSet(
    descriptors: List<ReleaseApkDescriptor>,
    supportedAbis: List<String>,
    splitApkEnabled: Boolean,
) {
    val expectedFilters = if (splitApkEnabled) supportedAbis.map<String, String?> { it } + null else listOf(null)
    val actualFilters = descriptors.map(ReleaseApkDescriptor::abi)
    require(actualFilters.size == expectedFilters.size && actualFilters.toSet() == expectedFilters.toSet()) {
        "Release APK output mismatch: expected filters ${formatFilters(expectedFilters)}, " +
            "actual filters ${formatFilters(actualFilters)}."
    }
}

fun expectedTagLibEntries(abi: String?, supportedAbis: List<String>): Set<String> =
    (abi?.let(::listOf) ?: supportedAbis)
        .mapTo(linkedSetOf()) { "lib/$it/librhythhaus_taglib.so" }

fun readTagLibEntries(apk: Path): Set<String> = ZipFile(apk.toFile()).use { zip ->
    val entries = zip.entries().asSequence()
        .map { it.name }
        .filter { entry ->
            entry.startsWith("lib/") &&
                entry.count { it == '/' } == 2 &&
                entry.endsWith("/librhythhaus_taglib.so")
        }
        .toList()
    val duplicates = entries.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    require(duplicates.isEmpty()) { "Release APK contains duplicate TagLib entries: $duplicates." }
    entries.toCollection(linkedSetOf())
}

fun validateApkTagLibEntries(
    descriptor: ReleaseApkDescriptor,
    supportedAbis: List<String>,
): Set<String> {
    if (descriptor.abi != null) {
        require(descriptor.abi in supportedAbis) {
            "Release APK ABI filter '${descriptor.abi}' is not one of the supported ABIs $supportedAbis."
        }
    }
    val expected = expectedTagLibEntries(descriptor.abi, supportedAbis)
    val actual = readTagLibEntries(descriptor.path)
    require(actual == expected) {
        "Release APK TagLib entries mismatch for ${descriptor.abi ?: "unfiltered"}: " +
            "expected $expected, actual $actual."
    }
    return actual
}

fun parseApkAnalyzerIdentity(
    applicationIdOutput: String,
    versionNameOutput: String,
    versionCodeOutput: String,
): ReleaseArtifactIdentity {
    val applicationId = applicationIdOutput.trim()
    val versionName = versionNameOutput.trim()
    val versionCodeText = versionCodeOutput.trim()
    require(applicationId.isNotEmpty()) { "apkanalyzer returned an empty application ID." }
    require(versionName.isNotEmpty()) { "apkanalyzer returned an empty version name." }
    val versionCode = versionCodeText.toIntOrNull()
        ?: throw IllegalArgumentException("apkanalyzer returned a noninteger version code.")
    return ReleaseArtifactIdentity(applicationId, versionName, versionCode)
}

fun releaseArtifactIdentityFromAgpMetadata(
    applicationId: String,
    versionName: String?,
    versionCode: Int?,
): ReleaseArtifactIdentity {
    require(versionName != null) { "Release APK metadata version name is missing." }
    require(versionCode != null) { "Release APK metadata version code is missing." }
    return ReleaseArtifactIdentity(applicationId, versionName, versionCode)
}

fun validateReleaseArtifactIdentity(
    actual: ReleaseArtifactIdentity,
    expected: ReleaseArtifactIdentity,
    source: String = "APK",
) {
    require(actual == expected) { "Release $source identity mismatch: expected $expected, actual $actual." }
}

fun releaseSigningStatus(
    signingConfigured: Boolean,
    toolAvailable: Boolean,
    verificationSucceeded: Boolean,
): String {
    return when {
        toolAvailable && verificationSucceeded -> "verified"
        !signingConfigured -> "unsigned local release"
        !toolAvailable ->
            throw IllegalArgumentException("Release signing is configured but apksigner is unavailable.")
        else ->
            throw IllegalArgumentException(
                "Release signing is configured but apksigner verification failed.",
            )
    }
}

/**
 * SHA-256 digest of the signing certificate identified by [alias] in [keystore].
 *
 * Only the resulting digest is ever exposed; the password is used here and never
 * becomes a task input, log line, or configuration-cache value.
 */
fun releaseSignerCertificateSha256(
    keystore: File,
    alias: String,
    storePassword: String,
): String {
    val keyStore = try {
        KeyStore.getInstance(keystore, storePassword.toCharArray())
    } catch (failure: Exception) {
        throw GradleException(
            "Release keystore '${keystore.name}' could not be opened with the configured credentials.",
            failure,
        )
    }
    val certificate = try {
        keyStore.getCertificate(alias)
    } catch (failure: Exception) {
        throw GradleException(
            "Release keystore '${keystore.name}' has no certificate for alias '$alias'.",
            failure,
        )
    } ?: throw GradleException(
        "Release keystore '${keystore.name}' has no certificate for alias '$alias'.",
    )
    return certificateSha256(certificate)
}

/** Lowercase, colon-free SHA-256 digest of a certificate's encoded form. */
fun certificateSha256(certificate: Certificate): String =
    MessageDigest.getInstance("SHA-256")
        .digest(certificate.encoded)
        .joinToString(separator = "") { byte -> "%02x".format(Locale.ROOT, byte.toInt() and 0xff) }

/** Signer certificate digests reported by `apksigner verify --print-certs`. */
fun parseApkSignerCertificateSha256(printCertsOutput: String): List<String> {
    val marker = "certificate SHA-256 digest:"
    return printCertsOutput.lineSequence()
        .mapNotNull { line ->
            val index = line.indexOf(marker, ignoreCase = true)
            if (index < 0) {
                null
            } else {
                line.substring(index + marker.length).trim().lowercase(Locale.ROOT)
                    .replace(":", "")
                    .takeIf(String::isNotEmpty)
            }
        }
        .toList()
}

/** Fails unless every signer of the verified APK carries the expected certificate. */
fun verifyApkSignerCertificate(
    expectedSha256: String,
    signerDigests: List<String>,
) {
    val expected = expectedSha256.lowercase(Locale.ROOT).replace(":", "")
    require(signerDigests.isNotEmpty()) { "apksigner reported no signer certificate digests." }
    val foreign = signerDigests.filterNot { it == expected }
    require(foreign.isEmpty()) {
        "Release APK signer certificate mismatch: expected SHA-256 $expected, " +
            "found ${signerDigests.joinToString()}."
    }
}

@Suppress("UNUSED_PARAMETER")
fun sanitizedToolFailure(toolName: String, toolOutput: String): Nothing =
    throw IllegalArgumentException("$toolName failed; rerun the tool locally for diagnostic output.")

private fun formatFilters(filters: List<String?>): String =
    filters.joinToString(prefix = "[", postfix = "]") { it ?: "unfiltered" }
