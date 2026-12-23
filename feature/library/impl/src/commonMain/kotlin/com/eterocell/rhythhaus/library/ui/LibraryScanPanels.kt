package com.eterocell.rhythhaus.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.library.LibrarySource
import com.eterocell.rhythhaus.library.ScanError
import com.eterocell.rhythhaus.library.ScanSession
import com.eterocell.rhythhaus.library.ScanStatus
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.ui.HausButton as Button
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.library.generated.resources.Res
import rhythhaus.feature.library.generated.resources.hide_scan_report
import rhythhaus.feature.library.generated.resources.latest_completed_scan_format
import rhythhaus.feature.library.generated.resources.remove_missing
import rhythhaus.feature.library.generated.resources.rescan
import rhythhaus.feature.library.generated.resources.retry_scan
import rhythhaus.feature.library.generated.resources.scan_cancelled
import rhythhaus.feature.library.generated.resources.scan_changes_details
import rhythhaus.feature.library.generated.resources.scan_changes_format
import rhythhaus.feature.library.generated.resources.scan_completed
import rhythhaus.feature.library.generated.resources.scan_empty
import rhythhaus.feature.library.generated.resources.scan_partial
import rhythhaus.feature.library.generated.resources.scan_failed
import rhythhaus.feature.library.generated.resources.scan_progress_format
import rhythhaus.feature.library.generated.resources.scan_report_empty
import rhythhaus.feature.library.generated.resources.scan_report_error_format
import rhythhaus.feature.library.generated.resources.scan_summary_format
import rhythhaus.feature.library.generated.resources.scanning
import rhythhaus.feature.library.generated.resources.view_scan_report
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text

/**
 * Renders the active scan progress card with a cancel action.
 *
 * @param foldersVisited the number of folders visited so far.
 * @param filesVisited the number of files visited so far.
 * @param tracksAdded the number of tracks added so far.
 * @param latestItem the most recently processed display item, if any.
 * @param labels Shared-owned localized scan wording.
 * @param onCancel requests cancellation of the active scan.
 */
