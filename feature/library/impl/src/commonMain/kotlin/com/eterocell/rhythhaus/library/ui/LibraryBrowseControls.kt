package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.HausMenu
import com.eterocell.rhythhaus.ui.HausMenuItem
import com.eterocell.rhythhaus.ui.hausActionTarget
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.library.generated.resources.Res
import rhythhaus.feature.library.generated.resources.browse_controls_direction_value_format
import rhythhaus.feature.library.generated.resources.browse_controls_filters
import rhythhaus.feature.library.generated.resources.browse_controls_heading
import rhythhaus.feature.library.generated.resources.browse_controls_order
import rhythhaus.feature.library.generated.resources.browse_controls_sort
import rhythhaus.feature.library.generated.resources.browse_controls_sort_value_format
import rhythhaus.feature.library.generated.resources.browse_controls_source
import rhythhaus.feature.library.generated.resources.browse_controls_source_value_format
import rhythhaus.feature.library.generated.resources.browse_filter_all_sources
import rhythhaus.feature.library.generated.resources.browse_filter_artwork
import rhythhaus.feature.library.generated.resources.browse_filter_clear_all
import rhythhaus.feature.library.generated.resources.browse_filter_favorite
import rhythhaus.feature.library.generated.resources.browse_filter_remove_format
import rhythhaus.feature.library.generated.resources.browse_filter_source_unavailable
import rhythhaus.feature.library.generated.resources.browse_mode_albums
import rhythhaus.feature.library.generated.resources.browse_mode_artists
import rhythhaus.feature.library.generated.resources.browse_mode_favorites
import rhythhaus.feature.library.generated.resources.browse_mode_more
import rhythhaus.feature.library.generated.resources.browse_mode_more_views
import rhythhaus.feature.library.generated.resources.browse_mode_recently_added
import rhythhaus.feature.library.generated.resources.browse_mode_recently_played
import rhythhaus.feature.library.generated.resources.browse_mode_songs
import rhythhaus.feature.library.generated.resources.browse_selected_state
import rhythhaus.feature.library.generated.resources.browse_sort_added
import rhythhaus.feature.library.generated.resources.browse_sort_album
import rhythhaus.feature.library.generated.resources.browse_sort_artist
import rhythhaus.feature.library.generated.resources.browse_sort_ascending
import rhythhaus.feature.library.generated.resources.browse_sort_descending
import rhythhaus.feature.library.generated.resources.browse_sort_favorite
import rhythhaus.feature.library.generated.resources.browse_sort_modified
import rhythhaus.feature.library.generated.resources.browse_sort_play_count
import rhythhaus.feature.library.generated.resources.browse_sort_title
import rhythhaus.feature.library.generated.resources.browse_source_format
import rhythhaus.feature.library.generated.resources.browse_unselected_state
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text

private val compactPrimaryBrowseModes =
    listOf(BrowseMode.Songs, BrowseMode.Albums, BrowseMode.Artists)

private val compactSecondaryBrowseModes =
    listOf(
        BrowseMode.Favorites,
        BrowseMode.RecentlyPlayed,
        BrowseMode.RecentlyAdded,
    )

