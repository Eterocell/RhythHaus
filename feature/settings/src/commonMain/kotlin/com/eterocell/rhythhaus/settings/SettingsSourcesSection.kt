package com.eterocell.rhythhaus.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.HausDialog
import com.eterocell.rhythhaus.ui.HausIconButton as IconButton
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.settings.generated.resources.Res
import rhythhaus.feature.settings.generated.resources.add_device_audio
import rhythhaus.feature.settings.generated.resources.device_audio
import rhythhaus.feature.settings.generated.resources.device_audio_add
import rhythhaus.feature.settings.generated.resources.device_audio_settings
import rhythhaus.feature.settings.generated.resources.device_audio_unavailable
import rhythhaus.feature.settings.generated.resources.notification_permission_body
import rhythhaus.feature.settings.generated.resources.notification_permission_request
import rhythhaus.feature.settings.generated.resources.notification_permission_settings
import rhythhaus.feature.settings.generated.resources.notification_permission_title
import rhythhaus.feature.settings.generated.resources.recover_source_format
import rhythhaus.feature.settings.generated.resources.remove_source
import rhythhaus.feature.settings.generated.resources.remove_source_format
import rhythhaus.feature.settings.generated.resources.remove_source_message
import rhythhaus.feature.settings.generated.resources.rescan_source_format
import rhythhaus.feature.settings.generated.resources.source_access_available
import rhythhaus.feature.settings.generated.resources.source_access_lost
import rhythhaus.feature.settings.generated.resources.source_last_scanned
import rhythhaus.feature.settings.generated.resources.source_never_scanned
import rhythhaus.feature.settings.generated.resources.source_scanned_track_count_format
import rhythhaus.feature.settings.generated.resources.source_status_format
import rhythhaus.feature.settings.generated.resources.unnamed_folder
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun ConfiguredSourceRow(
    source: SettingsSourceItem,
    mutationsEnabled: Boolean,
    onRescan: () -> Unit,
    onRecover: () -> Unit,
    onRemove: () -> Unit
) {
    val presentation = source.presentation()
    val displayName =
        if (presentation.displayNameFallbackRequired) {
            stringResource(Res.string.unnamed_folder)
        } else source.displayName
    val access =
        stringResource(
            if (presentation.access == SettingsSourceAccess.Available) {
                Res.string.source_access_available
            } else Res.string.source_access_lost)
    val scan =
        stringResource(
            if (presentation.scan == SettingsSourceScan.HasBeenScanned) {
                Res.string.source_last_scanned
            } else Res.string.source_never_scanned)
    val alpha = if (mutationsEnabled) 1f else .42f
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 72.dp)
            .background(
                HausColors.current.surface.copy(alpha = .54f),
                RoundedCornerShape(16.dp))
            .border(1.dp, HausColors.current.divider, RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        displayName,
                        color = HausColors.current.textPrimary,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                    Text(
                        stringResource(
                            Res.string.source_status_format, access, scan),
                        color = HausColors.current.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2)
                }
            val lostAccess = presentation.access == SettingsSourceAccess.Lost
            IconButton(
                onClick = if (lostAccess) onRecover else onRescan,
                enabled = mutationsEnabled,
                modifier =
                    Modifier.testTag(
                            if (lostAccess) SettingsRecoverPrefix + source.id
                            else SettingsRescanPrefix + source.id)
                        .semantics {
                            if (!mutationsEnabled) disabled()
                        },
                backgroundColor = Color.Transparent,
                minWidth = 44.dp,
                minHeight = 44.dp) {
                    Icon(
                        if (lostAccess) Icons.Default.FolderOpen
                        else Icons.Default.Refresh,
                        stringResource(
                            if (lostAccess) Res.string.recover_source_format
                            else Res.string.rescan_source_format,
                            displayName),
                        tint =
                            HausColors.current.textPrimary.copy(alpha = alpha),
                        modifier = Modifier.size(20.dp))
                }
            IconButton(
                onRemove,
                enabled = mutationsEnabled,
                modifier =
                    Modifier.testTag(SettingsRemovePrefix + source.id)
                        .semantics {
                            if (!mutationsEnabled) disabled()
                        },
                backgroundColor = Color.Transparent,
                minWidth = 44.dp,
                minHeight = 44.dp) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        stringResource(
                            Res.string.remove_source_format, displayName),
                        tint = HausColors.current.error.copy(alpha = alpha),
                        modifier = Modifier.size(20.dp))
                }
        }
}

