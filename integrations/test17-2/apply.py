from pathlib import Path
import shutil
import subprocess
import sys

repo = Path(__file__).resolve().parents[2]
build = repo / '.ambient-build/echo'
source = Path(__file__).parent
app_src = build / 'app/src/main/kotlin/com/music/echo'
launcher = build / 'app/src/main/kotlin/com/aslns/ambientnoise/CombinedLauncherActivity.kt'

# The public build must never include the creator-only companion module.
settings = build / 'settings.gradle.kts'
settings_text = settings.read_text(encoding='utf-8')
settings_text = '\n'.join(line for line in settings_text.splitlines() if ':master-control-app' not in line) + '\n'
settings.write_text(settings_text, encoding='utf-8')

# Rebuild the typed, one-time screenshot defaults from the checked-in config. The versioned
# Gradle file is copied below afterward, so this generator cannot alter the release version.
subprocess.run([sys.executable, str(repo / 'integrations/original-apps/default-settings.py')], check=True)

# Keep the generated fresh-install regression expectation aligned with the screenshot preset.
defaults_test = build / 'core/src/test/kotlin/com/aslns/ambientnoise/AmbientDefaultSettingsTest.kt'
defaults_test_text = defaults_test.read_text(encoding='utf-8')
defaults_test_text = defaults_test_text.replace(
    'assertEquals(true, prefs[CrossfadeEnabledKey])',
    'assertEquals(false, prefs[CrossfadeEnabledKey])',
)
defaults_test.write_text(defaults_test_text, encoding='utf-8')

shutil.copyfile(source / 'app.gradle.kts', build / 'app/build.gradle.kts')
extra_keep_rules = source / 'proguard-rules.pro'
if extra_keep_rules.is_file():
    proguard = build / 'app/proguard-rules.pro'
    current_rules = proguard.read_text(encoding='utf-8')
    required_rules = extra_keep_rules.read_text(encoding='utf-8')
    if 'Test 17.7 verified integration entry-point keep rules.' not in current_rules:
        proguard.write_text(current_rules + '\n' + required_rules + '\n', encoding='utf-8')
shutil.copyfile(source / 'AmbioHeadOfficeClient.kt', app_src / 'AmbioHeadOfficeClient.kt')
shutil.copyfile(source / 'AmbioAnnouncementHost.kt', app_src / 'AmbioAnnouncementHost.kt')
source_ui = app_src / 'ui/musicdesign/ManualSourcePicker.kt'
source_ui.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(source / 'ManualSourcePicker.kt', source_ui)
source_picker_test = build / 'app/src/test/kotlin/echo/music/iad1tya/ui/musicdesign/ManualSourcePickerTest.kt'
source_picker_test.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(source / 'ManualSourcePickerTest.kt', source_picker_test)
shutil.copyfile(source / 'AudioResampler.kt', app_src / 'recognition/AudioResampler.kt')
resampler_test = build / 'app/src/test/kotlin/echo/music/iad1tya/recognition/AudioResamplerTest.kt'
resampler_test.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(source / 'AudioResamplerTest.kt', resampler_test)
shutil.copyfile(repo / 'integrations/original-apps/CombinedLauncherActivity.kt', launcher)

# Bound persistent caches on fresh and existing preferences while retaining the user's
# explicit no-cache setting. Image cache cap applies to both Coil disk cache paths.
app_module = build / 'app/src/main/kotlin/com/music/echo/di/AppModule.kt'
module_text = app_module.read_text(encoding='utf-8')
module_text = module_text.replace(
    '    val cacheSize = context.dataStore[MaxSongCacheSizeKey] ?: 1024',
    '    val requestedCacheSize = context.dataStore[MaxSongCacheSizeKey] ?: 200\n    val cacheSize = if (requestedCacheSize == -1) -1 else requestedCacheSize.coerceAtMost(200)',
    1,
)
app_module.write_text(module_text, encoding='utf-8')
app_file = build / 'app/src/main/kotlin/com/music/echo/App.kt'
app_text = app_file.read_text(encoding='utf-8')
app_text = app_text.replace('            }) ?: 512\n          }\n          .first()', '            }) ?: 80\n          }\n          .first()\n          .coerceAtMost(80)', 1)
app_text = app_text.replace('              }) ?: 512\n            }\n            .first()', '              }) ?: 80\n            }\n            .first()\n            .coerceAtMost(80)', 1)
app_file.write_text(app_text, encoding='utf-8')
storage_settings = build / 'app/src/main/kotlin/com/music/echo/ui/screens/settings/StorageSettings.kt'
storage_text = storage_settings.read_text(encoding='utf-8')
storage_text = storage_text.replace('rememberPreference(key = MaxImageCacheSizeKey, defaultValue = 512)', 'rememberPreference(key = MaxImageCacheSizeKey, defaultValue = 80)', 1)
storage_text = storage_text.replace('rememberPreference(key = MaxSongCacheSizeKey, defaultValue = 1024)', 'rememberPreference(key = MaxSongCacheSizeKey, defaultValue = 200)', 1)
storage_settings.write_text(storage_text, encoding='utf-8')