@Composable
internal fun BrowseModePicker(
    browseMode: BrowseMode,
    compact: Boolean,
    onModeChange: (BrowseMode) -> Unit,
) {
    if (compact) {
        var moreExpanded by remember { mutableStateOf(false) }
        androidx.compose.foundation.layout.FlowRow(
            maxItemsInEachRow = if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.3f) 2 else 4,
            verticalArrangement = Arrangement.spacedBy(HausSpacing.xs),
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(HausSpacing.xs),
        ) {
            compactPrimaryBrowseModes.forEach { mode ->
                BrowseModeButton(
                    mode = mode,
                    isSelected = browseMode == mode,
                    compact = true,
                    modifier = Modifier.weight(1f),
                    onModeChange = onModeChange,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                val selectedMode = browseMode in compactSecondaryBrowseModes
                val moreLabel =
                    if (selectedMode)
                        stringResource(browseMode.displayLabelResource())
                    else stringResource(Res.string.browse_mode_more)
                val moreViewsDescription =
                    stringResource(Res.string.browse_mode_more_views)
                Button(
                    onClick = { moreExpanded = true },
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("library-secondary-browse-menu")
                            .semantics {
                                contentDescription = moreViewsDescription
                                selected = selectedMode
                                if (selectedMode) {
                                    stateDescription = moreLabel
                                }
                            },
                    cornerRadius = HausShapes.control,
                    insideMargin =
                        PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    colors =
                        if (selectedMode) {
                            ButtonDefaults.buttonColors(
                                color = HausColors.current.primaryAction,
                                contentColor = HausColors.current.onPrimaryAction,
                            )
                        } else {
                            ButtonDefaults.buttonColors(
                                color = HausColors.current.surface,
                                contentColor = HausColors.current.textPrimary,
                            )
                        },
                ) {
                    Text(
                        text = moreLabel,
                        style = HausTypography.label,
                        fontWeight =
                            if (selectedMode) FontWeight.SemiBold
                            else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HausMenu(
                    expanded = moreExpanded,
                    onDismissRequest = { moreExpanded = false },
                ) {
                    compactSecondaryBrowseModes.forEach { mode ->
                        val label = stringResource(mode.displayLabelResource())
                        val stateDescription =
                            stringResource(
                                if (browseMode == mode)
                                    Res.string.browse_selected_state
                                else Res.string.browse_unselected_state,
                            )
                        HausMenuItem(
                            text = {
                                Text(
                                    label,
                                    color = HausColors.current.textPrimary)
                            },
                            onClick = {
                                moreExpanded = false
                                onModeChange(mode)
                            },
                            modifier =
                                Modifier.heightIn(min = 48.dp).semantics {
                                    contentDescription = label
                                    selected = browseMode == mode
                                    this.stateDescription = stateDescription
                                },
                        )
                    }
                }
            }
        }
    } else {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("library-browse-mode-row"),
            horizontalArrangement = Arrangement.spacedBy(HausSpacing.xs),
        ) {
            BrowseMode.entries.forEach { mode ->
                BrowseModeButton(
                    mode = mode,
                    isSelected = browseMode == mode,
                    compact = false,
                    modifier = Modifier.widthIn(min = 176.dp),
                    onModeChange = onModeChange,
                )
            }
        }
    }
}

/**
 * Renders the ephemeral Home sorting and filtering controls.
 *
 * Compact menus group sort with direction and filters with source. Active
 * filters scroll independently of the menu anchors.
 */
@Composable
internal fun LibraryBrowseControls(
    showHeading: Boolean = true,
    query: LibraryBrowseQuery,
    browseMode: BrowseMode,
    sourceOptions: List<LibraryBrowseSourceOption>,
    onSortChange: (LibrarySort) -> Unit,
    onSortDirectionChange: (LibrarySortDirection) -> Unit,
    onFavoriteOnlyChange: (Boolean) -> Unit,
    onArtworkOnlyChange: (Boolean) -> Unit,
    onSourceIdChange: (String?) -> Unit,
) {
    val sortIsActive =
        query.sortExplicit ||
            browseMode != BrowseMode.RecentlyPlayed &&
                browseMode != BrowseMode.RecentlyAdded
    var sortExpanded by remember { mutableStateOf(false) }
    var directionExpanded by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var sourceExpanded by remember { mutableStateOf(false) }
    val sortLabel =
        if (sortIsActive) stringResource(query.sort.labelResource())
        else stringResource(Res.string.browse_controls_sort)
    val directionLabel =
        if (sortIsActive) stringResource(query.direction.labelResource())
        else stringResource(Res.string.browse_controls_order)
    val sourceLabel =
        if (query.sourceId == null) {
            stringResource(Res.string.browse_filter_all_sources)
        } else {
            sourceOptions.firstOrNull { it.id == query.sourceId }?.displayName
                ?: stringResource(Res.string.browse_filter_source_unavailable)
        }
    val activeFilterCount =
        (if (query.favoriteOnly) 1 else 0) +
            (if (query.artworkOnly) 1 else 0) +
            (if (query.sourceId != null) 1 else 0)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(HausSpacing.xs),
    ) {
        if (showHeading) {
            Text(
                text = stringResource(Res.string.browse_controls_heading),
                color = HausColors.current.textPrimary,
                style = HausTypography.section,
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth.value < WIDE_LIBRARY_BREAKPOINT_DP
            val directions: @Composable ColumnScope.() -> Unit = {
                LibrarySortDirection.entries.forEach { direction ->
                    val itemLabel = stringResource(direction.labelResource())
                    BrowseControlMenuItem(
                        label = itemLabel,
                        selected = sortIsActive && query.direction == direction,
                        testTag =
                            "browse-direction-${direction.name.lowercase()}",
                        onClick = {
                            directionExpanded = false
                            sortExpanded = false
                            onSortDirectionChange(direction)
                        },
                    )
                }
            }
            val sources: @Composable ColumnScope.() -> Unit = {
                val allSourcesLabel =
                    stringResource(Res.string.browse_filter_all_sources)
                BrowseControlMenuItem(
                    label = allSourcesLabel,
                    selected = query.sourceId == null,
                    testTag = "browse-source-all",
                    onClick = {
                        sourceExpanded = false
                        filtersExpanded = false
                        onSourceIdChange(null)
                    },
                )
                sourceOptions.forEach { sourceOption ->
                    val sourceDescription =
                        stringResource(
                            Res.string.browse_source_format,
                            sourceOption.displayName,
                        )
                    BrowseControlMenuItem(
                        label = sourceOption.displayName,
                        contentDescription = sourceDescription,
                        selected = query.sourceId == sourceOption.id,
                        testTag = "browse-source-${sourceOption.id}",
                        onClick = {
                            sourceExpanded = false
                        filtersExpanded = false
                            onSourceIdChange(sourceOption.id)
                        },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HausSpacing.xs),
            ) {
                BrowseControlMenuButton(
                    label =
                        if (sortIsActive)
                            stringResource(
                                Res.string.browse_controls_sort_value_format,
                                sortLabel,
                            )
                        else sortLabel,
                    contentDescription =
                        stringResource(
                            Res.string.browse_controls_sort_value_format,
                            sortLabel,
                        ),
                    testTag = "browse-controls-sort",
                    expanded = sortExpanded,
                    onExpandedChange = { sortExpanded = it },
                    modifier = Modifier.weight(1f),
                ) {
                    LibrarySort.entries.forEach { sort ->
                        val itemLabel = stringResource(sort.labelResource())
                        BrowseControlMenuItem(
                            label = itemLabel,
                            selected = sortIsActive && query.sort == sort,
                            testTag = "browse-sort-${sort.name.lowercase()}",
                            onClick = {
                                sortExpanded = false
                                onSortChange(sort)
                            },
                        )
                    }
                    if (compact) directions()
                }
                if (!compact) BrowseControlMenuButton(
                    label = directionLabel,
                    contentDescription =
                        stringResource(
                            Res.string.browse_controls_direction_value_format,
                            directionLabel,
                        ),
                    testTag = "browse-controls-direction",
                    expanded = directionExpanded,
                    onExpandedChange = { directionExpanded = it },
                    modifier = Modifier.weight(1f),
                    content = directions,
                )
                BrowseControlMenuButton(
                    label = stringResource(Res.string.browse_controls_filters),
                    contentDescription =
                        stringResource(Res.string.browse_controls_filters),
                    testTag = "browse-controls-filters",
                    expanded = filtersExpanded,
                    onExpandedChange = { filtersExpanded = it },
                    modifier = Modifier.weight(1f),
                ) {
                    BrowseControlToggleItem(
                        label = stringResource(Res.string.browse_filter_favorite),
                        checked = query.favoriteOnly,
                        testTag = "browse-filter-favorite",
                        onClick = { onFavoriteOnlyChange(!query.favoriteOnly) },
                    )
                    BrowseControlToggleItem(
                        label = stringResource(Res.string.browse_filter_artwork),
                        checked = query.artworkOnly,
                        testTag = "browse-filter-artwork",
                        onClick = { onArtworkOnlyChange(!query.artworkOnly) },
                    )
                    if (compact) sources()
                }
                if (!compact) BrowseControlMenuButton(
                    label = stringResource(Res.string.browse_controls_source),
                    contentDescription =
                        stringResource(
                            Res.string.browse_controls_source_value_format,
                            sourceLabel,
                        ),
                    testTag = "browse-controls-source",
                    expanded = sourceExpanded,
                    onExpandedChange = { sourceExpanded = it },
                    modifier = Modifier.weight(1f),
                    content = sources,
                )
            }
        }
        if (activeFilterCount > 0) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(HausSpacing.xs),
            ) {
                if (query.favoriteOnly) {
                    ActiveBrowseFilter(
                        label =
                            stringResource(Res.string.browse_filter_favorite),
                        testTag = "browse-filter-remove-favorite",
                        onRemove = { onFavoriteOnlyChange(false) },
                    )
                }
                if (query.artworkOnly) {
                    ActiveBrowseFilter(
                        label =
                            stringResource(Res.string.browse_filter_artwork),
                        testTag = "browse-filter-remove-artwork",
                        onRemove = { onArtworkOnlyChange(false) },
                    )
                }
                if (query.sourceId != null) {
                    ActiveBrowseFilter(
                        label = sourceLabel,
                        testTag = "browse-filter-remove-source",
                        onRemove = { onSourceIdChange(null) },
                    )
                }
            }
            Button(
                onClick = {
                    onFavoriteOnlyChange(false)
                    onArtworkOnlyChange(false)
                    onSourceIdChange(null)
                },
                modifier =
                    Modifier.heightIn(min = 48.dp)
                        .testTag("browse-filter-clear-all"),
                cornerRadius = HausShapes.control,
                insideMargin = PaddingValues(horizontal = HausSpacing.md),
                colors =
                    ButtonDefaults.buttonColors(
                        color = HausColors.current.surface,
                        contentColor = HausColors.current.textPrimary,
                    ),
            ) {
                Text(
                    text = stringResource(Res.string.browse_filter_clear_all),
                    style = HausTypography.label,
                )
            }
        }
    }
}

