package com.eterocell.rhythhaus.settings

import androidx.compose.ui.unit.dp
import com.eterocell.rhythhaus.theme.RhythHausThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals

public class SettingsPolicyTest {
    @Test
    public fun compactSettingsLayoutPolicyHasApprovedValues() {
        assertEquals(16.dp, CompactSettingsLayoutPolicy.horizontalPagePadding)
        assertEquals(8.dp, CompactSettingsLayoutPolicy.verticalPagePadding)
        assertEquals(12.dp, CompactSettingsLayoutPolicy.itemSpacing)
        assertEquals(8.dp, CompactSettingsLayoutPolicy.bottomContentPadding)
    }

    @Test
    public fun sourceLabelsDeriveFromSettingsSourceItem() {
        assertEquals(
            SettingsSourcePresentation(
                displayNameFallbackRequired = false,
                access = SettingsSourceAccess.Available,
                scan = SettingsSourceScan.NeverScanned),
            SettingsSourceItem("opaque-one", "One", true, false, 0)
                .presentation())
        assertEquals(
            SettingsSourcePresentation(
                displayNameFallbackRequired = false,
                access = SettingsSourceAccess.Lost,
                scan = SettingsSourceScan.HasBeenScanned),
            SettingsSourceItem("opaque-two", "Two", false, true, 0)
                .presentation())
        assertEquals(
            SettingsSourcePresentation(
                displayNameFallbackRequired = true,
                access = SettingsSourceAccess.Available,
                scan = SettingsSourceScan.HasBeenScanned),
            SettingsSourceItem("opaque-three", "", true, true, 0)
                .presentation())
    }

    @Test
    public fun themeOptionsUseSystemLightDarkOrder() {
        assertEquals(
            listOf(
                RhythHausThemeMode.System,
                RhythHausThemeMode.Light,
                RhythHausThemeMode.Dark),
            RhythHausThemeMode.settingsOptions)
    }
}