design = app_src / 'ui/musicdesign'
shutil.copyfile(repo / 'integrations/music-final/AmbioGlassHub.kt', design / 'AmbioGlassHub.kt')
shutil.copyfile(source / 'WatchConstructionCycle.kt', design / 'WatchConstructionCycle.kt')
construction_test = build / 'app/src/test/kotlin/echo/music/iad1tya/ui/musicdesign/WatchConstructionCycleTest.kt'
construction_test.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(source / 'WatchConstructionCycleTest.kt', construction_test)

# Stop direct, notification and shortcut launches at the Android Activity boundary before room
# setup. The room synchronization/playback/service implementation files remain untouched.
watch_activity = repo / '.ambient-build/synkplay/shared/src@android/app/SyncplayActivity.kt'
watch_text = watch_activity.read_text(encoding='utf-8')
create_marker = '    override fun onCreate(savedInstanceState: Bundle?) {\n'
create_end_marker = '        // The splash screen shows on cold starts only.'
create_start = watch_text.find(create_marker)
create_end = watch_text.find(create_end_marker, create_start)
if create_start < 0 or create_end < 0:
    raise SystemExit('SyncplayActivity onCreate insertion point changed')
create_body = '''    override fun onCreate(savedInstanceState: Bundle?) {
        // WATCH_ENTRY_LOCK_FORWARDER blocks launcher, notification, shortcut and invite entry.
        super.onCreate(savedInstanceState)
        val lockIntent = Intent().setClassName(this, "com.aslns.ambientnoise.CombinedLauncherActivity").apply {
            putExtra("ambio.show_watch_construction_notice", true)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(lockIntent)
        finish()
        return
'''
watch_text = watch_text[:create_start] + create_body + watch_text[create_end:]
old_new_intent = '''    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }'''
new_new_intent = '''    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val lockIntent = Intent().setClassName(this, "com.aslns.ambientnoise.CombinedLauncherActivity").apply {
            putExtra("ambio.show_watch_construction_notice", true)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(lockIntent)
        finish()
    }'''
if old_new_intent in watch_text:
    watch_text = watch_text.replace(old_new_intent, new_new_intent, 1)
elif 'override fun onNewIntent(intent: Intent)' not in watch_text or 'ambio.show_watch_construction_notice' not in watch_text:
    raise SystemExit('SyncplayActivity onNewIntent insertion point changed')
watch_activity.write_text(watch_text, encoding='utf-8')

lyrics = build / 'lyrics/src/main/kotlin/echo/music/iad1tya/lyrics'
shutil.copyfile(source / 'AutoLyricsRanking.kt', lyrics / 'AutoLyricsRanking.kt')
shutil.copyfile(source / 'LyricsHelper.kt', lyrics / 'LyricsHelper.kt')
test_dir = build / 'lyrics/src/test/kotlin/echo/music/iad1tya/lyrics'
test_dir.mkdir(parents=True, exist_ok=True)
shutil.copyfile(source / 'AutoLyricsRankingTest.kt', test_dir / 'AutoLyricsRankingTest.kt')

# Rank Spotify-to-YouTube matches by recording edition as well as title, artist and duration.
spotify = app_src / 'spotify/SpotifyMapper.kt'
text = spotify.read_text(encoding='utf-8')
text = text.replace('return titleScore * 0.45 + artistScore * 0.35 + durationScore * 0.20',
                    'return (titleScore * 0.45 + artistScore * 0.35 + durationScore * 0.20 - originalVersionPenalty(spotifyTitle, candidateTitle)).coerceIn(0.0, 1.0)', 1)
text = text.replace('return titleScore * 0.45 + artistScore * 0.35 + durationScore * 0.20',
                    'return (titleScore * 0.45 + artistScore * 0.35 + durationScore * 0.20 - originalVersionPenalty(precomputed.normalizedTitle, candidateTitle)).coerceIn(0.0, 1.0)', 1)
