package com.eterocell.rhythhaus.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eterocell.rhythhaus.CrossfadeDuration
import com.eterocell.rhythhaus.GaplessPlaybackMode
import com.eterocell.rhythhaus.ReplayGainMode
import com.eterocell.rhythhaus.preferences.AutomaticResumePolicy
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.ui.hausFocusIndicator
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.settings.generated.resources.Res
import rhythhaus.feature.settings.generated.resources.automatic_resume_error
import rhythhaus.feature.settings.generated.resources.automatic_resume_explanation
import rhythhaus.feature.settings.generated.resources.automatic_resume_follow
import rhythhaus.feature.settings.generated.resources.automatic_resume_never
import rhythhaus.feature.settings.generated.resources.automatic_resume_saving
import rhythhaus.feature.settings.generated.resources.automatic_resume_title
import rhythhaus.feature.settings.generated.resources.crossfade_3_seconds
import rhythhaus.feature.settings.generated.resources.crossfade_5_seconds
import rhythhaus.feature.settings.generated.resources.crossfade_8_seconds
import rhythhaus.feature.settings.generated.resources.crossfade_error
import rhythhaus.feature.settings.generated.resources.crossfade_explanation
import rhythhaus.feature.settings.generated.resources.crossfade_off
import rhythhaus.feature.settings.generated.resources.crossfade_saving
import rhythhaus.feature.settings.generated.resources.crossfade_title
import rhythhaus.feature.settings.generated.resources.gapless_error
import rhythhaus.feature.settings.generated.resources.gapless_explanation
import rhythhaus.feature.settings.generated.resources.gapless_off
import rhythhaus.feature.settings.generated.resources.gapless_on
import rhythhaus.feature.settings.generated.resources.gapless_saving
import rhythhaus.feature.settings.generated.resources.gapless_title
import rhythhaus.feature.settings.generated.resources.replaygain_album
import rhythhaus.feature.settings.generated.resources.replaygain_error
import rhythhaus.feature.settings.generated.resources.replaygain_explanation
import rhythhaus.feature.settings.generated.resources.replaygain_off
import rhythhaus.feature.settings.generated.resources.replaygain_saving
import rhythhaus.feature.settings.generated.resources.replaygain_title
import rhythhaus.feature.settings.generated.resources.replaygain_track
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun ReplayGainPreference(
    current: ReplayGainMode,
    busy: Boolean,
    modalVisible: Boolean,
    saveFailed: Boolean,
    onSelected: (ReplayGainMode) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .background(
                HausColors.current.surface.copy(alpha = .54f),
                RoundedCornerShape(16.dp))
            .border(1.dp, HausColors.current.divider, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.replaygain_title),
                modifier = Modifier.semantics { heading() },
                color = HausColors.current.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black)
            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReplayGainMode.entries.forEach { mode ->
                        val label = mode.label()
                        val isSelected = mode == current
                        val interaction =
                            if (busy || modalVisible) {
                                Modifier.clearAndSetSemantics {
                                    contentDescription = label
                                    selected = isSelected
                                    role = Role.RadioButton
                                    disabled()
                                }
                            } else {
                                Modifier.selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { onSelected(mode) })
                            }
                        Row(
                            Modifier.weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected)
                                        HausColors.current.textPrimary
                                    else HausColors.current.background)
                                .hausFocusIndicator(
                                    color =
                                        if (isSelected)
                                            HausColors.current.background
                                        else HausColors.current.focus,
                                    shape = RoundedCornerShape(12.dp),
                                    outerColor =
                                        if (isSelected)
                                            HausColors.current.essentialBoundary
                                        else null,
                                )
                                .testTag(mode.testTag())
                                .then(interaction)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement =
                                Arrangement.spacedBy(6.dp)) {
                                val color =
                                    (if (isSelected)
                                            HausColors.current.background
                                        else HausColors.current.textPrimary)
                                        .copy(
                                            alpha =
                                                if (busy || modalVisible) .5f
                                                else 1f)
                                Icon(
                                    if (isSelected)
                                        Icons.Default.RadioButtonChecked
                                    else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = color)
                                Text(
                                    label,
                                    color = color,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold)
                            }
                    }
                }
            Text(
                stringResource(Res.string.replaygain_explanation),
                modifier =
                    Modifier.testTag(SettingsReplayGainExplanationTestTag),
                color = HausColors.current.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp)
            if (busy) {
                Text(
                    stringResource(Res.string.replaygain_saving),
                    modifier =
                        Modifier.testTag(SettingsReplayGainSavingTestTag)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    color = HausColors.current.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp)
            }
            if (saveFailed) {
                val message = stringResource(Res.string.replaygain_error)
                Text(
                    message,
                    modifier =
                        Modifier.testTag(SettingsReplayGainErrorTestTag)
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                                error(message)
                            },
                    color = HausColors.current.error,
                    fontSize = 12.sp,
                    lineHeight = 17.sp)
            }
        }
}

