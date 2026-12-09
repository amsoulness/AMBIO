from pathlib import Path
root=Path(__file__).resolve().parents[2];watch=root/'.ambient-build/synkplay'
p=watch/'shared/src/app/room/ui/rightcards/CardAddMedia.kt';s=p.read_text(encoding='utf-8-sig');anchor='                if (platform == Platform.Android) {'
if '"Video quality"' not in s:s=s.replace(anchor,'''                RouteRow(Icons.Filled.Link, "Video quality", "Choose available resolutions · All engines") {
                    close()
                    viewmodel.uiState.tracksTab.value = app.player.PlayerImpl.TrackType.VIDEO
                    viewmodel.uiState.toggleTracks(true)
                }
'''+anchor,1)
p.write_text(s,encoding='utf-8')
p=watch/'shared/src/app/room/ui/rightcards/CardTracks.kt';s=p.read_text(encoding='utf-8-sig')
s=s.replace('TrackType.VIDEO -> strings.roomTrackTabVideo','TrackType.VIDEO -> "Quality"')
anchor='        val listState = key(selectedType) { rememberLazyListState() }'
if 'Only resolutions supplied' not in s:s=s.replace(anchor,'''        if (selectedType == TrackType.VIDEO) {
            Text(if (shown.size <= 1) "Original quality · This source has no alternate resolutions."
                else "Choose a resolution below. Only resolutions supplied by this video are available.",
                style = Type.note, color = palette.inkDim, modifier = Modifier.padding(Space.gap))
        }
'''+anchor)
s=s.replace('TrackRow(track, enabled) {','TrackRow(track, enabled, original = selectedType == TrackType.VIDEO && shown.size == 1) {')
s=s.replace('private fun TrackRow(track: Track, enabled: Boolean, onClick: () -> Unit)', 'private fun TrackRow(track: Track, enabled: Boolean, original: Boolean = false, onClick: () -> Unit)')
anchor='    val title = track.name.takeIf { it.isNotBlank() && it != track.language } ?: languageName'
s=s.replace(anchor,'''    val title = if (track.type == TrackType.VIDEO) {
        if (original) "Original" else track.videoDescription?.takeIf { it.isNotBlank() } ?: track.name.ifBlank { "Video track ${track.index + 1}" }
    } else track.name.takeIf { it.isNotBlank() && it != track.language } ?: languageName''')
p.write_text(s,encoding='utf-8')
print('Video quality route added for mpv, ExoPlayer and KitePlayer using their actual source tracks.')