anchor = '  private fun durationScore(spotifyDurationMs: Int, candidateDurationSec: Int?): Double {'
if 'internal fun originalVersionPenalty(' not in text:
    penalty = '''  internal fun originalVersionPenalty(requestTitle: String, candidateTitle: String): Double {
    val marker = Regex("""(?i)\\b(acoustic\\s+cover|female\\s+version|male\\s+version|cover|reprise|slowed|reverb|lofi|sped\\s*up|8d|karaoke|instrumental|tribute|live|unplugged|mashup|remix|status|ringtone|nightcore|bootleg)\\b""")
    val requested = marker.find(requestTitle)?.groupValues?.getOrNull(1)?.lowercase()
    val candidate = marker.find(candidateTitle)?.groupValues?.getOrNull(1)?.lowercase()
    return when {
      candidate == null -> 0.0
      requested == candidate -> 0.0
      requested == null -> 0.58
      else -> 0.68
    }
  }

'''
    if anchor not in text: raise SystemExit('SpotifyMapper duration score anchor changed')
    text = text.replace(anchor, penalty + anchor, 1)
text = text.replace('(?:\\(|\\[|\\s[-–—]\\s|\\s)(live|remix|cover|slowed|sped\\s*up|nightcore|karaoke|8d|bootleg)(?:\\s+(?:version|edit|mix|audio))?(?:\\)|\\])?\\s*$', '\\b(acoustic\\s+cover|female\\s+version|male\\s+version|cover|reprise|slowed|reverb|lofi|sped\\s*up|8d|karaoke|instrumental|tribute|live|unplugged|mashup|remix|status|ringtone|nightcore|bootleg)\\b')
text = text.replace('requested == null -> 0.38', 'requested == null -> 0.58').replace('else -> 0.48', 'else -> 0.68')
spotify.write_text(text, encoding='utf-8')

# The add-on resolver already validates title, artist identity and duration; strengthen its
# ranking so an unrequested remix/live edit loses to a matching original without changing the
# requested-edition guard.
extension = app_src / 'extensions/ExtensionManager.kt'
text = extension.read_text(encoding='utf-8')
old = '      else if (wantQualifiers.isEmpty()) score -= gotQualifiers.size * 5'
new = '      else if (wantQualifiers.isEmpty()) score -= gotQualifiers.size * 70'
if old in text: text = text.replace(old, new, 1)
old = '        if (diffMs <= 8_000L) score += 10 else if (diffMs <= 20_000L) score += 3'
new = old + ' else if (diffMs > 45_000L) score -= 25'
# The overlay is applied on every build. Normalize any earlier duplicated clauses.
import re
text = re.sub(re.escape(old) + r'(?: else if \(diffMs > 45_000L\) score -= 25)+', new, text, count=1)
if new not in text and old in text: text = text.replace(old, new, 1)
extension.write_text(text, encoding='utf-8')