@Composable
private fun ReplayGainMode.label(): String =
    stringResource(
        when (this) {
            ReplayGainMode.Off -> Res.string.replaygain_off
            ReplayGainMode.Track -> Res.string.replaygain_track
            ReplayGainMode.Album -> Res.string.replaygain_album
        })

private fun ReplayGainMode.testTag(): String =
    when (this) {
        ReplayGainMode.Off -> "settings-replaygain-off"
        ReplayGainMode.Track -> "settings-replaygain-track"
        ReplayGainMode.Album -> "settings-replaygain-album"
    }

@Composable
internal fun CrossfadePreference(
    current: CrossfadeDuration,
    busy: Boolean,
    modalVisible: Boolean,
    saveFailed: Boolean,
    onSelected: (CrossfadeDuration) -> Unit,
) {
    val interactionEnabled = !busy && !modalVisible
    Column(
        Modifier.fillMaxWidth()
            .background(
                HausColors.current.surface.copy(alpha = .54f),
                RoundedCornerShape(16.dp))
            .border(1.dp, HausColors.current.divider, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.crossfade_title),
                modifier = Modifier.semantics { heading() },
                color = HausColors.current.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black)
            Column(
                Modifier.fillMaxWidth().selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Row-per-chunk instead of a hard-coded 2x2 grid: adding a
                    // duration must not index past the enum.
                    CrossfadeDuration.entries.chunked(2).forEach { rowDurations
                        ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)) {
                                for (duration in rowDurations) {
                                    val label = duration.label()
                                    val isSelected = duration == current
                                    val interaction =
                                        if (interactionEnabled) {
                                            Modifier.selectable(
                                                selected = isSelected,
                                                role = Role.RadioButton,
                                                onClick = {
                                                    onSelected(duration)
                                                })
                                        } else {
                                            Modifier.clearAndSetSemantics {
                                                contentDescription = label
                                                selected = isSelected
                                                role = Role.RadioButton
                                                disabled()
                                            }
                                        }
                                    Row(
                                        Modifier.weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected)
                                                    HausColors.current
                                                        .textPrimary
                                                else
                                                    HausColors.current
                                                        .background)
                                            .hausFocusIndicator(
                                                color =
                                                    if (isSelected)
                                                        HausColors.current
                                                            .background
                                                    else
                                                        HausColors.current
                                                            .focus,
                                                shape =
                                                    RoundedCornerShape(12.dp),
                                                outerColor =
                                                    if (isSelected)
                                                        HausColors.current
                                                            .essentialBoundary
                                                    else null,
                                            )
                                            .testTag(duration.testTag())
                                            .then(interaction)
                                            .padding(
                                                horizontal = 8.dp,
                                                vertical = 10.dp),
                                        verticalAlignment =
                                            Alignment.CenterVertically,
                                        horizontalArrangement =
                                            Arrangement.spacedBy(6.dp)) {
                                            val color =
                                                (if (isSelected)
                                                        HausColors.current
                                                            .background
                                                    else
                                                        HausColors.current
                                                            .textPrimary)
                                                    .copy(
                                                        alpha =
                                                            if (interactionEnabled)
                                                                1f
                                                            else .5f)
                                            Icon(
                                                if (isSelected)
                                                    Icons.Default
                                                        .RadioButtonChecked
                                                else
                                                    Icons.Default
                                                        .RadioButtonUnchecked,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = color)
                                            Text(
                                                label,
                                                color = color,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold)
                                        }
                                }
                            }
                    }
                }
            Text(
                stringResource(Res.string.crossfade_explanation),
                modifier =
                    Modifier.testTag(SettingsCrossfadeExplanationTestTag),
                color = HausColors.current.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp)
            if (busy) {
                Text(
                    stringResource(Res.string.crossfade_saving),
                    modifier =
                        Modifier.testTag(SettingsCrossfadeSavingTestTag)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    color = HausColors.current.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp)
            }
            if (saveFailed) {
                val message = stringResource(Res.string.crossfade_error)
                Text(
                    message,
                    modifier =
                        Modifier.testTag(SettingsCrossfadeErrorTestTag)
                            .semantics {
                                liveRegion = LiveRegionMode.Polite
                                error(message)
                            },
                    color = HausColors.current.error,
                    fontSize = 12.sp,
                    lineHeight = 17.sp)
            }
        }
}

