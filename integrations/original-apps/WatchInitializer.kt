package app

import android.app.Application
import app.preferences.Preferences
import app.preferences.datastore
import app.preferences.warmPreferences
import app.utils.SecurityProvider
import app.utils.contextObtainer
import app.utils.dataStore

object AmbientWatchInitializer {
    @Volatile private var initialized = false

    @Synchronized
    fun initialize(application: Application) {
        if (initialized) return
        SecurityProvider.installInBackground()
        datastore = dataStore(application.applicationContext, Preferences.SYNKPLAY_PREFS)
        contextObtainer = { application.applicationContext }
        warmPreferences()
        initialized = true
    }
}