# Resolve the active audio track's linked official music-video counterpart only. No unverified
# title-search or original-audio ID fallback may replace the track artwork with a cover upload.
podcast_provider = app_src / 'podcast/PodcastVideoProvider.kt'
text = podcast_provider.read_text(encoding='utf-8')
start = text.index('  suspend fun findOfficialMusicVideoId(')
end = text.index('  suspend fun resolveVideoTracks(', start)
replacement = '''  suspend fun findOfficialMusicVideoId(title: String, artist: String, durationSeconds: Int, canonicalTrackId: String): String? =
    withContext(Dispatchers.IO) {
      if (title.isBlank() || artist.isBlank() || durationSeconds <= 0 || canonicalTrackId.isBlank()) return@withContext null
      val candidates = mutableListOf<OfficialVideoCandidate>()
      // First inspect the track's watch/next queue for the YouTube Music linked counterpart.
      runCatching { YouTube.next(com.music.innertube.models.WatchEndpoint(videoId = canonicalTrackId)).getOrNull()?.items.orEmpty() }
        .getOrDefault(emptyList()).forEach { item -> candidates += OfficialVideoCandidate(item.id,item.title,item.artists.map { it.name },item.duration,item.musicVideoType) }
      // Search is a fallback. Keep only provider-tagged OMVs with exact artist/title and close duration.
      for (query in listOf("$title $artist official music video", "$title $artist")) {
        val items = YouTube.search(query, YouTube.SearchFilter.FILTER_VIDEO).getOrNull()?.items?.filterIsInstance<SongItem>().orEmpty()
        items.forEach { item -> candidates += OfficialVideoCandidate(item.id,item.title,item.artists.map { it.name },item.duration,item.musicVideoType) }
      }
      OfficialVideoMatching.select(title, artist, durationSeconds, candidates.distinctBy { it.id })
    }

'''
text = text[:start] + replacement + text[end:]
podcast_provider.write_text(text, encoding='utf-8')
shutil.copyfile(source / 'OfficialVideoMatching.kt', app_src / 'podcast/OfficialVideoMatching.kt')
official_video_test = source / 'OfficialVideoMatchingTest.kt'
official_video_test_target = build / 'app/src/test/kotlin/com/music/echo/podcast/OfficialVideoMatchingTest.kt'
official_video_test_target.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(official_video_test, official_video_test_target)
video_screen = app_src / 'ui/screens/podcast/PodcastVideoScreen.kt'
text = video_screen.read_text(encoding='utf-8')
if 'ManualSourcePicker' not in text:
    text = text.replace('import echo.music.iad1tya.podcast.VideoTrackOption', 'import echo.music.iad1tya.podcast.VideoTrackOption\nimport echo.music.iad1tya.ui.musicdesign.ManualSourcePicker\nimport echo.music.iad1tya.ui.musicdesign.readManualSource\nimport androidx.compose.runtime.rememberCoroutineScope\nimport kotlinx.coroutines.launch')
    text = text.replace('  var isVideoReady by remember { mutableStateOf(false) }', '  var isVideoReady by remember { mutableStateOf(false) }\n  var showSourcePicker by remember { mutableStateOf(false) }\n  val videoScope = rememberCoroutineScope()')
    text = text.replace('    val targetVideoId = if (!isEpisode) {\n      PodcastVideoProvider.findOfficialMusicVideoId', '    val targetVideoId = if (!isEpisode) {\n      readManualSource(context, canonicalTrackId, true) ?: PodcastVideoProvider.findOfficialMusicVideoId')
    # expose picker launcher in the video HUD
    anchor = '          // Quality selector dropdown\n'
    picker_button = '''          Surface(onClick = { showSourcePicker = true }, shape = RoundedCornerShape(16.dp), color = Color.White.copy(alpha = 0.18f), modifier = Modifier.padding(end = 8.dp)) {
            Text("Switch Source", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
          }

'''
    if anchor not in text: raise SystemExit('Video HUD source picker insertion point changed')
    text = text.replace(anchor, picker_button + anchor, 1)
    marker = '  val videoAlpha by\n'
    source_sheet = '''  if (showSourcePicker) {
    ManualSourcePicker(title = title, artist = author, canonicalId = videoId, videoSources = true,
      onSelect = { item, isVideo ->
        showSourcePicker = false
        if (isVideo) {
          isVideoReady = false; isLoadingTracks = true; tracks = emptyList(); selectedTrack = null
          // The effect key remains the canonical song ID; resolve the explicit choice immediately.
          videoScope.launch {
            val resolved = PodcastVideoProvider.resolveVideoTracks(item.id)
            tracks = resolved; isLoadingTracks = false
            val chosen = resolved.firstOrNull { it.height == 720 } ?: resolved.firstOrNull()
            selectedTrack = chosen
            if (chosen != null) {
              val pos = exoPlayer.currentPosition
              exoPlayer.setMediaSource(buildMediaSource(context, chosen, okHttpClient)); exoPlayer.prepare()
              if (pos > 0) exoPlayer.seekTo(pos); exoPlayer.play()
            }
          }
        }
      },
      onReset = { isVideoReady = false }, onDismiss = { showSourcePicker = false })
  }

'''
    # The picker is placed in composition only; use a remembered coroutine scope for selection work.
    text = text.replace(marker, source_sheet + marker, 1)
text = text.replace('import androidx.compose.runtime.rememberCoroutineScope', 'import androidx.compose.runtime.rememberCoroutineScope\nimport kotlinx.coroutines.launch')
video_screen.write_text(text, encoding='utf-8')

