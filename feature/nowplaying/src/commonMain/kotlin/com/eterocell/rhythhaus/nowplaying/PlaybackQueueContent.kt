package com.eterocell.rhythhaus.nowplaying

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.PlayableTrack
import com.eterocell.rhythhaus.PlaybackState
import com.eterocell.rhythhaus.QueueMutationResult
import com.eterocell.rhythhaus.QueueOccurrence
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import com.eterocell.rhythhaus.ui.BackChip
import com.eterocell.rhythhaus.ui.DismissalAppearance
import com.eterocell.rhythhaus.ui.FeatureAppearanceSource
import com.eterocell.rhythhaus.ui.FeatureDestination
import com.eterocell.rhythhaus.ui.FeatureDismissal
import com.eterocell.rhythhaus.ui.FeatureDismissalPublisher
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.HausControlIcon
import com.eterocell.rhythhaus.ui.HausControlSymbol
import com.eterocell.rhythhaus.ui.HausMenu
import com.eterocell.rhythhaus.ui.HausMenuItem
import com.eterocell.rhythhaus.ui.HausDialog
import com.eterocell.rhythhaus.ui.HausIconButton as IconButton
import com.eterocell.rhythhaus.ui.HausSongRow
import com.eterocell.rhythhaus.ui.HausWindowOverlayPublisher
import com.eterocell.rhythhaus.ui.LazyArtworkImage
import com.eterocell.rhythhaus.ui.LocalHausDesktopDensity
import com.eterocell.rhythhaus.ui.PublishFeatureDismissal
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.nowplaying.generated.resources.Res
import rhythhaus.feature.nowplaying.generated.resources.queue_back_to_player
import rhythhaus.feature.nowplaying.generated.resources.queue_changed
import rhythhaus.feature.nowplaying.generated.resources.queue_clear_confirm
import rhythhaus.feature.nowplaying.generated.resources.queue_clear_confirmation
import rhythhaus.feature.nowplaying.generated.resources.queue_clear_upcoming
import rhythhaus.feature.nowplaying.generated.resources.queue_current
import rhythhaus.feature.nowplaying.generated.resources.queue_current_state
import rhythhaus.feature.nowplaying.generated.resources.queue_drag_format
import rhythhaus.feature.nowplaying.generated.resources.queue_empty
import rhythhaus.feature.nowplaying.generated.resources.queue_actions_format
import rhythhaus.feature.nowplaying.generated.resources.queue_move_down_format
import rhythhaus.feature.nowplaying.generated.resources.queue_move_up_format
import rhythhaus.feature.nowplaying.generated.resources.queue_played
import rhythhaus.feature.nowplaying.generated.resources.queue_played_state
import rhythhaus.feature.nowplaying.generated.resources.queue_remove_format
import rhythhaus.feature.nowplaying.generated.resources.queue_save_as_playlist
import rhythhaus.feature.nowplaying.generated.resources.queue_save_cancel
import rhythhaus.feature.nowplaying.generated.resources.queue_save_create
import rhythhaus.feature.nowplaying.generated.resources.queue_save_failed
import rhythhaus.feature.nowplaying.generated.resources.queue_save_name_label
import rhythhaus.feature.nowplaying.generated.resources.queue_title
import rhythhaus.feature.nowplaying.generated.resources.queue_upcoming
import rhythhaus.feature.nowplaying.generated.resources.queue_upcoming_state
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults

/** Result of saving the current playback queue as a playlist. */
public enum class QueueSaveOutcome {
    Confirmed,
    Failed,
}

internal enum class QueueRowRole {
    Played,
    Current,
    Upcoming,
}

internal enum class QueueRowState {
    Played,
    Current,
    Upcoming,
}

internal enum class QueueRowAction {
    Drag,
    MoveUp,
    MoveDown,
    Remove,
}

internal enum class QueueActionPlacement {
    None,
    Inline,
    SecondaryRow,
    Menu,
}

internal data class QueueRowLayoutPolicy(
    val actionPlacement: QueueActionPlacement,
    val minimumInteractiveTarget: Dp = 44.dp,
)

