package echo.music.iad1tya.ui.musicdesign

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SOURCE_PREFS = "ambio_manual_sources"
private fun sourceKey(canonicalId: String, video: Boolean) = "${if (video) "video" else "audio"}:$canonicalId"

internal fun saveManualSource(context: Context, canonicalId: String, video: Boolean, sourceId: String?) {
  context.getSharedPreferences(SOURCE_PREFS, Context.MODE_PRIVATE).edit().apply {
    val key = sourceKey(canonicalId, video)
    if (sourceId == null) remove(key) else putString(key, sourceId)
  }.apply()
}

internal fun readManualSource(context: Context, canonicalId: String, video: Boolean): String? =
  context.getSharedPreferences(SOURCE_PREFS, Context.MODE_PRIVATE).getString(sourceKey(canonicalId, video), null)

internal fun manualSourceBadge(item: SongItem): String = when (item.musicVideoType) {
  "MUSIC_VIDEO_TYPE_OMV" -> "Official MV"
  "MUSIC_VIDEO_TYPE_ATV" -> "Official Audio"
  "MUSIC_VIDEO_TYPE_UGC" -> "Cover / Alt"
  else -> "YouTube Music"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualSourcePicker(
  title: String,
  artist: String,
  canonicalId: String,
  initialVideoTab: Boolean = false,
  onSelect: (SongItem, Boolean) -> Unit,
  onReset: (Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var videoTab by remember { mutableStateOf(initialVideoTab) }
  var query by remember { mutableStateOf("$title $artist") }
  var candidates by remember { mutableStateOf<List<SongItem>>(emptyList()) }
  var loading by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }
  fun search() {
    scope.launch {
      loading = true
      error = null
      val result = withContext(Dispatchers.IO) {
        YouTube.search(query.trim(), if (videoTab) YouTube.SearchFilter.FILTER_VIDEO else YouTube.SearchFilter.FILTER_SONG)
      }
      candidates = result.getOrNull()?.items?.filterIsInstance<SongItem>()?.distinctBy { it.id }.orEmpty()
      if (result.isFailure) error = result.exceptionOrNull()?.localizedMessage ?: "Search failed"
      loading = false
    }
  }
  LaunchedEffect(videoTab) { search() }
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 18.dp)) {
      Text("Switch Source", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      TabRow(selectedTabIndex = if (videoTab) 1 else 0) {
        Tab(!videoTab, { videoTab = false }, text = { Text("Audio Sources") })
        Tab(videoTab, { videoTab = true }, text = { Text("Video Sources") })
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true, label = { Text("Search title or artist") })
        TextButton(onClick = ::search, enabled = !loading) { Text("Search") }
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = {
          saveManualSource(context, canonicalId, videoTab, null)
          onReset(videoTab)
        }) { Text("Reset to Auto") }
      }
      if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
      error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
        items(candidates, key = { it.id }) { item ->
          Row(Modifier.fillMaxWidth().clickable {
            saveManualSource(context, canonicalId, videoTab, item.id)
            onSelect(item, videoTab)
          }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(item.thumbnail, contentDescription = null, modifier = Modifier.size(54.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
              Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
              Text(item.artists.joinToString { it.name }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
              Text(manualSourceBadge(item), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(item.duration?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" } ?: "—", style = MaterialTheme.typography.labelSmall)
          }
          HorizontalDivider()
        }
      }
    }
  }
}
