package com.eterocell.gradle.android

import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import javax.inject.Inject

const val RHYTHHAUS_ANDROID_ABIS_PROPERTY = "rhythhaus.android.abis"
const val RHYTHHAUS_ANDROID_SPLIT_APK_PROPERTY = "rhythhaus.android.splitApk"

val APPROVED_RHYTHHAUS_ANDROID_ABIS = listOf("arm64-v8a", "armeabi-v7a", "x86_64")

private val SUPPORTED_RELEASE_TASKS =
    listOf("assembleRelease", "bundleRelease", "verifyReleaseAab", "verifyReleaseApks")

abstract class RhythHausAndroidAbiContractExtension @Inject constructor(
    objects: ObjectFactory,
) {
    val abis: ListProperty<String> = objects.listProperty(String::class.java)
    val splitApkEnabled: Property<Boolean> = objects.property(Boolean::class.java)
}

fun parseRhythHausAndroidAbis(value: String?): List<String> {
    if (value.isNullOrBlank()) {
        throw IllegalArgumentException(
            "Missing required Gradle property '$RHYTHHAUS_ANDROID_ABIS_PROPERTY'; " +
                "expected '${APPROVED_RHYTHHAUS_ANDROID_ABIS.joinToString(",")}'.",
        )
    }

    val abis = value.split(',').map(String::trim)
    if (abis.any(String::isEmpty)) {
        throw IllegalArgumentException(
            "Gradle property '$RHYTHHAUS_ANDROID_ABIS_PROPERTY' contains a blank ABI entry.",
        )
    }

    val duplicates = abis.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
    if (duplicates.isNotEmpty()) {
        throw IllegalArgumentException(
            "Gradle property '$RHYTHHAUS_ANDROID_ABIS_PROPERTY' contains duplicate ABI(s): " +
                duplicates.joinToString(", "),
        )
    }

    if (abis != APPROVED_RHYTHHAUS_ANDROID_ABIS) {
        throw IllegalArgumentException(
            "Gradle property '$RHYTHHAUS_ANDROID_ABIS_PROPERTY' must resolve to exactly " +
                "$APPROVED_RHYTHHAUS_ANDROID_ABIS in this order; actual $abis.",
        )
    }

    return abis
}

fun isRhythHausSplitApkEnabled(value: String?): Boolean =
    when (value) {
        null, "", "false" -> false
        "true" -> true
        else ->
            throw IllegalArgumentException(
                "Gradle property '$RHYTHHAUS_ANDROID_SPLIT_APK_PROPERTY' must be 'true' or " +
                    "'false', was '$value'.",
            )
    }

fun shouldConfigureSplitApks(
    splitRequested: Boolean,
    requestedTasks: List<String>,
): Boolean {
    if (!splitRequested) return false
    val requestedNames = expandRequestedTaskNames(requestedTasks)
    val requestsAab = requestedNames.any { it in AAB_RELEASE_TASKS }
    val requestsApks = requestedNames.any { it in APK_RELEASE_TASKS }
    require(!(requestsAab && requestsApks)) {
        "AGP 9.3 requires split APK and AAB release tasks to run in separate Gradle invocations."
    }
    // Split configuration is only meaningful for release APK requests; every other invocation
    // (debug assembly, tests, IDE sync, aggregate builds) keeps the ordinary configuration.
    return requestsApks
}

private val AAB_RELEASE_TASKS = setOf("bundleRelease", "verifyReleaseAab")
private val APK_RELEASE_TASKS = setOf("assembleRelease", "verifyReleaseApks")

/** Expands the camel-case/abbreviation task names Gradle accepts (`bR`, `vRelApks`). */
internal fun expandRequestedTaskNames(requestedTasks: List<String>): List<String> =
    requestedTasks.flatMap { taskPath ->
        val requestedName = taskPath.substringAfterLast(':')
        val matches = SUPPORTED_RELEASE_TASKS.filter { matchesAbbreviation(it, requestedName) }
        if (matches.isEmpty()) listOf(requestedName) else matches
    }

private fun matchesAbbreviation(candidate: String, requested: String): Boolean {
    if (requested.isEmpty() || requested.length > candidate.length) return false
    if (candidate == requested) return true
    val humps = camelHumps(candidate)
    var humpIndex = 0
    var requestedIndex = 0
    while (requestedIndex < requested.length && humpIndex < humps.size) {
        val hump = humps[humpIndex]
        var matched = 0
        while (requestedIndex < requested.length &&
            matched < hump.length &&
            requested[requestedIndex].equals(hump[matched], ignoreCase = true)
        ) {
            requestedIndex++
            matched++
        }
        if (matched == 0) return false
        humpIndex++
    }
    return requestedIndex == requested.length
}

/** Splits a camel-case name into humps: `verifyReleaseApks` -> verify, Release, Apks. */
private fun camelHumps(name: String): List<String> {
    val humps = mutableListOf<String>()
    val current = StringBuilder()
    name.forEachIndexed { index, char ->
        if (index > 0 && char.isUpperCase() && current.isNotEmpty()) {
            humps += current.toString()
            current.clear()
        }
        current.append(char)
    }
    if (current.isNotEmpty()) humps += current.toString()
    return humps
}