@Composable
internal fun GaplessPreference(
    current: GaplessPlaybackMode,
    busy: Boolean,
    modalVisible: Boolean,
    saveFailed: Boolean,
    onSelected: (GaplessPlaybackMode) -> Unit,
) {
    val enabled = !busy && !modalVisible
    Column(
        Modifier.fillMaxWidth()
            .background(
                HausColors.current.surface.copy(alpha = .54f),
                RoundedCornerShape(16.dp))
            .border(1.dp, HausColors.current.divider, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(Res.string.gapless_title),
                modifier = Modifier.semantics { heading() },
                color = HausColors.current.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black)
            Text(
                stringResource(Res.string.gapless_explanation),
                color = HausColors.current.textSecondary,
                fontSize = 13.sp)
            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GaplessPlaybackMode.entries.forEach { mode ->
                        val selected = mode == current
                        val label =
                            stringResource(
                                if (mode == GaplessPlaybackMode.On)
                                    Res.string.gapless_on
                                else Res.string.gapless_off)
                        Row(
                            Modifier.weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) HausColors.current.textPrimary
                                    else HausColors.current.background)
                                .hausFocusIndicator(
                                    color =
                                        if (selected)
                                            HausColors.current.background
                                        else HausColors.current.focus,
                                    shape = RoundedCornerShape(12.dp),
                                    outerColor =
                                        if (selected)
                                            HausColors.current.essentialBoundary
                                        else null,
                                )
                                .testTag(
                                    SettingsGaplessPrefix +
                                        mode.name.lowercase())
                                .then(
                                    if (enabled)
                                        Modifier.selectable(
                                            selected = selected,
                                            enabled = true,
                                            role = Role.RadioButton) {
                                                onSelected(mode)
                                            }
                                    else
                                        Modifier.clearAndSetSemantics {
                                            contentDescription = label
                                            this.selected = selected
                                            role = Role.RadioButton
                                            disabled()
                                        })
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement =
                                Arrangement.spacedBy(6.dp)) {
                                val tint =
                                    (if (selected) HausColors.current.background
                                        else HausColors.current.textPrimary)
                                        .copy(alpha = if (enabled) 1f else .5f)
                                Icon(
                                    if (selected)
                                        Icons.Default.RadioButtonChecked
                                    else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = tint)
                                Text(
                                    label,
                                    color = tint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold)
                            }
                    }
                }
            if (busy)
                Text(
                    stringResource(Res.string.gapless_saving),
                    Modifier.testTag("settings-gapless-saving").semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                    color = HausColors.current.textSecondary,
                    fontSize = 12.sp)
            if (saveFailed) {
                val message = stringResource(Res.string.gapless_error)
                Text(
                    message,
                    Modifier.testTag("settings-gapless-error").semantics {
                        liveRegion = LiveRegionMode.Assertive
                        error(message)
                    },
                    color = HausColors.current.error,
                    fontSize = 12.sp)
            }
        }
}