@Composable
private fun BrowseControlMenuButton(
    label: String,
    contentDescription: String = label,
    testTag: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier) {
        Button(
            onClick = { onExpandedChange(!expanded) },
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = hausActionTarget)
                    .testTag(testTag)
                    .semantics { this.contentDescription = contentDescription },
            cornerRadius = HausShapes.control,
            insideMargin = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            colors =
                ButtonDefaults.buttonColors(
                    color = HausColors.current.surface,
                    contentColor = HausColors.current.textPrimary,
                ),
        ) {
            Text(
                text = label,
                style = HausTypography.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HausMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            content = content,
        )
    }
}

@Composable
private fun BrowseControlMenuItem(
    label: String,
    selected: Boolean,
    testTag: String,
    contentDescription: String = label,
    onClick: () -> Unit,
) {
    val stateDescription =
        stringResource(
            if (selected) Res.string.browse_selected_state
            else Res.string.browse_unselected_state,
        )
    HausMenuItem(
        text = {
            Text(
                text = label,
                color = HausColors.current.textPrimary,
                style = HausTypography.secondary,
                maxLines = 2,
            )
        },
        onClick = onClick,
        modifier =
            Modifier.heightIn(min = 48.dp).testTag(testTag).semantics {
                this.contentDescription = contentDescription
                this.selected = selected
                this.stateDescription = stateDescription
            },
    )
}

