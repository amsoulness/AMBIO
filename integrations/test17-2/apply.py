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
shutil.copyfile(source / 'AmbioHeadOfficeClient.kt', app_src / 'AmbioHeadOfficeClient.kt')
shutil.copyfile(source / 'AmbioAnnouncementHost.kt', app_src / 'AmbioAnnouncementHost.kt')
shutil.copyfile(source / 'AudioResampler.kt', app_src / 'recognition/AudioResampler.kt')
resampler_test = build / 'app/src/test/kotlin/echo/music/iad1tya/recognition/AudioResamplerTest.kt'
resampler_test.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(source / 'AudioResamplerTest.kt', resampler_test)
shutil.copyfile(repo / 'integrations/original-apps/CombinedLauncherActivity.kt', launcher)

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
    val marker = Regex("""(?i)(?:\\(|\\[|\\s[-–—]\\s|\\s)(live|remix|cover|slowed|sped\\s*up|nightcore|karaoke|8d|bootleg)(?:\\s+(?:version|edit|mix|audio))?(?:\\)|\\])?\\s*$""")
    val requested = marker.find(requestTitle)?.groupValues?.getOrNull(1)?.lowercase()
    val candidate = marker.find(candidateTitle)?.groupValues?.getOrNull(1)?.lowercase()
    return when {
      candidate == null -> 0.0
      requested == candidate -> 0.0
      requested == null -> 0.38
      else -> 0.48
    }
  }

'''
    if anchor not in text: raise SystemExit('SpotifyMapper duration score anchor changed')
    text = text.replace(anchor, penalty + anchor, 1)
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
new = '        if (diffMs <= 8_000L) score += 10 else if (diffMs <= 20_000L) score += 3 else if (diffMs > 45_000L) score -= 25'
if old in text: text = text.replace(old, new, 1)
extension.write_text(text, encoding='utf-8')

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

print('Applied public AMBIO Test 17.4 client, updater version, Watch entry lock, recording matching and strict lyrics ranking patches.')
