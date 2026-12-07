package com.eterocell.rhythhaus.library

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FolderPickResultHandlerJvmTest {
    @Test
    fun onlySuccessfulPicksWithNonblankIdsRouteToRecovery() = runComposeUiTest {
        val ordinary = mutableListOf<PlatformFolderPickResult>()
        val recovery = mutableListOf<Pair<String, LibrarySource>>()
        lateinit var dispatch: (PlatformFolderPickResult) -> Unit
        setContent {
            val handler =
                rememberFolderPickResultHandler(
                    onResult = { ordinary += it },
                    onRecoveryResult = { id, source ->
                        recovery += id to source
                    },
                )
            SideEffect { dispatch = handler }
        }
        val ordinaryPicks =
            listOf(
                PlatformFolderPickResult.Success(folder),
                PlatformFolderPickResult.Success(folder, recoverySourceId = ""),
                PlatformFolderPickResult.Success(
                    folder, recoverySourceId = " \t"),
                PlatformFolderPickResult.Cancelled,
                PlatformFolderPickResult.Failure("Folder unavailable"),
            )

        runOnIdle {
            ordinaryPicks.forEach(dispatch)
            dispatch(
                PlatformFolderPickResult.Success(
                    folder, recoverySourceId = "old-source"))

            assertEquals(ordinaryPicks, ordinary)
            assertEquals(listOf("old-source" to folder), recovery)
        }
    }

    @Test
    fun retainedCallbackDeliversToRecomposedHandlers() = runComposeUiTest {
        val version = mutableStateOf(1)
        val ordinary = mutableListOf<Pair<Int, PlatformFolderPickResult>>()
        val recovery = mutableListOf<Triple<Int, String, LibrarySource>>()
        lateinit var dispatch: (PlatformFolderPickResult) -> Unit
        setContent {
            val callbackVersion = version.value
            val handler =
                rememberFolderPickResultHandler(
                    onResult = { ordinary += callbackVersion to it },
                    onRecoveryResult = { id, source ->
                        recovery += Triple(callbackVersion, id, source)
                    },
                )
            SideEffect { dispatch = handler }
        }
        val retained = runOnIdle { dispatch }
        runOnIdle { version.value = 2 }

        runOnIdle {
            retained(PlatformFolderPickResult.Cancelled)
            retained(
                PlatformFolderPickResult.Success(
                    folder, recoverySourceId = "old-source"))

            assertEquals(
                listOf<Pair<Int, PlatformFolderPickResult>>(
                    2 to PlatformFolderPickResult.Cancelled),
                ordinary,
            )
            assertEquals(listOf(Triple(2, "old-source", folder)), recovery)
        }
    }

    private val folder =
        LibrarySource(
            id = "picked-source",
            platformKind = LibraryPlatformKind.JvmFolder,
            displayName = "Music",
            handle = "/music",
            createdAtEpochMillis = 0,
        )
}
