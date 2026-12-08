package app

import android.app.Application
import app.preferences.Preferences
import app.preferences.datastore
import app.preferences.warmPreferences
import app.utils.SecurityProvider
import app.utils.contextObtainer
import app.utils.dataStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object AmbientWatchInitializer {
    @Volatile private var initialized = false

    @Synchronized
    fun initialize(application: Application) {
        if (initialized) return
        SecurityProvider.installInBackground()
        datastore = dataStore(application.applicationContext, Preferences.SYNKPLAY_PREFS)
        contextObtainer = { application.applicationContext }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            datastore.edit { prefs ->
                val migrated = booleanPreferencesKey("ambient_theme_v3")
                if (prefs[migrated] != true) {
                    prefs[stringPreferencesKey("misc_current_theme")] = app.theme.defaultTheme.asString()
                    prefs[migrated] = true
                }
            }
            warmPreferences()
        }
        initialized = true
    }
}
