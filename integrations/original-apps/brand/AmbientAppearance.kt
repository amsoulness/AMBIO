package com.aslns.ambientnoise

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import echo.music.iad1tya.constants.DarkModeKey
import echo.music.iad1tya.constants.PureBlackKey
import echo.music.iad1tya.constants.SelectedThemeColorKey
import echo.music.iad1tya.utils.dataStore

object AmbientAppearance {
  suspend fun apply(context: Context) {
    context.dataStore.edit { prefs ->
      val migrated = booleanPreferencesKey("ambient_night_v3")
      if (prefs[migrated] != true) {
        prefs[SelectedThemeColorKey] = 0xFFF2C94C.toInt()
        prefs[DarkModeKey] = "ON"
        prefs[PureBlackKey] = false
        prefs[migrated] = true
      }
    }
  }
}
