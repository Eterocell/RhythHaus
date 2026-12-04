package com.eterocell.gradle.android

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AndroidAbiContractTest {
    @Test
    fun aabReleaseTasksRemainIndependentFromSplitApkMode() {
        listOf(
            listOf(":androidApp:bundleRelease"),
            listOf(":androidApp:verifyReleaseAab"),
            listOf("verifyReleaseAab"),
        ).forEach { requestedTasks ->
            assertFalse(shouldConfigureSplitApks(splitRequested = true, requestedTasks))
        }
        assertTrue(shouldConfigureSplitApks(true, listOf(":androidApp:assembleRelease")))
        assertTrue(shouldConfigureSplitApks(true, listOf(":androidApp:verifyReleaseApks")))
        assertFalse(shouldConfigureSplitApks(false, listOf(":androidApp:assembleRelease")))
    }

    @Test
    fun exactSplitModeRejectsMixedApkAndAabReleaseRequests() {
        listOf(
            listOf(":androidApp:assembleRelease", ":androidApp:bundleRelease"),
            listOf(":androidApp:verifyReleaseApks", ":androidApp:verifyReleaseAab"),
        ).forEach { requestedTasks ->
            val error = assertFailsWith<IllegalArgumentException> {
                shouldConfigureSplitApks(splitRequested = true, requestedTasks)
            }
            assertTrue(error.message.orEmpty().contains("separate Gradle invocations"))
        }
    }

    @Test
    fun approvedOrderedValueIsAccepted() {
        assertEquals(
            APPROVED_RHYTHHAUS_ANDROID_ABIS,
            parseRhythHausAndroidAbis("arm64-v8a,armeabi-v7a,x86_64"),
        )
    }

    @Test
    fun acceptedEntriesAreTrimmed() {
        assertEquals(
            APPROVED_RHYTHHAUS_ANDROID_ABIS,
            parseRhythHausAndroidAbis(" arm64-v8a , armeabi-v7a , x86_64 "),
        )
    }

    @Test
    fun missingAndBlankValuesAreRejected() {
        listOf(null, "", "   ").forEach { value ->
            val error = assertFailsWith<IllegalArgumentException> {
                parseRhythHausAndroidAbis(value)
            }

            assertTrue(
                error.message.orEmpty().contains(
                    "Missing required Gradle property 'rhythhaus.android.abis'; expected 'arm64-v8a,armeabi-v7a,x86_64'.",
                ),
            )
        }
    }

    @Test
    fun blankEntriesAreRejected() {
        val error = assertFailsWith<IllegalArgumentException> {
            parseRhythHausAndroidAbis("arm64-v8a,,x86_64")
        }

        assertTrue(error.message.orEmpty().contains("contains a blank ABI entry"))
    }

    @Test
    fun duplicateEntriesAreRejected() {
        val error = assertFailsWith<IllegalArgumentException> {
            parseRhythHausAndroidAbis("arm64-v8a,arm64-v8a,x86_64")
        }

        assertTrue(error.message.orEmpty().contains("contains duplicate ABI(s): arm64-v8a"))
    }

    @Test
    fun reorderedEntriesAreRejected() {
        assertExactApprovedOrderError("x86_64,armeabi-v7a,arm64-v8a")
    }

    @Test
    fun unsupportedAbiIsRejected() {
        assertExactApprovedOrderError("arm64-v8a,armeabi-v7a,x86")
    }

    @Test
    fun reducedAbiSetIsRejected() {
        assertExactApprovedOrderError("arm64-v8a,x86_64")
    }

    @Test
    fun splitModeAcceptsOnlyLowercaseBooleanAndRejectsTypos() {
        assertTrue(isRhythHausSplitApkEnabled("true"))
        listOf(null, "", "false").forEach { value ->
            assertFalse(isRhythHausSplitApkEnabled(value))
        }
        listOf("TRUE", "True", " true", "true ", "1", "yes", "ture").forEach { value ->
            val error = assertFailsWith<IllegalArgumentException> {
                isRhythHausSplitApkEnabled(value)
            }
            assertTrue(
                error.message.orEmpty().contains("must be 'true' or 'false'"),
                error.message,
            )
        }
    }

    private fun assertExactApprovedOrderError(value: String) {
        val error = assertFailsWith<IllegalArgumentException> {
            parseRhythHausAndroidAbis(value)
        }

        assertTrue(
            error.message.orEmpty().contains(
                "must resolve to exactly [arm64-v8a, armeabi-v7a, x86_64] in this order",
            ),
        )
    }
}