internal fun queueRowLayoutPolicy(
    availableWidth: Dp,
    isEditable: Boolean,
    desktopDensity: Boolean,
): QueueRowLayoutPolicy =
    QueueRowLayoutPolicy(
        actionPlacement =
            when {
                !isEditable -> QueueActionPlacement.None
                !desktopDensity -> QueueActionPlacement.Menu
                availableWidth < 520.dp -> QueueActionPlacement.SecondaryRow
                else -> QueueActionPlacement.Inline
            },
        minimumInteractiveTarget = if (desktopDensity) 44.dp else 48.dp,
    )

internal data class QueueRowPresentation(
    val occurrence: QueueOccurrence,
    val role: QueueRowRole,
    val canDrag: Boolean,
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    val canRemove: Boolean,
    val semanticRole: Role? = null,
    val semanticState: QueueRowState =
        if (role == QueueRowRole.Current) QueueRowState.Current
        else QueueRowState.Upcoming,
    val actionTrackTitle: String? =
        occurrence.track.title.takeIf { role == QueueRowRole.Upcoming },
) {
    val availableActions: Set<QueueRowAction> = buildSet {
        if (canDrag) add(QueueRowAction.Drag)
        if (canMoveUp) add(QueueRowAction.MoveUp)
        if (canMoveDown) add(QueueRowAction.MoveDown)
        if (canRemove) add(QueueRowAction.Remove)
    }
}

internal data class PlaybackQueuePresentation(
    val playedRows: List<QueueRowPresentation>,
    val currentRow: QueueRowPresentation?,
    val upcomingRows: List<QueueRowPresentation>,
) {
    val isEmpty: Boolean
        get() =
            playedRows.isEmpty() && currentRow == null && upcomingRows.isEmpty()

    val upcomingOccurrenceIds: List<String> = upcomingRows.map {
        it.occurrence.id
    }

    val saveableTrackIds: List<String> =
        currentRow?.let { current ->
            buildList {
                add(current.occurrence.track.id)
                upcomingRows.forEach { add(it.occurrence.track.id) }
            }
        } ?: emptyList()
}

internal fun playbackQueuePresentation(
    state: PlaybackState,
): PlaybackQueuePresentation {
    val currentIndex =
        state.queue.indexOfFirst { it.id == state.currentOccurrenceId }
    val playedRows = buildList {
        for (index in 0 until currentIndex.coerceAtLeast(0)) {
            add(
                QueueRowPresentation(
                    occurrence = state.queue[index],
                    role = QueueRowRole.Played,
                    canDrag = false,
                    canMoveUp = false,
                    canMoveDown = false,
                    canRemove = false,
                    semanticState = QueueRowState.Played,
                ),
            )
        }
    }
    val currentRow =
        state.queue.getOrNull(currentIndex)?.let { occurrence ->
            QueueRowPresentation(
                occurrence = occurrence,
                role = QueueRowRole.Current,
                canDrag = false,
                canMoveUp = false,
                canMoveDown = false,
                canRemove = false,
            )
        }
    val upcomingStart = if (currentIndex >= 0) currentIndex + 1 else 0
    val upcomingCount = (state.queue.size - upcomingStart).coerceAtLeast(0)
    val upcomingRows = buildList {
        for (index in upcomingStart until state.queue.size) {
            val upcomingIndex = index - upcomingStart
            add(
                QueueRowPresentation(
                    occurrence = state.queue[index],
                    role = QueueRowRole.Upcoming,
                    canDrag = true,
                    canMoveUp = upcomingIndex > 0,
                    canMoveDown = upcomingIndex < upcomingCount - 1,
                    canRemove = true,
                ),
            )
        }
    }
    return PlaybackQueuePresentation(playedRows, currentRow, upcomingRows)
}