# Add the song source chooser to the player menu and replace the current queue item via its exact
# selected YouTube ID. The user choice is stored against the active canonical track ID.
player_menu = app_src / 'ui/menu/PlayerMenu.kt'
text = player_menu.read_text(encoding='utf-8')
if 'ManualSourcePicker' not in text:
    text = text.replace('import com.music.echo.ui.component.SongDnaBottomSheet', 'import com.music.echo.ui.component.SongDnaBottomSheet\nimport echo.music.iad1tya.ui.musicdesign.ManualSourcePicker\nimport echo.music.iad1tya.playback.queues.YouTubeQueue\nimport com.music.innertube.models.WatchEndpoint')
    text = text.replace('  var showSongDnaDialog by rememberSaveable { mutableStateOf(false) }', '  var showSongDnaDialog by rememberSaveable { mutableStateOf(false) }\n  var showManualSourcePicker by rememberSaveable { mutableStateOf(false) }')
    marker = '  if (showSongDnaDialog) {\n'
    sheet = '''  if (showManualSourcePicker) {
    ManualSourcePicker(title = mediaMetadata.title, artist = mediaMetadata.artists.joinToString { it.name }, canonicalId = mediaMetadata.id, videoSources = false,
      onSelect = { item, video ->
        showManualSourcePicker = false
        if (!video) {
          val position = playerConnection.player.currentPosition
          playerConnection.playQueue(YouTubeQueue(WatchEndpoint(videoId = item.id, playlistId = "RDAMVM${item.id}")))
          playerConnection.player.seekTo(position)
        }
      }, onReset = { }, onDismiss = { showManualSourcePicker = false })
  }

'''
    if marker not in text: raise SystemExit('PlayerMenu modal insertion point changed')
    text = text.replace(marker, sheet + marker, 1)
    marker = '            add(\n              Material3MenuItemData(\n                title = {\n                  Text(\n                    text =\n                      stringResource(\n                        if (isInLibrary)'
    menu_item = '''            add(Material3MenuItemData(title = { Text("Switch Source") }, description = { Text("Wrong song or video?") }, onClick = { showManualSourcePicker = true }))
'''
    if marker not in text: raise SystemExit('PlayerMenu source picker menu insertion point changed')
    text = text.replace(marker, menu_item + marker, 1)
    player_menu.write_text(text, encoding='utf-8')
text = text.replace('text = "Video unavailable for this track"', 'text = "Official video unavailable · your studio audio and artwork remain available"', 1)
video_effect_start = text.find('  LaunchedEffect(videoId, title, author, mediaMetadata?.duration, isEpisode) {')
video_effect_end = text.find('  val videoAlpha by', video_effect_start)
if video_effect_start < 0 or video_effect_end < 0:
    # Generated source already contains this effect on repeat runs; preserve it unchanged.
    pass
else:
    video_effect = '''  LaunchedEffect(videoId, title, author, mediaMetadata?.duration, isEpisode) {
    exoPlayer.stop()
    exoPlayer.clearMediaItems()
    isVideoReady = false
    isLoadingTracks = true
    tracks = emptyList()
    selectedTrack = null
    val canonicalTrackId = videoId
    val targetVideoId = if (!isEpisode) {
      PodcastVideoProvider.findOfficialMusicVideoId(title, author, mediaMetadata?.duration ?: 0, canonicalTrackId)
    } else canonicalTrackId
    // Do not play the audio ID or an unverified candidate as a video. Album artwork remains visible.
    if (targetVideoId == null) { isLoadingTracks = false; return@LaunchedEffect }
    val resolved = PodcastVideoProvider.resolveVideoTracks(targetVideoId)
    tracks = resolved
    isLoadingTracks = false
    val defaultTrack = resolved.firstOrNull { it.height == 720 }
      ?: resolved.firstOrNull { it.height == 1080 }
      ?: resolved.firstOrNull()
    selectedTrack = defaultTrack
    if (defaultTrack != null) {
      val mediaSource = buildMediaSource(context, defaultTrack, okHttpClient)
      exoPlayer.setMediaSource(mediaSource)
      exoPlayer.prepare()
      val currentAudioPos = playerConnection.player.currentPosition
      if (currentAudioPos > 0) exoPlayer.seekTo(currentAudioPos)
      exoPlayer.play()
    }
  }

'''
    text = text[:video_effect_start] + video_effect + text[video_effect_end:]
    video_screen.write_text(text, encoding='utf-8')

matching_test = source / 'SpotifyMapperMatchingTest.kt'
target_test = build / 'app/src/test/kotlin/com/music/echo/spotify/SpotifyMapperMatchingTest.kt'
target_test.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(matching_test, target_test)

client_test = build / 'app/src/test/kotlin/com/music/echo/AmbioHeadOfficeClientTest.kt'
client_test.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(source / 'AmbioHeadOfficeClientTest.kt', client_test)

app = app_src / 'App.kt'
text = app.read_text(encoding='utf-8')
marker = '    if (!isMainProcess()) {\n      return\n    }\n'
if 'com.music.echo.AmbioHeadOfficeClient.start(this)' not in text:
    if marker not in text:
        raise SystemExit('App startup insertion point changed')
    text = text.replace(marker, marker + '    com.music.echo.AmbioHeadOfficeClient.start(this)\n', 1)
    app.write_text(text, encoding='utf-8')

root_host = app_src / 'ui/musicdesign/MusicRootNoticeHost.kt'
text = root_host.read_text(encoding='utf-8')
if 'AmbioAnnouncementHost()' not in text:
    old = '){MusicNoticeHost()}'
    if old not in text:
        raise SystemExit('Music notice host insertion point changed')
    root_host.write_text(text.replace(old, '){MusicNoticeHost();com.music.echo.AmbioAnnouncementHost()}', 1), encoding='utf-8')

