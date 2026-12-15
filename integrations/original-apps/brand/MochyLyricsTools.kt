/* Adapted for AMBIO from Mochy Music by realidkroo; GPL-3.0. */
package echo.music.iad1tya.ui.player

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.LocalPlayerConnection
import echo.music.iad1tya.constants.*
import echo.music.iad1tya.lyrics.LyricsAutoSync
import echo.music.iad1tya.utils.rememberEnumPreference

@Composable
fun MochyLyricsTools() {
    val connection = LocalPlayerConnection.current ?: return
    var style by rememberEnumPreference(MochyLyricsMotionStyleKey, LyricsMotionStyle.MOTION)
    val state by connection.service.lyricsAutoSync.state.collectAsState()
    val metadata by connection.mediaMetadata.collectAsState()
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Lyric motion", style = MaterialTheme.typography.titleMedium)
        LyricsMotionStyle.entries.forEach { option ->
            TextButton(onClick = { style = option }) {
                RadioButton(selected = option == style, onClick = null)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(option.displayName)
                    Text(option.description, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        state?.takeIf { it.songId == metadata?.id }?.let { current ->
            HorizontalDivider()
            when (current) {
                is LyricsAutoSync.State.Listening -> {
                    Text("Listening to align lyrics: ${(current.progress * 100).toInt()}%")
                    LinearProgressIndicator(progress = { current.progress }, modifier = Modifier.fillMaxWidth())
                }
                is LyricsAutoSync.State.Matching -> { Text("Matching lyrics to the singing…"); LinearProgressIndicator(Modifier.fillMaxWidth()) }
                is LyricsAutoSync.State.Synced -> {
                    Text("Saved timing: ${current.offsetMs} ms")
                    Text(if (current.sure) "Alignment found. Check it during playback." else "Best estimate. Check it by ear.")
                    current.driftMs?.let { Text("Timing drift across the song: $it ms") }
                }
                is LyricsAutoSync.State.Failed -> Text(current.message, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
