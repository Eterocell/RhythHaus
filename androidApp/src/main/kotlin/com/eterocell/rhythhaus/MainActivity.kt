package com.eterocell.rhythhaus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

/**
 * Android host activity. Both permission controllers are constructed with this
 * Activity instance and therefore must be recreated with it.
 */
class MainActivity : ComponentActivity() {

    private lateinit var notificationPermissionController:
        AndroidNotificationPermissionController
    private lateinit var mediaStorePermissionController:
        AndroidMediaStoreAudioPermissionController

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        notificationPermissionController =
            AndroidNotificationPermissionController(this)
        mediaStorePermissionController =
            AndroidMediaStoreAudioPermissionController(this)
        notificationPermissionController.refresh()
        notificationPermissionController.requestPermissionOnLaunchIfNeeded()
        mediaStorePermissionController.refresh()

        setContent { RhythHausContent() }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun RhythHausContent() {
        if (BuildConfig.PROFILE_JOURNEYS) {
            Box(Modifier.semantics { testTagsAsResourceId = true }) {
                RhythHausApp()
            }
        } else {
            RhythHausApp()
        }
    }

    @Composable
    private fun RhythHausApp() {
        App(
            notificationPermissionController = notificationPermissionController,
            mediaStorePermissionController = mediaStorePermissionController,
        )
    }

    override fun onResume() {
        super.onResume()
        // Refresh after returning from the system permission dialog or the
        // application notification settings so the recovery surface follows
        // the authoritative permission state.
        notificationPermissionController.refresh()
        mediaStorePermissionController.refresh()
    }
}