privacy = app_src / 'ui/screens/settings/PrivacySettings.kt'
text = privacy.read_text(encoding='utf-8')
if 'shareUsage' not in text:
    marker = '  var showClearListenHistoryDialog by remember { mutableStateOf(false) }\n'
    if marker not in text:
        raise SystemExit('Privacy settings state insertion point changed')
    addition = '''  val telemetryPrefs = remember(context) { context.getSharedPreferences("ambio_head_office", android.content.Context.MODE_PRIVATE) }
  var shareUsage by remember { mutableStateOf(telemetryPrefs.getBoolean("share_usage", true)) }
'''
    text = text.replace(marker, addition + marker, 1)
    marker = '    Spacer(modifier = Modifier.height(16.dp))\n\n    Material3SettingsGroup(\n      scrollState = scrollState,\n      title = stringResource(R.string.listen_history),'
    addition = '''    Material3SettingsGroup(
      scrollState = scrollState,
      title = "AMBIO diagnostics",
      items = listOf(Material3SettingsItem(
        isHighlighted = false,
        icon = painterResource(R.drawable.history),
        title = { Text("Share anonymous usage & crash counts") },
        description = { Text("Sends an anonymous install ID, app version, Android API level, device model and active app surface. No account, contacts, advertising ID, song title, or room code is sent.") },
        trailingContent = { Switch(checked = shareUsage, onCheckedChange = { enabled -> shareUsage = enabled; telemetryPrefs.edit().putBoolean("share_usage", enabled).apply(); com.music.echo.AmbioHeadOfficeClient.setEnabled(context, enabled) }) },
        onClick = { val enabled = !shareUsage; shareUsage = enabled; telemetryPrefs.edit().putBoolean("share_usage", enabled).apply(); com.music.echo.AmbioHeadOfficeClient.setEnabled(context, enabled) },
      )),
    )
    Spacer(modifier = Modifier.height(16.dp))
'''
    if marker not in text:
        raise SystemExit('Privacy settings diagnostics insertion point changed')
    text = text.replace(marker, addition + marker, 1)
text = text.replace('No account, contacts, device ID or song title is sent.', 'No account, contacts, advertising ID, song title, or room code is sent. Device model is included for compatibility statistics.')
privacy.write_text(text, encoding='utf-8')

listen = app_src / 'listentogether/ListenTogetherClient.kt'
text = listen.read_text(encoding='utf-8')
if 'setRoom("listen", payload.roomCode)' not in text:
    marker = '          storedRoomCode = payload.roomCode\n'
    if marker not in text:
        raise SystemExit('Listen Together room join insertion point changed')
    text = text.replace(marker, marker + '          com.music.echo.AmbioHeadOfficeClient.setRoom("listen", payload.roomCode)\n', 1)
if 'setRoom("listen", null)' not in text:
    marker = '    sendMessageNoPayload(MessageTypes.LEAVE_ROOM)\n'
    if marker not in text:
        raise SystemExit('Listen Together leave insertion point changed')
    text = text.replace(marker, '    com.music.echo.AmbioHeadOfficeClient.setRoom("listen", null)\n' + marker, 1)
listen.write_text(text, encoding='utf-8')

service = app_src / 'playback/MusicService.kt'
text = service.read_text(encoding='utf-8')
if 'AmbioHeadOfficeClient.setPlayback(isPlaying)' not in text:
    marker = 'class MusicService : MediaLibraryService(), Player.Listener, PlaybackStatsListener.Callback {\n'
    if marker not in text:
        raise SystemExit('Playback status insertion point changed')
    text = text.replace(marker, marker + '  override fun onIsPlayingChanged(isPlaying: Boolean) { com.music.echo.AmbioHeadOfficeClient.setPlayback(isPlaying) }\n', 1)
    service.write_text(text, encoding='utf-8')

crash = app_src / 'utils/CrashHandler.kt'
text = crash.read_text(encoding='utf-8')
if 'AmbioHeadOfficeClient.recordCrash(applicationContext)' not in text:
    marker = '      val crashLog = buildCrashLog(throwable)\n'
    if marker not in text:
        raise SystemExit('Crash counter insertion point changed')
    text = text.replace(marker, '      com.music.echo.AmbioHeadOfficeClient.recordCrash(applicationContext)\n' + marker, 1)
    crash.write_text(text, encoding='utf-8')

