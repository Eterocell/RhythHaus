package com.eterocell.rhythhaus

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import com.eterocell.rhythhaus.library.ui.DesktopWindowKeys
import com.eterocell.rhythhaus.library.ui.LocalDesktopWindowKeys
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.eterocell.rhythhaus.di.startRhythHausKoin
import kotlinx.coroutines.flow.receiveAsFlow

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    startRhythHausKoin()
    application {
        val windowKeys = remember { DesktopWindowKeys() }
        Window(
            onKeyEvent = windowKeys::dispatch,
            onCloseRequest = ::exitApplication,
            title = "RhythHaus",
        ) {
            val drops = remember { desktopDropQueue() }
            val events = remember(drops) { drops.receiveAsFlow() }
            var dropActive by remember { mutableStateOf(false) }
            var desktopDropAvailable by remember { mutableStateOf(false) }
            val currentDesktopDropAvailable by
                rememberUpdatedState(desktopDropAvailable)
            val canAccept: (DragAndDropEvent) -> Boolean = { event ->
                currentDesktopDropAvailable &&
                    runCatching {
                            desktopDropCanStart(
                                transferable = event.awtTransferable,
                                isAvailable = true,
                            )
                        }
                        .getOrDefault(false)
            }
            val dropTarget =
                remember(drops) {
                    object : DragAndDropTarget {
                        override fun onDrop(event: DragAndDropEvent): Boolean =
                            try {
                                runCatching {
                                        admitDesktopDrop(
                                            transferable =
                                                event.awtTransferable,
                                            isAvailable =
                                                currentDesktopDropAvailable,
                                            onFilesDropped = {
                                                drops.trySend(it).isSuccess
                                            },
                                        )
                                    }
                                    .getOrDefault(false)
                            } finally {
                                dropActive = false
                            }

                        override fun onEntered(event: DragAndDropEvent) {
                            dropActive = canAccept(event)
                        }

                        override fun onExited(event: DragAndDropEvent) {
                            dropActive = false
                        }

                        override fun onEnded(event: DragAndDropEvent) {
                            dropActive = false
                        }
                    }
                }
            DisposableEffect(drops) {
                onDispose {
                    drops.close()
                }
            }
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .dragAndDropTarget(
                            shouldStartDragAndDrop = canAccept,
                            target = dropTarget,
                        ),
            ) {
                CompositionLocalProvider(LocalDesktopWindowKeys provides windowKeys) {
                    App(
                        desktopDropEvents = events,
                        desktopPointerAvailable = true,
                        desktopDropActive = desktopDropAvailable && dropActive,
                        onDesktopDropAvailabilityChanged = { available ->
                            desktopDropAvailable = available
                            if (!available) dropActive = false
                        },
                    )
                }
            }
        }
    }
}
