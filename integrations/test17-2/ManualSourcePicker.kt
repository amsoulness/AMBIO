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
import echo.music.iad1tya.podcast.*
import androidx.room.*
import com.music.innertube.models.SongItem
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Entity(tableName="source_override",primaryKeys=["canonicalId","video"])
internal data class SourceOverride(val canonicalId: String, val video: Boolean, val sourceId: String)

@Dao
internal interface SourceDao {
  @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun put(value: SourceOverride)
  @Query("DELETE FROM source_override WHERE canonicalId=:id AND video=:video") suspend fun clear(id:String, video:Boolean)
  @Query("SELECT sourceId FROM source_override WHERE canonicalId=:id AND video=:video") suspend fun read(id:String, video:Boolean):String?
}

@Database(entities=[SourceOverride::class],version=1,exportSchema=false)
internal abstract class SourceDatabase : RoomDatabase() {
  abstract fun overrides(): SourceDao
  companion object {
    @Volatile private var instance: SourceDatabase? = null
    fun get(context: Context): SourceDatabase = instance ?: synchronized(this) {
      instance ?: Room.databaseBuilder(context.applicationContext, SourceDatabase::class.java,"source-overrides-v300.db").build().also { instance=it }
    }
  }
}

internal suspend fun saveManualSource(context: Context, canonicalId: String, video: Boolean, sourceId: String?) {
  val dao = SourceDatabase.get(context).overrides()
  if(sourceId == null) dao.clear(canonicalId,video) else dao.put(SourceOverride(canonicalId,video,sourceId))
}

internal suspend fun readManualSource(context: Context, canonicalId: String, video: Boolean) =
  SourceDatabase.get(context).overrides().read(canonicalId,video)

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
  videoSources: Boolean = false,
  duration: Int = 0,
  onSelect: (SongItem, Boolean) -> Unit,
  onReset: (Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val videoTab = videoSources
  var query by remember(canonicalId) { mutableStateOf("$title $artist") }
  var searchQuery by remember(canonicalId) { mutableStateOf(query) }
  var revision by remember(canonicalId) { mutableIntStateOf(0) }
  var candidates by remember(canonicalId) { mutableStateOf(emptyList<RankedSource>()) }
  var loading by remember(canonicalId) { mutableStateOf(true) }
  LaunchedEffect(canonicalId, searchQuery, videoTab, revision) {
    loading = true
    candidates = withContext(Dispatchers.IO) {
      kotlinx.coroutines.coroutineScope {
        val remote = async {
          if (searchQuery == "$title $artist") OfficialMediaResolver.find(context, title, artist, videoTab)?.rows.orEmpty()
          else emptyList()
        }
        val local = Originality.rank(title, artist, duration, videoTab, MusicSources.search(searchQuery, videoTab))
        (remote.await() + local).distinctBy { it.hit.song.id }
      }
    }
    loading = false
  }
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 18.dp)) {
      Text(if (videoTab) "Video Sources" else "Audio Sources", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true, label = { Text("Search title or artist") })
        TextButton(onClick = { searchQuery=query.trim(); revision++ }, enabled = query.isNotBlank()) { Text("Search") }
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = {
          scope.launch { saveManualSource(context, canonicalId, videoTab, null); onReset(videoTab) }
        }) { Text("Reset to Auto") }
      }
      if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
      if (!loading && candidates.isEmpty()) Text("No sources found. Try another search.")
      LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
        items(candidates, key = { it.hit.song.id }) { ranked ->
          val item = ranked.hit.song
          Row(Modifier.fillMaxWidth().clickable {
            scope.launch { saveManualSource(context, canonicalId, videoTab, item.id); onSelect(item, videoTab) }
          }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(item.thumbnail, contentDescription = null, modifier = Modifier.size(54.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
              Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
              Text(item.artists.joinToString { it.name }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
              Text(listOfNotNull(ranked.hit.provider, if(ranked.verified) "AI Verified Original" else manualSourceBadge(item), ranked.confidence.toString()+"%").joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(item.duration?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" } ?: "—", style = MaterialTheme.typography.labelSmall)
          }
          HorizontalDivider()
        }
      }
    }
  }
}