@Composable
public fun ScanningCard(
    foldersVisited: Int,
    filesVisited: Int,
    tracksAdded: Int,
    latestItem: String?,
    labels: LibrarySharedLabels,
    onCancel: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        cornerRadius = HausShapes.group,
        colors = CardDefaults.defaultColors(color = HausColors.current.surface),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                stringResource(Res.string.scanning),
                style = HausTypography.secondary,
                fontWeight = FontWeight.SemiBold,
                color = HausColors.current.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(
                    Res.string.scan_progress_format,
                    folderCountString(foldersVisited),
                    fileCountString(filesVisited),
                    trackCountString(tracksAdded)),
                style = HausTypography.label,
                color = HausColors.current.textSecondary)
            if (!latestItem.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    latestItem,
                    style = HausTypography.label,
                    color = HausColors.current.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            ScanActionButton(
                labels.cancel,
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * Renders the terminal scan-outcome panel with summary, rescan/retry, report
 * toggle, and remove-missing actions.
 *
 * @param session the terminal scan session to display.
 * @param completedSummarySession the separate completed session whose summary
 *   is retained after a failed or cancelled terminal report.
 * @param completedSummarySource the configured source for the retained
 *   completed session, if it still exists.
 * @param source the source the session scanned, if still configured.
 * @param errors file errors recorded for the displayed scan session.
 * @param reportVisible whether the error report is expanded.
 * @param mutationsEnabled whether scan mutations are currently allowed.
 * @param onToggleReport requests toggling the report expansion.
 * @param onRescanSource requests scanning the source again.
 * @param onRemoveMissingTracks requests removing tracks not seen by the
 *   completed scan.
 */
@Composable
public fun ScanOutcomePanel(
    session: ScanSession,
    completedSummarySession: ScanSession?,
    completedSummarySource: LibrarySource?,
    source: LibrarySource?,
    errors: List<ScanError>,
    reportVisible: Boolean,
    mutationsEnabled: Boolean,
    onToggleReport: () -> Unit,
    onRescanSource: (LibrarySource) -> Unit,
    onRemoveMissingTracks: (LibrarySource, ScanSession) -> Unit,
) {
    val title =
        stringResource(
            when (session.status) {
                ScanStatus.Completed -> when {
                    session.tracksAdded == 0 && session.tracksUpdated == 0 &&
                        (session.changeSummary?.unchangedCount ?: 0) == 0 &&
                        session.filesVisited <= session.filesSkipped -> Res.string.scan_empty
                    session.filesSkipped > 0 || errors.isNotEmpty() -> Res.string.scan_partial
                    else -> Res.string.scan_completed
                }
                ScanStatus.Cancelled -> Res.string.scan_cancelled
                ScanStatus.Failed -> Res.string.scan_failed
                else -> Res.string.scan_completed
            },
        )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title,
            color = HausColors.current.textPrimary,
            style = HausTypography.title,
        )
        Text(
            stringResource(
                Res.string.scan_summary_format,
                session.foldersVisited,
                session.filesVisited,
                session.tracksAdded,
                session.tracksUpdated,
                session.filesSkipped,
            ),
            color = HausColors.current.textSecondary,
            style = HausTypography.label,
        )
        val summarySession =
            if (session.status == ScanStatus.Completed) session
            else completedSummarySession
        summarySession?.changeSummary?.let { summary ->
            if (summarySession.id != session.id) {
                Text(
                    stringResource(
                        Res.string.latest_completed_scan_format,
                        completedSummarySource?.displayName
                            ?: summarySession.sourceId,
                        summarySession.id,
                    ),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.label,
                )
            }
            Text(
                stringResource(
                    Res.string.scan_changes_format,
                    summary.addedCount,
                    summary.modifiedCount,
                    summary.unchangedCount,
                    summary.missingCount,
                ),
                color = HausColors.current.textSecondary,
                style = HausTypography.label,
                modifier = Modifier.semantics { heading() },
            )
            val details =
                summary.addedDetails +
                    summary.modifiedDetails +
                    summary.missingDetails
            if (details.isNotEmpty()) {
                Text(
                    stringResource(Res.string.scan_changes_details),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.label,
                )
                details.take(100).forEach { detail ->
                    Text(
                        detail,
                        color = HausColors.current.textSecondary,
                        style = HausTypography.label,
                    )
                }
            }
        }
        session.terminalMessage?.takeIf(String::isNotBlank)?.let {
            Text(
                it,
                color =
                    if (session.status == ScanStatus.Failed) {
                        HausColors.current.error
                    } else {
                        HausColors.current.textSecondary
                    },
                style = HausTypography.label,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            source?.let {
                ScanActionButton(
                    stringResource(
                        if (session.status == ScanStatus.Completed)
                            Res.string.rescan
                        else Res.string.retry_scan,
                    ),
                    onClick = { onRescanSource(it) },
                    modifier = Modifier.weight(1f),
                    enabled = mutationsEnabled,
                )
            }
            ScanActionButton(
                stringResource(
                    if (reportVisible) Res.string.hide_scan_report
                    else Res.string.view_scan_report,
                ),
                onClick = onToggleReport,
                modifier = Modifier.weight(1f),
            )
        }
        if (session.status == ScanStatus.Completed && source != null) {
            ScanActionButton(
                stringResource(Res.string.remove_missing),
                onClick = { onRemoveMissingTracks(source, session) },
                modifier = Modifier.fillMaxWidth(),
                enabled = mutationsEnabled,
                destructive = true,
            )
        }
        if (reportVisible) {
            if (errors.isEmpty()) {
                Text(
                    stringResource(Res.string.scan_report_empty),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.label,
                )
            }
            errors.forEach { error ->
                Text(
                    stringResource(
                        Res.string.scan_report_error_format,
                        error.displayPath,
                        error.reason,
                    ),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.label,
                )
            }
        }
    }
}

/**
 * Settings-page action button: 48dp tall with the shared control shape. Primary
 * uses the active palette; destructive uses a pulse tint; disabled uses the shared muted
 * state.
 */
@Composable
private fun ScanActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        cornerRadius = HausShapes.control,
        colors =
            ButtonDefaults.buttonColors(
                color =
                    if (destructive) {
                        HausColors.current.errorContainer
                    } else {
                        HausColors.current.primaryAction
                    },
                contentColor =
                    if (destructive) HausColors.current.error
                    else HausColors.current.onPrimaryAction,
                disabledColor =
                    HausColors.current.textSecondary.copy(alpha = 0.28f),
                disabledContentColor = HausColors.current.textSecondary),
    ) {
        Text(
            label,
            style = HausTypography.secondary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
