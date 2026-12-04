package com.eterocell.rhythhaus

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

/**
 * Verifies that registering a MediaPlayer target preserves its enabled state.
 */
@OptIn(ExperimentalForeignApi::class)
class IOSCommandEnabledAfterTargetTest {

    @Test
    fun command_isEnabled_remainsTrue_afterAddTargetWithHandler() {
        val cc = MPRemoteCommandCenter.sharedCommandCenter()
        val commands: List<MPRemoteCommand> =
            listOf(
                cc.playCommand,
                cc.pauseCommand,
                cc.togglePlayPauseCommand,
                cc.stopCommand,
                cc.changePlaybackPositionCommand,
                cc.previousTrackCommand,
                cc.nextTrackCommand,
            )
        val previousEnabled = commands.map { it.enabled }
        val removeTargets = mutableListOf<() -> Unit>()
        try {
            commands.forEach { it.setEnabled(true) }
            commands.forEach { command ->
                val target = command.addTargetWithHandler {
                    MPRemoteCommandHandlerStatusSuccess
                }
                removeTargets += { command.removeTarget(target) }
            }
            commands.forEach { command ->
                assertTrue(
                    command.enabled,
                    "Command must remain enabled after adding its target")
            }
        } finally {
            removeTargets.forEach { it() }
            commands.zip(previousEnabled).forEach { (command, enabled) ->
                command.setEnabled(enabled)
            }
        }
    }
}
