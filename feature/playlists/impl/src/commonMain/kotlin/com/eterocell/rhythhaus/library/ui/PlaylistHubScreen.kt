package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import com.eterocell.rhythhaus.ui.HausStatus
import com.eterocell.rhythhaus.ui.HausStatusKind
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.library.LibraryTrack
import com.eterocell.rhythhaus.library.PlaylistSummary
import com.eterocell.rhythhaus.library.SmartPlaylistRule
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.ArtworkImageRole
import com.eterocell.rhythhaus.ui.FeatureDismissal
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.hausClickable
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.playlists.generated.resources.*
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text

/** Renders the feature-owned playlist hub while Shared controls navigation. */
@Composable
public fun PlaylistHubScreen(
    state: PlaylistState,
    destination: PlaylistFeatureDestination,
    appearanceSource: PlaylistFeatureAppearanceSource,
    dismissalPublisher: PlaylistFeatureDismissalPublisher,
    loadingLabel: String,
    loadFailedLabel: String,
    retryLabel: String,
    mutationFailedLabel: String,
    onOpenPlaylist: (String) -> Unit,
    onCreate: (String, (PlaylistStateAction) -> Unit) -> Unit,
    libraryTracks: List<LibraryTrack>,
    onOpenSmartPlaylist: (String) -> Unit,
    onCreateSmartPlaylist:
        (String, SmartPlaylistRule, (PlaylistStateAction) -> Unit) -> Unit,
    onRetry: () -> Unit,
    documentActions: @Composable () -> Unit,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
) {
    var createDraft by remember { mutableStateOf<PlaylistNameDraft?>(null) }
    var createTypeAppearance by remember {
        mutableStateOf<PlaylistDismissalAppearance?>(null)
    }
    var smartDraft by remember { mutableStateOf<SmartDraft?>(null) }
    var createOutcome by remember { mutableStateOf<PlaylistStateAction?>(null) }
    var createPending by remember {
        mutableStateOf<PlaylistDismissalAppearance?>(null)
    }
    val routePresentation = playlistRoutePresentation(state)
    PlaylistScreenFrame {
        if (state.isLoading && !state.hasConfirmedSnapshot) {
            item(key = "loading") {
                HausStatus(loadingLabel, HausStatusKind.Loading)
            }
        } else if (state.readErrorMessage != null &&
            !state.hasConfirmedSnapshot) {
            item(key = "read-error") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HausStatus(loadFailedLabel, HausStatusKind.Failure)
                    CompactAction(
                        retryLabel, Modifier.fillMaxWidth(), onClick = onRetry)
                }
            }
        } else {
            item(key = "create") {
                Button(
                    onClick = {
                        createTypeAppearance =
                            appearanceSource.next("create-type")
                    },
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("playlist-hub-create"),
                    cornerRadius = HausShapes.control,
                    colors =
                        ButtonDefaults.buttonColors(
                            HausColors.current.primaryAction,
                            HausColors.current.onPrimaryAction),
                ) {
                    Text(
                        stringResource(Res.string.playlist_create),
                        style = HausTypography.title)
                }
            }
            item(key = "static-heading") {
                Text(stringResource(Res.string.playlist_static_section), Modifier.padding(top = HausSpacing.sm).semantics { heading() },
                style = HausTypography.section, color = HausColors.current.textPrimary)
            }
            if (state.confirmedSnapshot.playlists.isEmpty()) {
                item(key = "static-empty") {
                    EmptyPlaylistMessage(
                        stringResource(Res.string.playlist_empty_saved))
                }
            } else {
                items(
                    state.confirmedSnapshot.playlists,
                    key = PlaylistSummary::id) { playlist ->
                        PlaylistHubRow(
                            playlist = playlist,
                            entryCount =
                                state.confirmedSnapshot
                                    .entries(playlist.id)
                                    .size,
                            onClick = { onOpenPlaylist(playlist.id) },
                        )
                    }
            }
            item(key = "smart-heading") {
                Text(stringResource(Res.string.smart_rules), Modifier.padding(top = HausSpacing.sm).semantics { heading() },
                style = HausTypography.section, color = HausColors.current.textPrimary)
            }
            if (state.confirmedSnapshot.smartPlaylists.isEmpty()) {
                item(key = "smart-empty") {
                    EmptyPlaylistMessage(
                        stringResource(Res.string.smart_hub_empty))
                }
            } else {
                items(
                    state.confirmedSnapshot.smartPlaylists,
                    key = { "smart-${it.id}" }) { smart ->
                        CompactAction(
                            smart.name, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                onOpenSmartPlaylist(smart.id)
                            }
                    }
            }
        }
        item(key = "document-actions") {
            documentActions()
        }
        if (routePresentation.notice ==
            PlaylistRoutePresentationNotice.ReadFailed &&
            state.hasConfirmedSnapshot) {
            item(key = "retained-read-error") {
                ReadFailureNotice(onRetry)
            }
        }
        item(key = "notice") { PlaylistNotice(state, mutationFailedLabel) }
        item(key = "spacer") {
            Spacer(Modifier.height(bottomContentPadding))
        }
    }
    val createAppearance = createDraft?.let {
        rememberFeatureAppearance("create", appearanceSource)
    }
    val currentCreateTypeAppearance = createTypeAppearance
    val smartAppearance = smartDraft?.appearance
    PublishFeatureDismissal(
        destination = destination,
        publisher = dismissalPublisher,
        dismissal =
            smartDraft?.let {
                FeatureDismissal.Modal(
                    destination, checkNotNull(smartAppearance))
            }
                ?: createDraft?.let {
                    FeatureDismissal.Modal(
                        destination, checkNotNull(createAppearance))
                }
                ?: currentCreateTypeAppearance?.let {
                    FeatureDismissal.Modal(destination, it)
                },
    ) { dismissal ->
        when (dismissal.appearance) {
            smartAppearance -> smartDraft = null
            createAppearance -> {
                createDraft = null
                createOutcome = null
                createPending = null
            }
            currentCreateTypeAppearance -> createTypeAppearance = null
            else -> Unit
        }
    }
    currentCreateTypeAppearance?.let { appearance ->
        PlaylistCreateTypeDialog(
            onStatic = {
                if (createTypeAppearance == appearance) {
                    createTypeAppearance = null
                    createDraft = PlaylistNameDraft()
                    createPending = null
                }
            },
            onSmart = {
                if (createTypeAppearance == appearance) {
                    createTypeAppearance = null
                    smartDraft =
                        SmartDraft(appearanceSource.next("smart-create"))
                }
            },
            onDismiss = {
                if (createTypeAppearance == appearance)
                    createTypeAppearance = null
            },
        )
    }
    smartDraft?.let { current ->
        SmartRuleDialog(
            current,
            libraryTracks,
            state.confirmedSnapshot,
            stringResource(Res.string.smart_create),
            { next ->
                if (smartDraft?.appearance == current.appearance &&
                    smartDraft?.pending == false)
                    smartDraft = next
            },
            {
                if (smartDraft?.appearance == current.appearance)
                    smartDraft = null
            },
            {
                if (smartDraft?.appearance == current.appearance &&
                    smartDraft?.pending == false) {
                    if (!validSmartDraft(
                        current, state.confirmedSnapshot, libraryTracks))
                        smartDraft = current.copy(failed = true)
                    else {
                        smartDraft = current.copy(pending = true)
                        onCreateSmartPlaylist(
                            current.name.trim(), current.rule) { outcome ->
                                if (smartDraft?.appearance ==
                                    current.appearance)
                                    smartDraft =
                                        if (outcome
                                            is
                                            PlaylistStateAction.SnapshotConfirmed)
                                            null
                                        else current.copy(failed = true)
                            }
                    }
                }
            })
    }
    createDraft?.let { draft ->
        val modalPresentation =
            playlistNameModalPresentation(draft, createOutcome)
        val isPending = createPending == createAppearance
        PlaylistNameDialog(
            title = stringResource(Res.string.playlist_create),
            draft = draft,
            notice = modalPresentation.notice,
            isPending = isPending,
            onDraftChange = {
                if (!isPending) {
                    createDraft = PlaylistNameDraft(it)
                    createOutcome = null
                }
            },
            onDismiss = {
                createDraft = null
                createOutcome = null
                createPending = null
            },
            onConfirm = {
                if (createPending == null) {
                    val name = draft.confirmedName()
                    if (name == null) {
                        createDraft = draft.mutationFailed()
                    } else {
                        val appearance = createAppearance
                        if (appearance != null) {
                            createPending = appearance
                            onCreate(name) { outcome ->
                                if (createPending == appearance) {
                                    createPending = null
                                    createOutcome = outcome
                                    if (playlistMutationDecision(
                                        PlaylistMutationWorkflow.Create,
                                        outcome) ==
                                        PlaylistMutationDecision.CloseModal) {
                                        createDraft = null
                                    }
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun playlistTrackTotal(count: Int): String =
    org.jetbrains.compose.resources.pluralStringResource(Res.plurals.playlist_track_total, count, count)

@Composable
internal fun PlaylistRowArtwork(
    trackId: String,
    title: String,
    artworkBytes: ByteArray?,
    artworkLoader: suspend (String) -> ByteArray?,
) {
    PlaylistLazyArtworkImage(
        trackId = trackId,
        eagerArtworkBytes = artworkBytes,
        contentDescription = title,
        role = ArtworkImageRole.Thumbnail,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        artworkLoader = artworkLoader,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                title.firstOrNull()?.uppercase() ?: "♪",
                color = HausColors.current.textPrimary,
                style = HausTypography.title)
        }
    }
}

@Composable
internal fun PlaylistHubRow(
    playlist: PlaylistSummary,
    entryCount: Int,
    onClick: () -> Unit
) {
    val label =
        org.jetbrains.compose.resources.pluralStringResource(
            Res.plurals.playlist_row_accessibility_format,
            entryCount,
            playlist.name,
            entryCount)
    Card(
        modifier =
            Modifier.clip(RoundedCornerShape(HausShapes.group))
                .fillMaxWidth()
                .hausClickable(onClick)
                .semantics { contentDescription = label },
        cornerRadius = HausShapes.group,
        colors = CardDefaults.defaultColors(HausColors.current.surface)) {
            Row(
                Modifier.padding(HausSpacing.lg),
                verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            playlist.name,
                            color = HausColors.current.textPrimary,
                            style = HausTypography.title)
                        Text(
                            playlistTrackTotal(entryCount),
                            color = HausColors.current.textSecondary,
                            style = HausTypography.label)
                    }
                    Text(
                        "›",
                        color = HausColors.current.primaryAction,
                        style = HausTypography.compactTitle)
                }
        }
}