# Persist manual audio choices for later standalone/radio starts. Playlist ordering is untouched.
youtube_queue = build / 'playback/src/main/kotlin/echo/music/iad1tya/playback/queues/YouTubeQueue.kt'
text = youtube_queue.read_text(encoding='utf-8')
if 'fun applyManualAudioSource(sourceId: String)' not in text:
    marker = '  private var continuation: String? = null\n'
    if marker not in text:
        raise SystemExit('YouTubeQueue manual override insertion point changed')
    addition = (
        '  val requestedStartVideoId: String? get() = endpoint.videoId\n\n'
        '  fun applyManualAudioSource(sourceId: String) {\n'
        '    val playlistId = endpoint.playlistId\n'
        '    if (playlistId != null && !playlistId.startsWith("RDAMVM")) return\n'
        '    endpoint = WatchEndpoint(videoId = sourceId, playlistId = "RDAMVM$sourceId")\n'
        '  }\n\n'
    )
    text = text.replace(marker, addition + marker, 1)
    youtube_queue.write_text(text, encoding='utf-8')

player_connection = app_src / 'playback/PlayerConnection.kt'
text = player_connection.read_text(encoding='utf-8')
if 'ambio_manual_sources' not in text:
    text = text.replace('import echo.music.iad1tya.playback.queues.Queue', 'import echo.music.iad1tya.playback.queues.Queue\nimport echo.music.iad1tya.playback.queues.YouTubeQueue', 1)
    marker = '  fun playQueue(queue: Queue) {\n'
    if marker not in text:
        raise SystemExit('PlayerConnection manual override insertion point changed')
    addition = (
        '    if (queue is YouTubeQueue) {\n'
        '      val canonicalId = queue.requestedStartVideoId\n'
        '      val manualSource = canonicalId?.let {\n'
        '        context.getSharedPreferences("ambio_manual_sources", Context.MODE_PRIVATE)\n'
        '          .getString("audio:$it", null)\n'
        '      }\n'
        '      if (!manualSource.isNullOrBlank() && manualSource != canonicalId) {\n'
        '        queue.applyManualAudioSource(manualSource)\n'
        '      }\n'
        '    }\n'
    )
    text = text.replace(marker, marker + addition, 1)
    player_connection.write_text(text, encoding='utf-8')

# Keep manual video selections keyed to the stable canonical song ID, and let Reset to Auto
# restart the keyed lookup effect. The player/provider must propagate coroutine cancellation.
video_screen = app_src / 'ui/screens/podcast/PodcastVideoScreen.kt'
text = video_screen.read_text(encoding='utf-8')
if 'var sourceResolutionRevision' not in text:
    text = text.replace('  var showSourcePicker by remember { mutableStateOf(false) }', '  var showSourcePicker by remember { mutableStateOf(false) }\n  var sourceResolutionRevision by remember { mutableStateOf(0) }', 1)
    text = text.replace('LaunchedEffect(videoId, title, author, mediaMetadata?.duration, isEpisode)', 'LaunchedEffect(videoId, title, author, mediaMetadata?.duration, isEpisode, sourceResolutionRevision)', 1)
    text = text.replace('ManualSourcePicker(title = title, artist = author, canonicalId = videoId, initialVideoTab = true,', 'ManualSourcePicker(title = title, artist = author, canonicalId = videoId, videoSources = true,', 1)
    text = text.replace('onReset = { isVideoReady = false }, onDismiss = { showSourcePicker = false })', 'onReset = { isVideoReady = false; sourceResolutionRevision++ }, onDismiss = { showSourcePicker = false })', 1)
    video_screen.write_text(text, encoding='utf-8')
text = text.replace('var sourceResolutionRevision by remember { mutableIntStateOf(0) }', 'var sourceResolutionRevision by remember { mutableStateOf(0) }')
text = text.replace('ManualSourcePicker(title = title, artist = author, canonicalId = canonicalTrackId, initialVideoTab = true,', 'ManualSourcePicker(title = title, artist = author, canonicalId = videoId, videoSources = true,')
text = text.replace('initialVideoTab = true,', 'videoSources = true,')
video_screen.write_text(text, encoding='utf-8')

provider = app_src / 'podcast/PodcastVideoProvider.kt'
text = provider.read_text(encoding='utf-8')
text = text.replace('''          YouTubeClient.VISIONOS,
          YouTubeClient.TVHTML5,
          YouTubeClient.ANDROID_VR_1_65_10,''', '''          YouTubeClient.WEB_REMIX,
          YouTubeClient.ANDROID_VR_NO_AUTH,
          YouTubeClient.IOS,
          YouTubeClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER,
          YouTubeClient.VISIONOS,
          YouTubeClient.TVHTML5,
          YouTubeClient.ANDROID_VR_1_65_10,''', 1)