@Composable
private fun BrowseControlToggleItem(
    label: String,
    checked: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val stateDescription =
        stringResource(
            if (checked) Res.string.browse_selected_state
            else Res.string.browse_unselected_state,
        )
    HausMenuItem(
        text = {
            Text(
                text = label,
                color = HausColors.current.textPrimary,
                style = HausTypography.secondary,
            )
        },
        onClick = onClick,
        modifier =
            Modifier.heightIn(min = 48.dp).testTag(testTag).semantics {
                contentDescription = label
                toggleableState =
                    if (checked) ToggleableState.On else ToggleableState.Off
                this.stateDescription = stateDescription
            },
    )
}

@Composable
private fun ActiveBrowseFilter(
    label: String,
    testTag: String,
    onRemove: () -> Unit,
) {
    val removeDescription =
        stringResource(Res.string.browse_filter_remove_format, label)
    Button(
        onClick = onRemove,
        modifier =
            Modifier.heightIn(min = 48.dp).testTag(testTag).semantics {
                contentDescription = removeDescription
            },
        cornerRadius = HausShapes.control,
        insideMargin = PaddingValues(horizontal = HausSpacing.md),
        colors =
            ButtonDefaults.buttonColors(
                color = HausColors.current.surface,
                contentColor = HausColors.current.textPrimary,
            ),
    ) {
        Text("$label ×", style = HausTypography.label, maxLines = 1)
    }
}

