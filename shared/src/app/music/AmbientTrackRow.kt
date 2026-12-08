package app.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.i18n.strings
import app.theme.AmbientType
import app.theme.Radius
import app.theme.palette
import app.uicomponents.controls.GlyphButton
import app.uicomponents.controls.Icon
import app.uicomponents.controls.Text
import app.uicomponents.controls.controlStates
import coil3.compose.AsyncImage

@Composable
internal fun AmbientTrackRow(track: MusicTrack, saved: Boolean, onPlay: () -> Unit, onSave: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val playName = "${strings.play}: ${track.title}, ${track.artist}"
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onPlay)
            .hoverable(interaction).semantics { contentDescription = playName }
            .controlStates(interaction, Radius.controlShape)
            .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TrackArtwork(track, Modifier.size(48.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(track.title, style = AmbientType.body, maxLines = 2)
                Text(track.artist, style = AmbientType.footnote, color = palette.inkDim, maxLines = 1)
            }
            GlyphButton(if (saved) Icons.Filled.Check else Icons.Filled.Add,
                if (saved) strings.ambientUnsave else strings.save, tint = palette.accent, onClick = onSave)
        }
        Box(Modifier.fillMaxWidth().padding(start = 60.dp).height(0.5.dp).background(palette.rule))
    }
}

@Composable
internal fun TrackArtwork(track: MusicTrack, modifier: Modifier = Modifier) {
    Box(modifier.clip(Radius.controlShape).background(palette.panel), contentAlignment = Alignment.Center) {
        if (track.artworkURL.isBlank()) Icon(Icons.Filled.MusicNote, null, Modifier.size(28.dp), tint = palette.inkDim)
        else AsyncImage(model = track.artworkURL, contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
    }
}
