package com.eterocell.rhythhaus.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.HausColors
import com.eterocell.rhythhaus.theme.HausSpacing
import com.eterocell.rhythhaus.theme.HausTypography
import com.eterocell.rhythhaus.theme.HausShapes
import com.eterocell.rhythhaus.theme.HausPaletteId
import com.eterocell.rhythhaus.theme.HausThemeColorSource
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import com.eterocell.rhythhaus.theme.hausPalette
import com.eterocell.rhythhaus.ui.HausButton as Button
import com.eterocell.rhythhaus.ui.hausFocusIndicator
import org.jetbrains.compose.resources.stringResource
import rhythhaus.feature.settings.generated.resources.Res
import rhythhaus.feature.settings.generated.resources.appearance_monet_explanation
import rhythhaus.feature.settings.generated.resources.appearance_monet_title
import rhythhaus.feature.settings.generated.resources.appearance_palette_bay
import rhythhaus.feature.settings.generated.resources.appearance_palette_clay
import rhythhaus.feature.settings.generated.resources.appearance_palette_iris
import rhythhaus.feature.settings.generated.resources.appearance_palette_moss
import rhythhaus.feature.settings.generated.resources.appearance_retry
import rhythhaus.feature.settings.generated.resources.appearance_save_error
import rhythhaus.feature.settings.generated.resources.appearance_saving
import rhythhaus.feature.settings.generated.resources.appearance_source_fallback
import rhythhaus.feature.settings.generated.resources.appearance_source_monet
import rhythhaus.feature.settings.generated.resources.device_audio
import rhythhaus.feature.settings.generated.resources.theme_dark_description
import rhythhaus.feature.settings.generated.resources.theme_dark_label
import rhythhaus.feature.settings.generated.resources.theme_light_description
import rhythhaus.feature.settings.generated.resources.theme_light_label
import rhythhaus.feature.settings.generated.resources.theme_system_description
import rhythhaus.feature.settings.generated.resources.theme_system_label
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun AppearancePreferences(
    appearance: SettingsAppearanceState,
    onThemeModeSelected: (RhythHausThemeMode) -> Unit,
    onPaletteSelected: (HausPaletteId) -> Unit,
    onDynamicColorSelected: (Boolean) -> Unit,
    onRetryAppearanceSave: () -> Unit,
    modalVisible: Boolean,
    horizontal: Dp,
    vertical: Dp,
) {
    val interactionEnabled = !appearance.isSaving && !modalVisible
    val paletteName = appearance.paletteId.label()
    Column(
        Modifier.fillMaxWidth()
            .background(
                HausColors.current.surface.copy(alpha = .54f),
                RoundedCornerShape(HausShapes.group),
            )
            .border(1.dp, HausColors.current.divider, RoundedCornerShape(HausShapes.group))
            .testTag(SettingsThemeTestTag)
            .padding(horizontal = horizontal, vertical = vertical),
        verticalArrangement = Arrangement.spacedBy(HausSpacing.md),
    ) {
        androidx.compose.foundation.layout.FlowRow(
            maxItemsInEachRow = if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.3f) 1 else 3,
            verticalArrangement = Arrangement.spacedBy(HausSpacing.sm),
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(HausSpacing.sm),
        ) {
            RhythHausThemeMode.settingsOptions.forEach { mode ->
                val selected = mode == appearance.themeMode
                val shape = SettingsAppearanceShape
                Column(
                    Modifier.weight(1f)
                        .heightIn(min = 62.dp)
                        .clip(shape)
                        .background(
                            if (selected) HausColors.current.primaryAction
                            else HausColors.current.background,
                        )
                        .hausFocusIndicator(
                            color =
                                if (selected) HausColors.current.onPrimaryAction
                                else HausColors.current.focus,
                            shape = shape,
                            outerColor =
                                if (selected) {
                                    HausColors.current.essentialBoundary
                                } else {
                                    null
                                },
                        )
                        .selectable(
                            selected = selected,
                            enabled = interactionEnabled,
                            role = Role.RadioButton,
                        ) {
                            onThemeModeSelected(mode)
                        }
                        .testTag("settings-theme-mode-${mode.name.lowercase()}")
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        mode.label(),
                        color =
                            if (selected) HausColors.current.onPrimaryAction
                            else HausColors.current.textPrimary,
                        style = HausTypography.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        mode.description(),
                        color =
                            if (selected) HausColors.current.onPrimaryAction
                            else HausColors.current.textSecondary,
                        style = HausTypography.label,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(HausSpacing.sm),
        ) {
            val paletteOptions = HausPaletteId.settingsOptions
            for (rowStartIndex in paletteOptions.indices step 2) {
                val rowEndIndex = minOf(rowStartIndex + 2, paletteOptions.size)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HausSpacing.sm),
                ) {
                    for (paletteIndex in rowStartIndex until rowEndIndex) {
                        val paletteId = paletteOptions[paletteIndex]
                        PalettePreviewChoice(
                            paletteId = paletteId,
                            isDark = appearance.isDark,
                            selected = paletteId == appearance.paletteId,
                            enabled = interactionEnabled,
                            onSelected = onPaletteSelected,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowEndIndex - rowStartIndex == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (appearance.dynamicColorAvailable) {
            MonetPreference(
                checked = appearance.dynamicColorEnabled,
                enabled = interactionEnabled,
                onCheckedChange = onDynamicColorSelected,
            )
        }
        val sourceStatus =
            when {
                !appearance.dynamicColorEnabled ||
                    !appearance.dynamicColorAvailable -> null
                appearance.colorSource == HausThemeColorSource.AndroidDynamic ->
                    stringResource(Res.string.appearance_source_monet)
                else ->
                    stringResource(
                        Res.string.appearance_source_fallback,
                        paletteName,
                    )
            }
        sourceStatus?.let { status ->
            Text(
                status,
                modifier =
                    Modifier.fillMaxWidth()
                        .testTag("settings-appearance-source")
                        .semantics { liveRegion = LiveRegionMode.Polite },
                color = HausColors.current.textSecondary,
                style = HausTypography.secondary,
            )
        }
        if (appearance.isSaving) {
            Text(
                stringResource(Res.string.appearance_saving),
                modifier =
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = HausColors.current.textSecondary,
                style = HausTypography.secondary,
            )
        }
        if (appearance.saveFailed) {
            val errorMessage = stringResource(Res.string.appearance_save_error)
            Text(
                errorMessage,
                modifier =
                    Modifier.fillMaxWidth()
                        .testTag("settings-appearance-save-error")
                        .semantics {
                            liveRegion = LiveRegionMode.Assertive
                            error(errorMessage)
                        },
                color = HausColors.current.error,
                style = HausTypography.secondary,
            )
            Button(
                onClick = onRetryAppearanceSave,
                enabled = !modalVisible,
                modifier =
                    Modifier.fillMaxWidth()
                        .testTag("settings-appearance-retry"),
                colors =
                    ButtonDefaults.buttonColors(
                        color = HausColors.current.textPrimary,
                        contentColor = HausColors.current.background,
                    ),
            ) {
                Text(
                    stringResource(Res.string.appearance_retry),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PalettePreviewChoice(
    paletteId: HausPaletteId,
    isDark: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onSelected: (HausPaletteId) -> Unit,
    modifier: Modifier,
) {
    val colors = hausPalette(paletteId, isDark)
    val shape = SettingsAppearanceShape
    Column(
        modifier
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(
                if (selected) colors.selectedSurface else colors.surface,
            )
            .border(
                1.dp,
                if (selected) colors.primaryAction
                else HausColors.current.divider,
                shape,
            )
            .hausFocusIndicator(color = colors.focus, shape = shape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
            ) {
                onSelected(paletteId)
            }
            .testTag("settings-palette-${paletteId.serialized}")
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(HausSpacing.sm),
    ) {
        Text(
            paletteId.label(),
            color =
                if (selected) colors.onSelectedSurface else colors.textPrimary,
            style = HausTypography.secondary,
            fontWeight = FontWeight.Bold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaletteSwatch(
                colors.primaryAction,
                "settings-palette-${paletteId.serialized}-primary-swatch",
            )
            PaletteSwatch(colors.selectedSurface)
            PaletteSwatch(colors.raisedSurface)
            PaletteSwatch(colors.background)
        }
    }
}

@Composable
private fun PaletteSwatch(color: Color, testTag: String? = null) {
    Box(
        Modifier.size(18.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (testTag != null) Modifier.testTag(testTag) else Modifier,
            ),
    )
}

@Composable
private fun MonetPreference(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(SettingsAppearanceShape)
            .background(HausColors.current.background)
            .hausFocusIndicator(shape = SettingsAppearanceShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
            ) {
                onCheckedChange(it)
            }
            .testTag("settings-monet-switch")
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HausSpacing.md),
    ) {
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(Res.string.appearance_monet_title),
                    color = HausColors.current.textPrimary,
                    style = HausTypography.secondary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(Res.string.appearance_monet_explanation),
                    color = HausColors.current.textSecondary,
                    style = HausTypography.label,
                )
            }
        Box(
            Modifier.size(width = 46.dp, height = 28.dp)
                .clip(CircleShape)
                .background(
                    if (checked) HausColors.current.primaryAction
                    else HausColors.current.disabledSurface,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier.offset(x = if (checked) 20.dp else 3.dp)
                    .size(22.dp)
                    .background(
                        if (checked) HausColors.current.onPrimaryAction
                        else HausColors.current.disabledContent,
                        CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun HausPaletteId.label(): String =
    stringResource(
        when (this) {
            HausPaletteId.Moss -> Res.string.appearance_palette_moss
            HausPaletteId.Bay -> Res.string.appearance_palette_bay
            HausPaletteId.Clay -> Res.string.appearance_palette_clay
            HausPaletteId.Iris -> Res.string.appearance_palette_iris
        },
    )

/** Localized system-owned source name for Shared source presentations. */
@Composable
public fun deviceAudioSourceDisplayName(): String =
    stringResource(Res.string.device_audio)

@Composable
private fun RhythHausThemeMode.label(): String =
    stringResource(
        when (this) {
            RhythHausThemeMode.System -> Res.string.theme_system_label
            RhythHausThemeMode.Light -> Res.string.theme_light_label
            RhythHausThemeMode.Dark -> Res.string.theme_dark_label
        })

@Composable
private fun RhythHausThemeMode.description(): String =
    stringResource(
        when (this) {
            RhythHausThemeMode.System -> Res.string.theme_system_description
            RhythHausThemeMode.Light -> Res.string.theme_light_description
            RhythHausThemeMode.Dark -> Res.string.theme_dark_description
        })