internal fun LibrarySort.labelResource() =
    when (this) {
        LibrarySort.Title -> Res.string.browse_sort_title
        LibrarySort.Artist -> Res.string.browse_sort_artist
        LibrarySort.Album -> Res.string.browse_sort_album
        LibrarySort.Added -> Res.string.browse_sort_added
        LibrarySort.Modified -> Res.string.browse_sort_modified
        LibrarySort.PlayCount -> Res.string.browse_sort_play_count
        LibrarySort.Favorite -> Res.string.browse_sort_favorite
    }

internal fun LibrarySortDirection.labelResource() =
    when (this) {
        LibrarySortDirection.Ascending -> Res.string.browse_sort_ascending
        LibrarySortDirection.Descending -> Res.string.browse_sort_descending
    }

@Composable
private fun BrowseModeButton(
    mode: BrowseMode,
    isSelected: Boolean,
    compact: Boolean,
    modifier: Modifier,
    onModeChange: (BrowseMode) -> Unit,
) {
    val label = stringResource(mode.displayLabelResource())
    val taggedModifier =
        if (mode == BrowseMode.Songs)
            modifier.testTag("rhythhaus-library-songs")
        else modifier
    Button(
        onClick = { onModeChange(mode) },
        modifier =
            taggedModifier.heightIn(min = 48.dp).semantics {
                contentDescription = label
                selected = isSelected
            },
        cornerRadius = HausShapes.control,
        insideMargin =
            PaddingValues(
                horizontal = if (compact) 0.dp else 12.dp,
                vertical = 10.dp,
            ),
        colors =
            if (isSelected) {
                ButtonDefaults.buttonColors(
                    color = HausColors.current.primaryAction,
                    contentColor = HausColors.current.onPrimaryAction,
                )
            } else {
                ButtonDefaults.buttonColors(
                    color = HausColors.current.surface,
                    contentColor = HausColors.current.textPrimary,
                )
            },
    ) {
        Text(
            label,
            style = HausTypography.label,
            fontWeight =
                if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun BrowseMode.displayLabelResource() =
    when (this) {
        BrowseMode.Albums -> Res.string.browse_mode_albums
        BrowseMode.Artists -> Res.string.browse_mode_artists
        BrowseMode.Songs -> Res.string.browse_mode_songs
        BrowseMode.Favorites -> Res.string.browse_mode_favorites
        BrowseMode.RecentlyPlayed -> Res.string.browse_mode_recently_played
        BrowseMode.RecentlyAdded -> Res.string.browse_mode_recently_added
    }