@Composable
internal fun MediaNotificationRecoveryCard(
    variant: MediaNotificationRecovery,
    onRequestPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val action =
        when (variant) {
            MediaNotificationRecovery.Requestable -> onRequestPermission
            MediaNotificationRecovery.SettingsRequired ->
                onOpenNotificationSettings
        }
    val actionLabel =
        stringResource(
            when (variant) {
                MediaNotificationRecovery.Requestable ->
                    Res.string.notification_permission_request
                MediaNotificationRecovery.SettingsRequired ->
                    Res.string.notification_permission_settings
            })
    Column(
        Modifier.fillMaxWidth()
            .background(
                HausColors.current.surface.copy(alpha = .54f),
                RoundedCornerShape(16.dp))
            .border(1.dp, HausColors.current.divider, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.notification_permission_title),
                color = HausColors.current.textPrimary,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Black)
            Text(
                stringResource(Res.string.notification_permission_body),
                color = HausColors.current.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium)
            Button(
                onClick = action,
                modifier =
                    Modifier.fillMaxWidth()
                        .height(48.dp)
                        .testTag(SettingsNotificationRecoveryTestTag),
                cornerRadius = 16.dp,
                colors =
                    ButtonDefaults.buttonColors(
                        color = HausColors.current.textPrimary,
                        contentColor = HausColors.current.background,
                        disabledColor =
                            HausColors.current.textSecondary.copy(alpha = .28f),
                        disabledContentColor =
                            HausColors.current.textSecondary)) {
                    Text(
                        actionLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold)
                }
        }
}

@Composable
internal fun MediaStoreAudioRecoveryCard(
    variant: MediaStoreAudioRecovery,
    enabled: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onAdd: () -> Unit,
) {
    val action =
        when (variant) {
            MediaStoreAudioRecovery.Add -> onAdd
            MediaStoreAudioRecovery.Requestable -> onRequest
            MediaStoreAudioRecovery.SettingsRequired -> onOpenSettings
        }
    val actionLabel =
        stringResource(
            when (variant) {
                MediaStoreAudioRecovery.Add -> Res.string.device_audio_add
                MediaStoreAudioRecovery.Requestable ->
                    Res.string.add_device_audio
                MediaStoreAudioRecovery.SettingsRequired ->
                    Res.string.device_audio_settings
            })
    Column(
        Modifier.fillMaxWidth()
            .background(
                HausColors.current.surface.copy(alpha = .54f),
                RoundedCornerShape(16.dp))
            .border(1.dp, HausColors.current.divider, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.device_audio),
                color = HausColors.current.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black)
            Text(
                stringResource(Res.string.device_audio_unavailable),
                color = HausColors.current.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium)
            Button(
                onClick = action,
                enabled = enabled,
                modifier =
                    Modifier.fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings-device-audio-action"),
                cornerRadius = 16.dp,
                colors =
                    ButtonDefaults.buttonColors(
                        color = HausColors.current.textPrimary,
                        contentColor = HausColors.current.background)) {
                    Text(
                        actionLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold)
                }
        }
}

@Composable
internal fun RemoveSourceDialog(
    source: SettingsSourceItem,
    labels: SettingsSharedLabels,
    mutationsEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val fullName =
        source.displayName.ifBlank { stringResource(Res.string.unnamed_folder) }
    val visibleName =
        if (fullName.length <= 64) fullName else fullName.take(63) + "…"
    HausDialog(
        title = stringResource(Res.string.remove_source),
        onDismiss = onDismiss,
        dismissLabel = labels.cancel,
        body = {
            Text(
                stringResource(Res.string.remove_source),
                color = HausColors.current.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black)
            Spacer(Modifier.height(12.dp))
            Text(
                visibleName,
                Modifier.semantics { contentDescription = fullName }
                    .testTag("settings-source-removal-name"),
                color = HausColors.current.textPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(
                    Res.string.source_scanned_track_count_format,
                    source.trackCount),
                Modifier.testTag("settings-source-removal-count"),
                color = HausColors.current.error,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.remove_source_message),
                color = HausColors.current.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp)
        },
        actions = {
            Spacer(Modifier.weight(1f))
            Button(
                onDismiss,
                modifier =
                    Modifier.height(44.dp)
                        .testTag(SettingsRemoveDismissTestTag),
                cornerRadius = 12.dp,
                insideMargin =
                    PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        color =
                            HausColors.current.textSecondary.copy(alpha = .15f),
                        contentColor = HausColors.current.textSecondary)) {
                    Text(
                        labels.cancel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium)
                }
            Spacer(Modifier.width(12.dp))
            Button(
                onConfirm,
                enabled = mutationsEnabled,
                modifier =
                    Modifier.height(44.dp)
                        .testTag(SettingsRemoveConfirmTestTag),
                cornerRadius = 12.dp,
                insideMargin =
                    PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        color = HausColors.current.error,
                        contentColor = HausColors.current.onError,
                        disabledColor =
                            HausColors.current.textSecondary.copy(alpha = .28f),
                        disabledContentColor =
                            HausColors.current.textSecondary)) {
                    Text(
                        labels.remove,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium)
                }
        })
}
