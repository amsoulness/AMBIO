package echo.music.iad1tya.ui.musicdesign

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.stringPreferencesKey
import echo.music.iad1tya.constants.*
import echo.music.iad1tya.utils.rememberPreference
import echo.music.iad1tya.utils.rememberEnumPreference

/** Presets write the existing music preferences; no second playback model is introduced. */
@Composable
fun MusicStylePresets() {
    var selected by rememberPreference(stringPreferencesKey("ambio.music.style"),"AMBIO Original")
    var background by rememberEnumPreference(PlayerBackgroundStyleKey,PlayerBackgroundStyle.DEFAULT)
    var hideArtwork by rememberPreference(HidePlayerThumbnailKey,false)
    var quality by rememberPreference(stringPreferencesKey("ambio.music.surface.quality"),"Balanced")
    Column(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text("Player style",style=MaterialTheme.typography.titleMedium)
        listOf("AMBIO Original","AMBIO Glass","Compact Focus").forEach { name ->
            OutlinedButton(onClick={
                selected=name
                when(name) {
                    "AMBIO Glass" -> { background=PlayerBackgroundStyle.BLUR;hideArtwork=false;quality="Balanced" }
                    "Compact Focus" -> { background=PlayerBackgroundStyle.DEFAULT;hideArtwork=true;quality="Off" }
                    else -> { background=PlayerBackgroundStyle.DEFAULT;hideArtwork=false;quality="Balanced" }
                }
            },modifier=Modifier.fillMaxWidth()) {
                RadioButton(selected=selected==name,onClick=null)
                Spacer(Modifier.width(8.dp));Text(name)
            }
        }
        Text("Presets adjust artwork and atmosphere. All playback controls and individual settings remain available.",style=MaterialTheme.typography.bodySmall)
    }
}
