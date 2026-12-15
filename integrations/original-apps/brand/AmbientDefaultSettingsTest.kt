package com.aslns.ambientnoise

import androidx.datastore.preferences.core.mutablePreferencesOf
import echo.music.iad1tya.constants.*
import org.junit.Assert.*
import org.junit.Test

class AmbientDefaultSettingsTest {
  @Test fun freshInstallGetsScreenshotAudioAndAppearance() {
    val prefs = mutablePreferencesOf()
    AmbientDefaultPreferences.applyTo(prefs)
    assertEquals(AudioQuality.LOSSLESS.name, prefs[AudioQualityWifiKey])
    assertEquals(AudioQuality.HIGH.name, prefs[AudioQualityCellularKey])
    assertEquals(PlayerBackgroundStyle.GLOW_ANIMATED.name, prefs[PlayerBackgroundStyleKey])
    assertEquals(false, prefs[UseNewPlayerDesignKey]) // The UI switch is inverted.
    assertEquals(true, prefs[LiquidGlassGlobalEnabledKey])
    assertEquals(10, prefs[PreloadNextSongLimitKey])
    assertEquals(false, prefs[AutomixDebugOverlayKey])
    assertEquals(false, prefs[CrossfadeEnabledKey])
    assertEquals("outfit", prefs[SelectedFontKey])
    assertEquals("system", prefs[SuggestionRegionKey])
  }
  @Test fun upgradeAppliesPresetWithoutRemovingCredentialsOrUnshownSettings() {
    val prefs = mutablePreferencesOf(AudioQualityWifiKey to "LOW", OpenRouterApiKey to "test-only", LastFMUsernameKey to "saved-user", LiquidGlassBlurRadiusKey to 7f)
    AmbientDefaultPreferences.applyTo(prefs)
    assertEquals("LOSSLESS", prefs[AudioQualityWifiKey])
    assertEquals("test-only", prefs[OpenRouterApiKey])
    assertEquals("saved-user", prefs[LastFMUsernameKey])
    assertEquals(7f, prefs[LiquidGlassBlurRadiusKey])
  }
  @Test fun laterUserChangesSurviveRestart() {
    val prefs = mutablePreferencesOf()
    AmbientDefaultPreferences.applyTo(prefs)
    prefs[AudioQualityWifiKey] = "LOW"
    prefs[LiquidGlassGlobalEnabledKey] = false
    AmbientDefaultPreferences.applyTo(prefs)
    assertEquals("LOW", prefs[AudioQualityWifiKey])
    assertEquals(false, prefs[LiquidGlassGlobalEnabledKey])
  }
}