@Composable
internal fun AutomaticResumePreference(
    sectionTitle: String,
    current: AutomaticResumePolicy,
    busy: Boolean,
    modalVisible: Boolean,
    saveFailed: Boolean,
    onSelected: (AutomaticResumePolicy) -> Unit,
) {
    val enabled = !busy && !modalVisible
    Column(
        Modifier.fillMaxWidth()
            .background(
                HausColors.current.surface.copy(alpha = .54f),
                RoundedCornerShape(16.dp))
            .border(1.dp, HausColors.current.divider, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                sectionTitle,
                modifier = Modifier.semantics { heading() },
                color = HausColors.current.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black)
            Text(
                stringResource(Res.string.automatic_resume_title),
                color = HausColors.current.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold)
            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutomaticResumePolicy.entries.forEach { policy ->
                        val selected = policy == current
                        val label =
                            stringResource(
                                if (policy == AutomaticResumePolicy.Never)
                                    Res.string.automatic_resume_never
                                else Res.string.automatic_resume_follow)
                        Row(
                            Modifier.weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) HausColors.current.textPrimary
                                    else HausColors.current.background)
                                .hausFocusIndicator(
                                    color =
                                        if (selected)
                                            HausColors.current.background
                                        else HausColors.current.focus,
                                    shape = RoundedCornerShape(12.dp),
                                    outerColor =
                                        if (selected)
                                            HausColors.current.essentialBoundary
                                        else null,
                                )
                                .testTag("settings-auto-resume-${policy.name}")
                                .then(
                                    if (enabled)
                                        Modifier.selectable(
                                            selected = selected,
                                            role = Role.RadioButton,
                                        ) {
                                            onSelected(policy)
                                        }
                                    else
                                        Modifier.clearAndSetSemantics {
                                            contentDescription = label
                                            this.selected = selected
                                            role = Role.RadioButton
                                            disabled()
                                        })
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement =
                                Arrangement.spacedBy(6.dp)) {
                                val tint =
                                    (if (selected) HausColors.current.background
                                        else HausColors.current.textPrimary)
                                        .copy(alpha = if (enabled) 1f else .5f)
                                Icon(
                                    if (selected)
                                        Icons.Default.RadioButtonChecked
                                    else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = tint)
                                Text(
                                    label,
                                    color = tint,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold)
                            }
                    }
                }
            Text(
                stringResource(Res.string.automatic_resume_explanation),
                color = HausColors.current.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp)
            if (busy) {
                Text(
                    stringResource(Res.string.automatic_resume_saving),
                    modifier =
                        Modifier.semantics {
                            liveRegion = LiveRegionMode.Polite
                        },
                    color = HausColors.current.textSecondary,
                    fontSize = 12.sp)
            }
            if (saveFailed) {
                val message = stringResource(Res.string.automatic_resume_error)
                Text(
                    message,
                    modifier =
                        Modifier.semantics {
                            liveRegion = LiveRegionMode.Polite
                            error(message)
                        },
                    color = HausColors.current.error,
                    fontSize = 12.sp,
                    lineHeight = 17.sp)
            }
        }
}

@Composable
private fun CrossfadeDuration.label(): String =
    stringResource(
        when (this) {
            CrossfadeDuration.Off -> Res.string.crossfade_off
            CrossfadeDuration.Seconds3 -> Res.string.crossfade_3_seconds
            CrossfadeDuration.Seconds5 -> Res.string.crossfade_5_seconds
            CrossfadeDuration.Seconds8 -> Res.string.crossfade_8_seconds
        })

private fun CrossfadeDuration.testTag(): String =
    when (this) {
        CrossfadeDuration.Off -> "settings-crossfade-off"
        CrossfadeDuration.Seconds3 -> "settings-crossfade-3"
        CrossfadeDuration.Seconds5 -> "settings-crossfade-5"
        CrossfadeDuration.Seconds8 -> "settings-crossfade-8"
    }