text = text.replace('''        } catch (e: CancellationException) {
          throw e
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {''', '''        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {''')
text = text.replace('''      } catch (e: CancellationException) {
        throw e
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {''', '''      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {''')
if 'import kotlinx.coroutines.CancellationException' not in text:
    text = text.replace('import kotlinx.coroutines.Dispatchers', 'import kotlinx.coroutines.CancellationException\nimport kotlinx.coroutines.Dispatchers', 1)
    text = text.replace('''      runCatching { YouTube.next(com.music.innertube.models.WatchEndpoint(videoId = canonicalTrackId)).getOrNull()?.items.orEmpty() }
        .getOrDefault(emptyList()).forEach { item -> candidates += OfficialVideoCandidate(item.id,item.title,item.artists.map { it.name },item.duration,item.musicVideoType) }''', '''      val linkedItems = try {
        YouTube.next(com.music.innertube.models.WatchEndpoint(videoId = canonicalTrackId)).getOrNull()?.items.orEmpty()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        emptyList()
      }
      linkedItems.forEach { item -> candidates += OfficialVideoCandidate(item.id,item.title,item.artists.map { it.name },item.duration,item.musicVideoType) }''', 1)
    text = text.replace('''        } catch (e: Exception) {
          Timber.tag(TAG).w(e, "InnerTube failed to resolve video tracks for $videoId")
        }''', '''        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Timber.tag(TAG).w(e, "InnerTube failed to resolve video tracks for $videoId")
        }''', 1)
    text = text.replace('''        } catch (e: Exception) {
          Timber.tag(TAG).w(e, "NewPipe failed to resolve video tracks for $videoId")
        }''', '''        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Timber.tag(TAG).w(e, "NewPipe failed to resolve video tracks for $videoId")
        }''', 1)
    provider.write_text(text, encoding='utf-8')
text = provider.read_text(encoding='utf-8')
lines = text.splitlines()
seen = False
deduped = []
for line in lines:
    if line == 'import kotlinx.coroutines.CancellationException':
        if seen:
            continue
        seen = True
    deduped.append(line)
provider.write_text('\n'.join(deduped) + '\n', encoding='utf-8')

text = provider.read_text(encoding='utf-8')
text = text.replace('''          YouTubeClient.VISIONOS,
          YouTubeClient.TVHTML5,
          YouTubeClient.ANDROID_VR_1_65_10,''', '''          YouTubeClient.WEB_REMIX,
          YouTubeClient.ANDROID_VR_NO_AUTH,
          YouTubeClient.IOS,
          YouTubeClient.TVHTML5_SIMPLY_EMBEDDED_PLAYER,
          YouTubeClient.MWEB,
          YouTubeClient.VISIONOS,
          YouTubeClient.TVHTML5,
          YouTubeClient.ANDROID_VR_1_65_10,''', 1)
text = text.replace('''        } catch (e: CancellationException) {
          throw e
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {''', '''        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {''')
text = text.replace('''      } catch (e: CancellationException) {
        throw e
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {''', '''      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {''')
provider.write_text(text, encoding='utf-8')

client_model = build / 'innertube/src/main/kotlin/com/music/innertube/models/YouTubeClient.kt'
client_text = client_model.read_text(encoding='utf-8')
if 'val MWEB =' not in client_text:
    marker = '    val WEB_REMIX =\n'
    if marker not in client_text: raise SystemExit('InnerTube WEB_REMIX client insertion point changed')
    client_text = client_text.replace(marker, '''    val MWEB = YouTubeClient(
        clientName = "MWEB",
        clientVersion = "2.20260213.00.00",
        clientId = "2",
        userAgent = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36",
        osName = "Android",
        osVersion = "14",
    )

''' + marker, 1)
    client_model.write_text(client_text, encoding='utf-8')

# The app hardcodes useCronet=false, and Media3 Cronet pulls Play Services Cronet into FOSS.
# Drop the unused branch and keep the already-active OkHttp-backed stream path.
music_service = app_src / 'playback/MusicService.kt'
text = music_service.read_text(encoding='utf-8')
text = text.replace('import androidx.media3.datasource.cronet.CronetDataSource\n', '')
text = text.replace('import org.chromium.net.CronetEngine\n', '')
if 'val useCronet = false' in text:
    start = text.index('    val useCronet = false', text.index('private fun createCacheDataSource'))
    end = text.index('\n\n    return CacheDataSource.Factory()', start)
    text = text[:start] + '    val upstreamFactory =\n      com.music.echo.playback.ChunkedDataSource.Factory(createOkHttpFactory(), 1024 * 1024L)' + text[end:]
music_service.write_text(text, encoding='utf-8')

print('Applied public AMBIO Test 19 client, separate source pickers, video fallback, persistent audio choices, updater and lyrics patches.')
