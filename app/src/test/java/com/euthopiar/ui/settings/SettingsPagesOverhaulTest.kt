package com.euthopiar.ui.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.euthopiar.ui.settings.models.SettingsCategory
import com.euthopiar.ui.settings.models.SettingsPage
import com.euthopiar.ui.theme.Background
import com.euthopiar.ui.theme.Dimens
import com.euthopiar.ui.theme.EuthopiarGlassTokens
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsPagesOverhaulTest {

    @Test
    fun testSettingsTokensMonochromeIntegrity() {
        assertEquals(Color(0xFF0B0B0F), Background)
        assertEquals(Color(0xFF0F1219), EuthopiarGlassTokens.BaseDark)
        assertEquals(Color(0xFF0B0B0F), EuthopiarGlassTokens.TextDark)
        assertEquals(0.75.dp, Dimens.HairlineWidth)
        assertEquals(0.75.dp, EuthopiarGlassTokens.HairlineWidth)
        assertEquals(24.dp, EuthopiarGlassTokens.BlurRadius)
        assertEquals(28.dp, EuthopiarGlassTokens.RadiusDialog)
        assertEquals(28.dp, EuthopiarGlassTokens.RadiusSheet)
        assertEquals(24.dp, EuthopiarGlassTokens.RadiusPill)
    }

    @Test
    fun testSettingsPageTitlesReflectConciseRedesign() {
        assertEquals("Playback", SettingsPage.Playback.title)
        assertEquals("Appearance", SettingsPage.Appearance.title)
        assertEquals("Integrations", SettingsPage.Integrations.title)
        assertEquals("Storage & cache", SettingsPage.Storage.title)
        assertEquals("About Euthopiar", SettingsPage.About.title)
    }

    @Test
    fun testSettingsPageCategories() {
        assertEquals(SettingsCategory.General, SettingsPage.Playback.category)
        assertEquals(SettingsCategory.General, SettingsPage.Appearance.category)
        assertEquals(SettingsCategory.Ecosystem, SettingsPage.Integrations.category)
        assertEquals(SettingsCategory.Advanced, SettingsPage.Storage.category)
        assertEquals(SettingsCategory.About, SettingsPage.About.category)
    }

    @Test
    fun testSettingsTokensColorTransparencies() {
        assertEquals(0.96f, EuthopiarGlassTokens.TextWhite96.alpha, 0.01f)
        assertEquals(0.82f, EuthopiarGlassTokens.TextWhite82.alpha, 0.01f)
        assertEquals(0.72f, EuthopiarGlassTokens.TextWhite72.alpha, 0.01f)
        assertEquals(0.64f, EuthopiarGlassTokens.TextWhiteMuted.alpha, 0.01f)
        assertEquals(0.54f, EuthopiarGlassTokens.TextWhite54.alpha, 0.01f)
        assertEquals(0.42f, EuthopiarGlassTokens.TextWhite42.alpha, 0.01f)
        assertEquals(0.16f, EuthopiarGlassTokens.HairlineBorder.alpha, 0.01f)
        assertEquals(0.10f, EuthopiarGlassTokens.HairlineDivider.alpha, 0.01f)
    }

    @Test
    fun testTraktAndSimklClientEndpoints() {
        assertEquals("https://api.trakt.tv", com.euthopiar.core.sync.trakt.TraktClient.BASE_URL)
        assertEquals("https://api.simkl.com", com.euthopiar.core.sync.simkl.SimklClient.BASE_URL)
    }

    @Test
    fun testIntegrationDialogTokensAndGeometry() {
        assertEquals(28.dp, EuthopiarGlassTokens.RadiusDialog)
        assertEquals(24.dp, EuthopiarGlassTokens.BlurRadius)
        assertEquals(0.75.dp, EuthopiarGlassTokens.HairlineWidth)
        assertEquals(0.65f, EuthopiarGlassTokens.ScrimAlpha, 0.001f)
        assertEquals(Color(0xFF0F1219), EuthopiarGlassTokens.BaseDark)
        assertEquals(Color(0xFF0B0B0F), EuthopiarGlassTokens.TextDark)
    }
}