internal fun queueDragTargetIndex(
    pointerY: Float,
    rowCenters: Map<String, Float>,
    upcomingIds: List<String>,
    fallbackOccurrenceId: String,
): Int {
    val fallbackIndex =
        upcomingIds.indexOf(fallbackOccurrenceId).coerceAtLeast(0)
    var nearestIndex = fallbackIndex
    var nearestDistance = Float.POSITIVE_INFINITY
    for (index in upcomingIds.indices) {
        val center = rowCenters[upcomingIds[index]] ?: continue
        val distance = kotlin.math.abs(center - pointerY)
        if (distance < nearestDistance) {
            nearestIndex = index
            nearestDistance = distance
        }
    }
    return nearestIndex
}

private data class QueueNameDraft(
    val enteredText: String = "",
    val showFailure: Boolean = false,
) {
    fun confirmedName(): String? = enteredText.trim().takeIf(String::isNotEmpty)

    fun validationFailed(): QueueNameDraft = copy(showFailure = true)
}

private data class QueueSaveDraft(
    val name: QueueNameDraft,
    val trackIds: List<String>,
    val appearance: DismissalAppearance,
    val pending: Boolean = false,
)

/**
 * Renders the authoritative playback queue surface used by expanded Now
 * Playing. Queue mutations are supplied by the host and retain their existing
 * serialized controller path.
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
public fun PlaybackQueueContent(
    playbackState: PlaybackState,
    destination: FeatureDestination,
    appearanceSource: FeatureAppearanceSource,
    dismissalPublisher: FeatureDismissalPublisher,
    windowOverlayPublisher: HausWindowOverlayPublisher?,
    onClose: () -> Unit,
    onSaveQueueAsPlaylist:
        (String, List<String>, (QueueSaveOutcome) -> Unit) -> Unit,
    onReorderUpcoming: suspend (String, Int) -> QueueMutationResult,
    onRemoveUpcoming: suspend (String) -> QueueMutationResult,
    onClearUpcoming: suspend () -> QueueMutationResult,
    artworkLoader: suspend (String) -> ByteArray? = { null },
    modifier: Modifier = Modifier,
) {
    val desktopDensity = LocalHausDesktopDensity.current
    var showQueueChanged by remember { mutableStateOf(false) }
    var saveDraft by remember { mutableStateOf<QueueSaveDraft?>(null) }
    var saveFailed by remember { mutableStateOf(false) }
    var clearConfirmation by remember {
        mutableStateOf<DismissalAppearance?>(null)
    }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 72.dp.toPx() }
    val currentOnClose by rememberUpdatedState(onClose)
    val rowCenters = remember { mutableStateMapOf<String, Float>() }
    val presentation =
        remember(playbackState.currentOccurrenceId, playbackState.queue) {
            playbackQueuePresentation(playbackState)
        }
    val backDescription = stringResource(Res.string.queue_back_to_player)
    val backFocusRequester = remember { FocusRequester() }
    val saveQueueFocusRequester = remember { FocusRequester() }
    val queueSurfaceAttached = remember { mutableStateOf(true) }
    DisposableEffect(queueSurfaceAttached) {
        onDispose { queueSurfaceAttached.value = false }
    }

    Column(
        modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth().pointerInput(dismissThresholdPx) {
                    var totalDrag = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onVerticalDrag = { _, amount -> totalDrag += amount },
                        onDragEnd = {
                            if (totalDrag >= dismissThresholdPx) {
                                currentOnClose()
                            }
                        },
                        onDragCancel = { totalDrag = 0f },
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackChip(
                onClick = onClose,
                modifier =
                    Modifier.focusRequester(backFocusRequester).semantics {
                        contentDescription = backDescription
                    },
            )
            Text(
                stringResource(Res.string.queue_title),
                modifier = Modifier.weight(1f),
                color = HausColors.current.textPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
            )
        }
        LazyColumn(
            modifier =
                Modifier.fillMaxWidth()
                    .weight(1f)
                    .testTag("NowPlayingQueueList")
                    .focusRestorer()
                    .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (presentation.saveableTrackIds.isNotEmpty()) {
                item(key = "queue-save") {
                    Button(
                        onClick = {
                            saveDraft =
                                QueueSaveDraft(
                                    name = QueueNameDraft(),
                                    trackIds = presentation.saveableTrackIds,
                                    appearance =
                                        appearanceSource.next("save-queue"),
                                )
                            saveFailed = false
                        },
                        modifier =
                            Modifier.focusRequester(saveQueueFocusRequester)
                                .fillMaxWidth()
                                .height(48.dp),
                        cornerRadius = 16.dp,
                        colors =
                            ButtonDefaults.buttonColors(
                                HausColors.current.textPrimary,
                                HausColors.current.background,
                            ),
                    ) {
                        Text(stringResource(Res.string.queue_save_as_playlist))
                    }
                }
            }
            if (presentation.isEmpty) {
                item(key = "queue-empty") {
                    Text(
                        stringResource(Res.string.queue_empty),
                        modifier =
                            Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        color = HausColors.current.textSecondary,
                        fontSize = 15.sp,
                    )
                }
            } else {
                if (presentation.playedRows.isNotEmpty()) {
                    item(key = "queue-played-label") {
                        PlaybackQueueSectionLabel(
                            stringResource(Res.string.queue_played),
                        )
                    }
                    itemsIndexed(
                        items = presentation.playedRows,
                        key = { _, row -> row.occurrence.id },
                    ) { _, row ->
                        PlaybackQueueOccurrenceRow(
                            row = row,
                            artworkLoader = artworkLoader,
                            desktopDensity = desktopDensity,
                        )
                    }
                }
                presentation.currentRow?.let { current ->
                    item(key = "queue-current-label") {
                        PlaybackQueueSectionLabel(
                            stringResource(Res.string.queue_current),
                        )
                    }
                    item(key = current.occurrence.id) {
                        PlaybackQueueOccurrenceRow(
                            row = current,
                            artworkLoader = artworkLoader,
                            desktopDensity = desktopDensity,
                        )
                    }
                }
                if (presentation.upcomingRows.isNotEmpty()) {
                    item(key = "queue-upcoming-label") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlaybackQueueSectionLabel(
                                stringResource(Res.string.queue_upcoming),
                                Modifier.weight(1f),
                            )
                            QueueCompactAction(
                                stringResource(Res.string.queue_clear_upcoming),
                                Modifier,
                            ) {
                                clearConfirmation =
                                    appearanceSource.next("queue")
                            }
                        }
                    }
                    itemsIndexed(
                        items = presentation.upcomingRows,
                        key = { _, row -> row.occurrence.id },
                    ) { index, row ->
                        PlaybackQueueOccurrenceRow(
                            row = row,
                            artworkLoader = artworkLoader,
                            desktopDensity = desktopDensity,
                            upcomingIndex = index,
                            upcomingIds = presentation.upcomingOccurrenceIds,
                            rowCenters = rowCenters,
                            onMove = { offset ->
                                scope.launch {
                                    showQueueChanged =
                                        onReorderUpcoming(
                                            row.occurrence.id,
                                            index + offset,
                                        ) is
                                            QueueMutationResult.Rejected
                                }
                            },
                            onDragTarget = { targetIndex ->
                                scope.launch {
                                    showQueueChanged =
                                        onReorderUpcoming(
                                            row.occurrence.id,
                                            targetIndex,
                                        ) is
                                            QueueMutationResult.Rejected
                                }
                            },
                            onRemove = {
                                scope.launch {
                                    showQueueChanged =
                                        onRemoveUpcoming(row.occurrence.id) is
                                            QueueMutationResult.Rejected
                                    if (!showQueueChanged) {
                                        androidx.compose.runtime.withFrameNanos { }
                                        if (queueSurfaceAttached.value) backFocusRequester.requestFocus()
                                    }
                                }
                            },
                        )
                    }
                }
            }
            if (showQueueChanged) {
                item(key = "queue-changed") {
                    Text(
                        stringResource(Res.string.queue_changed),
                        color = HausColors.current.primaryAction,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }

    val saveAppearance = saveDraft?.appearance
    val clearAppearance = clearConfirmation
    PublishFeatureDismissal(
        destination = destination,
        publisher = dismissalPublisher,
        dismissal =
            saveDraft?.let {
                FeatureDismissal.Modal(
                    destination,
                    checkNotNull(saveAppearance),
                )
            }
                ?: clearConfirmation?.let {
                    FeatureDismissal.Modal(
                        destination,
                        checkNotNull(clearAppearance),
                    )
                },
    ) { dismissal ->
        when (dismissal.appearance) {
            saveAppearance -> {
                saveDraft = null
                saveFailed = false
            }
            clearAppearance -> clearConfirmation = null
            else -> Unit
        }
    }

    val modalContent: (@Composable () -> Unit)? =
        if (saveDraft == null && clearConfirmation == null) {
            null
        } else {
            @Composable {
                saveDraft?.let { save ->
                    QueueSaveDialog(
                        title =
                            stringResource(Res.string.queue_save_as_playlist),
                        confirmLabel =
                            stringResource(Res.string.queue_save_create),
                        draft = save.name,
                        showSaveFailed = saveFailed,
                        isPending = save.pending,
                        onDraftChange = {
                            if (saveDraft?.appearance == save.appearance &&
                                !save.pending) {
                                saveDraft = save.copy(name = QueueNameDraft(it))
                                saveFailed = false
                            }
                        },
                        onDismiss = {
                            if (saveDraft?.appearance == save.appearance) {
                                saveDraft = null
                                saveFailed = false
                            }
                        },
                        onConfirm = {
                            if (saveDraft?.appearance == save.appearance &&
                                !save.pending) {
                                val name = save.name.confirmedName()
                                if (name == null) {
                                    saveDraft =
                                        save.copy(
                                            name = save.name.validationFailed(),
                                        )
                                } else {
                                    saveDraft = save.copy(pending = true)
                                    onSaveQueueAsPlaylist(
                                        name,
                                        save.trackIds,
                                    ) { outcome ->
                                        if (saveDraft?.appearance ==
                                            save.appearance) {
                                            saveFailed =
                                                outcome ==
                                                    QueueSaveOutcome.Failed
                                            saveDraft =
                                                if (outcome ==
                                                    QueueSaveOutcome
                                                        .Confirmed) {
                                                    null
                                                } else {
                                                    save.copy(pending = false)
                                                }
                                        }
                                    }
                                }
                            }
                        },
                    )
                }

                clearConfirmation?.let { confirmation ->
                    QueueConfirmationDialog(
                        title = stringResource(Res.string.queue_clear_confirm),
                        message =
                            stringResource(Res.string.queue_clear_confirmation),
                        onDismiss = {
                            if (clearConfirmation == confirmation) {
                                clearConfirmation = null
                            }
                        },
                        onConfirm = {
                            if (clearConfirmation == confirmation) {
                                clearConfirmation = null
                                scope.launch {
                                    showQueueChanged =
                                        onClearUpcoming() is
                                            QueueMutationResult.Rejected
                                }
                            }
                        },
                    )
                }
            }
        }
    val currentModalContent by rememberUpdatedState(modalContent)
    val hostedModalContent: @Composable () -> Unit = remember {
        @Composable {
            val content = currentModalContent
            if (content != null) {
                content()
            }
        }
    }
    if (windowOverlayPublisher == null) {
        modalContent?.invoke()
    } else {
        val ownsPublishedOverlay =
            remember(windowOverlayPublisher) {
                mutableStateOf(false)
            }
        DisposableEffect(windowOverlayPublisher) {
            onDispose {
                if (ownsPublishedOverlay.value) {
                    ownsPublishedOverlay.value = false
                    windowOverlayPublisher.publish(null, null)
                }
            }
        }
        SideEffect {
            val restoreFocus: (() -> Boolean)? =
                if (saveDraft != null &&
                    presentation.saveableTrackIds.isNotEmpty()) {
                    {
                        queueSurfaceAttached.value &&
                            saveQueueFocusRequester.requestFocus()
                    }
                } else {
                    null
                }
            if (modalContent == null) {
                if (ownsPublishedOverlay.value) {
                    ownsPublishedOverlay.value = false
                    windowOverlayPublisher.publish(null, null)
                }
            } else {
                windowOverlayPublisher.publish(
                    hostedModalContent,
                    restoreInvokerFocus = restoreFocus,
                )
                ownsPublishedOverlay.value = true
            }
        }
    }
}

@Composable
private fun QueueCompactAction(
    text: String,
    modifier: Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).semantics {
                contentDescription = text
            },
        cornerRadius = 14.dp,
        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        colors =
            ButtonDefaults.buttonColors(
                color = HausColors.current.surface,
                contentColor = HausColors.current.textPrimary,
            ),
    ) {
        Text(
            text = text,
            modifier = Modifier.semantics { contentDescription = text },
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 20.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QueueSaveDialog(
    title: String,
    draft: QueueNameDraft,
    showSaveFailed: Boolean,
    onDraftChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String = title,
    isPending: Boolean = false,
) {
    HausDialog(
        title = title,
        onDismiss = onDismiss,
        body = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    title,
                    color = HausColors.current.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                )
                TextField(
                    value = draft.enteredText,
                    onValueChange = onDraftChange,
                    modifier =
                        Modifier.fillMaxWidth().testTag("playlist-name-field"),
                    label = stringResource(Res.string.queue_save_name_label),
                    useLabelAsPlaceholder = true,
                    enabled = !isPending,
                    singleLine = true,
                    insideMargin = DpSize(14.dp, 12.dp),
                    cornerRadius = 12.dp,
                    textStyle =
                        TextStyle(
                            color = HausColors.current.textPrimary,
                            fontSize = 15.sp,
                        ),
                    cursorBrush = SolidColor(HausColors.current.primaryAction),
                    colors =
                        TextFieldDefaults.textFieldColors(
                            backgroundColor = HausColors.current.background,
                            borderColor = HausColors.current.divider,
                            labelColor = HausColors.current.textSecondary,
                        ),
                )
                if (draft.showFailure) {
                    Text(
                        stringResource(Res.string.queue_save_name_label),
                        color = HausColors.current.error,
                        fontSize = 12.sp,
                    )
                }
                if (showSaveFailed) {
                    Text(
                        stringResource(Res.string.queue_save_failed),
                        color = HausColors.current.error,
                        fontSize = 13.sp,
                    )
                }
            }
        },
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QueueCompactAction(
                    stringResource(Res.string.queue_save_cancel),
                    Modifier.weight(1f),
                    onClick = onDismiss,
                )
                QueueCompactAction(
                    confirmLabel,
                    Modifier.weight(1f).testTag("playlist-name-confirm"),
                    enabled = !isPending,
                    onClick = onConfirm,
                )
            }
        },
    )
}

@Composable
private fun QueueConfirmationDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    HausDialog(
        title = title,
        onDismiss = onDismiss,
        body = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    title,
                    color = HausColors.current.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    message,
                    color = HausColors.current.textSecondary,
                    fontSize = 14.sp,
                )
            }
        },
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QueueCompactAction(
                    stringResource(Res.string.queue_save_cancel),
                    Modifier.weight(1f),
                    onClick = onDismiss,
                )
                QueueCompactAction(
                    title,
                    Modifier.weight(1f).testTag("playlist-confirm"),
                    onClick = onConfirm,
                )
            }
        },
    )
}

@Composable
private fun PlaybackQueueSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.padding(vertical = 4.dp),
        color = HausColors.current.textPrimary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Black,
    )
}

@Composable
private fun PlaybackQueueOccurrenceRow(
    row: QueueRowPresentation,
    artworkLoader: suspend (String) -> ByteArray?,
    desktopDensity: Boolean,
    upcomingIndex: Int = -1,
    upcomingIds: List<String> = emptyList(),
    rowCenters: MutableMap<String, Float> = mutableMapOf(),
    onMove: (Int) -> Unit = {},
    onDragTarget: (Int) -> Unit = {},
    onRemove: () -> Unit = {},
) {
    val isCurrent = row.role == QueueRowRole.Current
    val rowState =
        stringResource(
            when (row.semanticState) {
                QueueRowState.Played -> Res.string.queue_played_state
                QueueRowState.Current -> Res.string.queue_current_state
                QueueRowState.Upcoming -> Res.string.queue_upcoming_state
            },
        )
    val actionTrackTitle = row.actionTrackTitle ?: row.occurrence.track.title
    val moveUp =
        stringResource(Res.string.queue_move_up_format, actionTrackTitle)
    val moveDown =
        stringResource(Res.string.queue_move_down_format, actionTrackTitle)
    val drag = stringResource(Res.string.queue_drag_format, actionTrackTitle)
    val remove =
        stringResource(Res.string.queue_remove_format, actionTrackTitle)
    if (upcomingIndex >= 0) {
        DisposableEffect(row.occurrence.id, rowCenters) {
            onDispose { rowCenters.remove(row.occurrence.id) }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val layoutPolicy =
            queueRowLayoutPolicy(
                maxWidth,
                row.availableActions.isNotEmpty(),
                desktopDensity,
            )
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .then(
                        if (upcomingIndex >= 0) {
                            Modifier.onGloballyPositioned { coordinates ->
                                rowCenters[row.occurrence.id] =
                                    coordinates
                                        .localToRoot(
                                            Offset(
                                                coordinates.size.width / 2f,
                                                coordinates.size.height / 2f,
                                            ),
                                        )
                                        .y
                            }
                        } else Modifier,
                    )
                    .semantics {
                        row.semanticRole?.let { role = it }
                        if (!isCurrent) stateDescription = rowState
                    },
        ) {
            HausSongRow(
                title = row.occurrence.track.title,
                subtitle = row.occurrence.track.artist,
                selectionMode = false,
                selected = false,
                playing = isCurrent,
                interactive = false,
                onActivate = {},
                onSelect = null,
                selectLabel = null,
                playingLabel = rowState,
                artwork = {
                    PlaybackQueueArtwork(row.occurrence.track, artworkLoader)
                },
                indicator = {
                    HausControlIcon(
                        HausControlSymbol.Play,
                        HausColors.current.primaryAction)
                },
                trailing = {
                    if (layoutPolicy.actionPlacement ==
                        QueueActionPlacement.Inline) {
                        PlaybackQueueMutationActions(
                            row,
                            layoutPolicy.minimumInteractiveTarget,
                            moveUp,
                            moveDown,
                            remove,
                            onMove,
                            onRemove,
                        )
                    }
                    if (layoutPolicy.actionPlacement == QueueActionPlacement.Menu) {
                        QueueOccurrenceMenu(row, actionTrackTitle, moveUp, moveDown, remove, onMove, onRemove)
                    }
                    if (QueueRowAction.Drag in row.availableActions) {
                        PlaybackQueueDragHandle(
                            row,
                            upcomingIndex,
                            upcomingIds,
                            rowCenters,
                            layoutPolicy.minimumInteractiveTarget,
                            drag,
                            onDragTarget,
                        )
                    }
                },
            )
            if (layoutPolicy.actionPlacement ==
                QueueActionPlacement.SecondaryRow) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    PlaybackQueueMutationActions(
                        row,
                        layoutPolicy.minimumInteractiveTarget,
                        moveUp,
                        moveDown,
                        remove,
                        onMove,
                        onRemove,
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueOccurrenceMenu(
    row: QueueRowPresentation,
    title: String,
    up: String,
    down: String,
    remove: String,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var expanded by remember(row.occurrence.id) { mutableStateOf(false) }
    val label = stringResource(Res.string.queue_actions_format, title)
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(48.dp).semantics { contentDescription = label },
            backgroundColor = Color.Transparent,
        ) { HausControlIcon(HausControlSymbol.More, HausColors.current.textPrimary) }
        HausMenu(expanded, onDismissRequest = { expanded = false }) {
            @Composable
            fun action(description: String, kind: QueueRowAction, perform: () -> Unit) {
                val available = kind in row.availableActions
                HausMenuItem(
                    text = { Text(description) },
                    modifier = Modifier.semantics { contentDescription = description },
                    enabled = available,
                    onClick = {
                        if (available) {
                            expanded = false
                            perform()
                        }
                    },
                )
            }
            action(up, QueueRowAction.MoveUp) { onMove(-1) }
            action(down, QueueRowAction.MoveDown) { onMove(1) }
            action(remove, QueueRowAction.Remove, onRemove)
        }
    }
}

@Composable
private fun PlaybackQueueDragHandle(
    row: QueueRowPresentation,
    upcomingIndex: Int,
    upcomingIds: List<String>,
    rowCenters: MutableMap<String, Float>,
    targetSize: Dp,
    contentDescription: String,
    onDragTarget: (Int) -> Unit,
) {
    val occurrenceId = row.occurrence.id
    var handleCoordinates by remember {
        mutableStateOf<LayoutCoordinates?>(null)
    }
    Text(
        "≡",
        modifier =
            Modifier.size(targetSize)
                .onGloballyPositioned { handleCoordinates = it }
                .pointerInput(occurrenceId, upcomingIds) {
                    var grabOffsetY: Float? = null
                    var dropY: Float? = null
                    detectDragGesturesAfterLongPress(
                        onDragStart = { start ->
                            dropY = null
                            val coordinates = handleCoordinates
                            val rowCenterY = rowCenters[occurrenceId]
                            grabOffsetY =
                                if (coordinates?.isAttached == true &&
                                    rowCenterY != null) {
                                    rowCenterY -
                                        coordinates.localToRoot(start).y
                                } else null
                        },
                        onDragEnd = {
                            dropY?.let { y ->
                                val targetIndex =
                                    queueDragTargetIndex(
                                        y,
                                        rowCenters,
                                        upcomingIds,
                                        occurrenceId,
                                    )
                                if (targetIndex != upcomingIndex)
                                    onDragTarget(targetIndex)
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val coordinates = handleCoordinates
                            val offset = grabOffsetY
                            if (coordinates?.isAttached == true &&
                                offset != null) {
                                dropY =
                                    coordinates.localToRoot(change.position).y +
                                        offset
                            }
                        },
                    )
                }
                .semantics { this.contentDescription = contentDescription },
        color = HausColors.current.textSecondary,
        fontSize = 24.sp,
    )
}

@Composable
private fun PlaybackQueueArtwork(
    track: PlayableTrack,
    artworkLoader: suspend (String) -> ByteArray?,
) {
    LazyArtworkImage(
        trackId = track.id,
        eagerArtworkBytes = track.artworkBytes,
        contentDescription = track.title,
        role = ArtworkImageRole.Thumbnail,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        artworkLoader = artworkLoader,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                track.title.firstOrNull()?.uppercase() ?: "♪",
                color = HausColors.current.textPrimary,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
private fun PlaybackQueueMutationActions(
    row: QueueRowPresentation,
    targetSize: Dp,
    moveUpDescription: String,
    moveDownDescription: String,
    removeDescription: String,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    if (QueueRowAction.Remove !in row.availableActions) return
    IconButton(
        onClick = { onMove(-1) },
        enabled = QueueRowAction.MoveUp in row.availableActions,
        minWidth = targetSize,
        minHeight = targetSize,
        backgroundColor = Color.Transparent,
        modifier =
            Modifier.semantics { contentDescription = moveUpDescription },
    ) {
        HausControlIcon(
            symbol = HausControlSymbol.Up,
            color =
                if (QueueRowAction.MoveUp in row.availableActions)
                    HausColors.current.textPrimary
                else HausColors.current.disabledContent,
        )
    }
    IconButton(
        onClick = { onMove(1) },
        enabled = QueueRowAction.MoveDown in row.availableActions,
        minWidth = targetSize,
        minHeight = targetSize,
        backgroundColor = Color.Transparent,
        modifier =
            Modifier.semantics { contentDescription = moveDownDescription },
    ) {
        HausControlIcon(
            symbol = HausControlSymbol.Down,
            color =
                if (QueueRowAction.MoveDown in row.availableActions)
                    HausColors.current.textPrimary
                else HausColors.current.disabledContent,
        )
    }
    IconButton(
        onClick = onRemove,
        minWidth = targetSize,
        minHeight = targetSize,
        backgroundColor = Color.Transparent,
        modifier =
            Modifier.semantics { contentDescription = removeDescription },
    ) {
        HausControlIcon(HausControlSymbol.Remove, HausColors.current.error)
    }
}
