"""Port the pinned Mochy lyric subsystem, preserving source headers and GPL attribution."""
from pathlib import Path
root=Path(__file__).resolve().parents[2]
origin=root/'upstream/mochy-music/app/src/main/kotlin/com/mochyy/mochymusic'
echo=root/'.ambient-build/echo'
module=echo/'lyrics/src/main/kotlin/echo/music/iad1tya'
app=echo/'app/src/main/kotlin/com/music/echo'
notice='/* Adapted for AMBIO from Mochy Music by realidkroo; GPL-3.0. Source: https://github.com/realidkroo/Mochy-Music */\n'
def adapt(s):return s.replace('com.mochyy.mochymusic','echo.music.iad1tya')
for name in ['LyricsEntry.kt','LyricsUtils.kt','HangulReading.kt','Fft.kt','VocalActivity.kt','AudioFingerprint.kt','LyricsAligner.kt','CaptionAligner.kt','SongVideoMap.kt','EmbeddedLyrics.kt','EmbeddedLyricsFile.kt']:
 text=adapt((origin/'lyrics'/name).read_text(encoding='utf-8')).replace('internal class ','class ').replace('internal object ','object ')
 if name=='VocalActivity.kt': text=text.replace('inline fun ', 'fun ')
 if name=='LyricsUtils.kt':
  text=text.replace('object LyricsUtils {','object LyricsUtils {\n    fun hasSyncedLyrics(lyrics:String):Boolean = syncKind(lyrics) >= SyncKind.LINE')
 (module/'lyrics'/name).write_text(notice+text,encoding='utf-8')
# Keep the audio decoder with its caller in the app module; it uses the existing Media3 data source.
for folder,name in [('lyrics','LyricsAutoSync.kt'),('playback/audio','StreamPcmDecoder.kt')]:
 target=app/folder/name;target.parent.mkdir(parents=True,exist_ok=True)
 target.write_text(notice+adapt((origin/folder/name).read_text(encoding='utf-8')),encoding='utf-8')
print('Pinned Mochy parser/model, embedded lyric reader and audio alignment core ported.')

p=module/'module/catalog/CaptionCue.kt';p.parent.mkdir(parents=True,exist_ok=True)
p.write_text(notice+'package echo.music.iad1tya.module.catalog\ndata class CaptionCue(val startMs:Long,val endMs:Long,val text:String)\n',encoding='utf-8')

# Bring over Mochy's leaf rendering files as-is apart from package adaptation.
for folder,names in [('ui/player',['LyricsGlowLine.kt','LyricsInterludeDots.kt','LyricsSoftLight.kt','LyricsStagger.kt','LyricsSteadyWrap.kt']),('ui/component',['AgslShader.kt']),('ui/utils',['AnimateOnChange.kt'])]:
 for name in names:
  target=app/folder/name;target.parent.mkdir(parents=True,exist_ok=True)
  target.write_text(notice+adapt((origin/folder/name).read_text(encoding='utf-8')),encoding='utf-8')
source=(origin/'ui/component/GlassKit.kt').read_text(encoding='utf-8')
body=source[source.rfind('@RequiresApi',0,source.index('private fun damageNode(')):source.index('fun Modifier.glassRoot(')]
p=app/'ui/component/MochyDamageBoundary.kt'
p.write_text(notice+"package echo.music.iad1tya.ui.component\nimport android.os.Build\nimport android.graphics.RenderNode\nimport androidx.annotation.RequiresApi\nimport androidx.compose.ui.Modifier\nimport androidx.compose.ui.draw.drawWithCache\nimport androidx.compose.ui.graphics.Canvas\nimport androidx.compose.ui.graphics.nativeCanvas\nimport androidx.compose.ui.graphics.graphicsLayer\n"+body,encoding='utf-8')

p=app/'ui/player/LyricsSoftLight.kt';s=p.read_text(encoding='utf-8').replace('PlayerBackgroundStyle.COVER_GRADIENT','PlayerBackgroundStyle.GRADIENT').replace('PlayerBackgroundStyle.AMBIENT','PlayerBackgroundStyle.GLOW_ANIMATED');p.write_text(s,encoding='utf-8')
p=app/'ui/player/LyricsGlowLine.kt';s=p.read_text(encoding='utf-8').replace('echo.music.iad1tya.ui.utils.AppMotion.elementBlur','true');p.write_text(s,encoding='utf-8')
p=app/'ui/player/MochyLyricsMotion.kt';p.write_text('''package echo.music.iad1tya.ui.player
import androidx.compose.ui.unit.dp
internal val LyricsHeaderArtX=36.dp
internal const val LyricsRecenterDurationMs=950
internal val LyricsRecenterEasing=androidx.compose.animation.core.CubicBezierEasing(0.5f,0.45f,0f,1f)
internal val LyricsSmoothRecenterEasing=androidx.compose.animation.core.CubicBezierEasing(0.42f,0f,0.16f,1f)
''',encoding='utf-8')
p=module/'constants/MochyLyricsPreferences.kt';p.parent.mkdir(parents=True,exist_ok=True)
p.write_text('''package echo.music.iad1tya.constants
import androidx.datastore.preferences.core.stringPreferencesKey
val MochyLyricsMotionStyleKey=stringPreferencesKey("mochyLyricsMotionStyle")
enum class LyricsMotionStyle(val displayName:String,val description:String,val risesWords:Boolean,val shaded:Boolean) {
 MOTION("Style 1","Words rise as they are sung",true,true),
 LEGACY("Style 2","Original wave across the sung letters",false,true),
 BORING("Simple rise","Word rise without shader glow",true,false),
 PLAIN("Simple sweep","Colour sweep without shader glow",false,false);
 val withoutShader:LyricsMotionStyle get()=if(risesWords)BORING else PLAIN
}
''',encoding='utf-8')

# Adapt the existing sheet entry point to Mochy's actual word renderer. Keep AMBIO's
# database, source picker and selection callbacks while the full sheet is migrated.
p=app/'ui/component/Lyrics.kt'
s=p.read_text(encoding='utf-8')
if '            MetroLyricsLine(' in s:
 start=s.index('            MetroLyricsLine(')
 end=s.index('              onClick = {',start)
 s=s[:start]+"""            echo.music.iad1tya.ui.player.LyricsGlowLine(
               entry = item,
               state = when {
                 !isSynced -> echo.music.iad1tya.ui.player.LyricsLineState.DEFAULT
                 isActiveLine -> echo.music.iad1tya.ui.player.LyricsLineState.ACTIVE
                 index < displayedCurrentLineIndex -> echo.music.iad1tya.ui.player.LyricsLineState.PAST
                 else -> echo.music.iad1tya.ui.player.LyricsLineState.UPCOMING
               },
               blurStage = if (isActiveLine || !isSynced) 0 else kotlin.math.abs(index-displayedCurrentLineIndex).coerceAtMost(2),
               positionProvider = { (sliderPositionProvider() ?: playerConnection.player.currentPosition) + lyricsOffset },
               accentColor = expressiveAccent,
               suppressEffects = isSelectionModeActive,
 """+s[end:]
 p.write_text(s,encoding='utf-8')


# Keep audio analysis owned by the music service, off the UI and playback thread.
p=echo/'core/src/main/kotlin/echo/music/iad1tya/db/DatabaseDao.kt'
s=p.read_text(encoding='utf-8')
if 'fun updateLyricsOffset(' not in s:
 marker='  fun song(songId: String?): Flow<Song?>'
 pos=s.index(marker)
 # Add the new query after the existing declaration, leaving its annotation intact.
 pos+=len(marker)
 s=s[:pos]+'\n\n  @Query("UPDATE song SET lyricsOffset = :offsetMs WHERE id = :songId")\n  fun updateLyricsOffset(songId: String, offsetMs: Int)\n'+s[pos:]
 p.write_text(s,encoding='utf-8')
p=app/'playback/MusicService.kt';s=p.read_text(encoding='utf-8')
if 'val lyricsAutoSync by lazy' not in s:
 block=(origin/'playback/MusicService.kt').read_text(encoding='utf-8')
 block=adapt(block[block.index('    private var lyricsAutoSyncInit'):block.index('    // auto offset listens')])
 block=block.replace('onUnwatchedResult = ::announceLyricsSync','onUnwatchedResult = {}').replace('val (uri, key) = lyricsAudioSource(item)','val uri = item.localConfiguration?.uri ?: android.net.Uri.parse(item.mediaId)\n        val key = item.mediaId')
 s=s.replace('  private val analysisDataSourceFactory',block+'\n  private val analysisDataSourceFactory',1)
 s=s.replace('  override fun onDestroy() {','  override fun onDestroy() {\n    if (lyricsAutoSyncInit) lyricsAutoSync.release()',1)
 p.write_text(s,encoding='utf-8')

# Run upstream's timing/parsing regression suite against the adapted core.
for name in ['LyricsUtilsTest.kt','LyricsAutoSyncTest.kt','HangulReadingTest.kt','CaptionAlignerTest.kt','AudioMatcherTest.kt']:
 src=root/'upstream/mochy-music/app/src/test/kotlin/com/mochyy/mochymusic/lyrics'/name
 if src.exists():
  dst=echo/'lyrics/src/test/kotlin/echo/music/iad1tya/lyrics'/name
  dst.parent.mkdir(parents=True,exist_ok=True)
  dst.write_text(notice+adapt(src.read_text(encoding='utf-8')),encoding='utf-8')

p=app/'ui/menu/LyricsMenu.kt';s=p.read_text(encoding='utf-8')
if 'Listen and align lyrics' not in s:
 s=s.replace('  val database = LocalDatabase.current','  val database = LocalDatabase.current\n  val mochyPlayer = echo.music.iad1tya.LocalPlayerConnection.current',1)
 marker='            add(\n              Material3MenuItemData(\n                title = { Text(stringResource(R.string.lyrics_offset)) },'
 addition="""            add(
              Material3MenuItemData(
                title = { Text("Listen and align lyrics") },
                icon = { Icon(painter = painterResource(R.drawable.sync), contentDescription = null) },
                onClick = {
                  val raw = lyricsProvider()?.lyrics
                  if (!raw.isNullOrBlank()) {
                    val entries = echo.music.iad1tya.lyrics.LyricsUtils.parseLyrics(raw)
                    mochyPlayer?.service?.autoSyncLyrics(entries, songProvider()?.lyricsOffset ?: 0)
                    Toast.makeText(context, "Listening to align lyrics. This may take a moment.", Toast.LENGTH_LONG).show()
                  }
                  onDismiss()
                },
              ),
            )

"""
 s=s.replace(marker,addition+marker,1)
 p.write_text(s,encoding='utf-8')

# Pure retiming is shared by the alignment tests; app-specific video lookup is
# integrated separately rather than importing Mochy's module runtime.
raw=(origin/'lyrics/VideoLyricsSync.kt').read_text(encoding='utf-8')
body=raw[raw.index('    internal fun retime('):raw.index('    private val VideoTimedProviders')]
(module/'lyrics/VideoLyricsSync.kt').write_text(notice+'package echo.music.iad1tya.lyrics\nimport java.util.Locale\nobject VideoLyricsSync {\n'+body+'    private const val MaxLrcMs = 100 * 60_000L\n}\n',encoding='utf-8')

# Port Mochy's complete candidate scoring and shared lookup cache, adapting only
# AMBIO's existing provider registry and media model boundaries.
p=module/'lyrics/LyricsHelper.kt'
s=adapt((origin/'lyrics/LyricsHelper.kt').read_text(encoding='utf-8'))
s=s.replace('import echo.music.iad1tya.constants.LyricsOrderOverrideKey','import echo.music.iad1tya.playback.LyricsWithProvider\nimport echo.music.iad1tya.utils.get\nimport echo.music.iad1tya.constants.MochyLyricsOrderOverrideKey')
s=s.replace('[LyricsOrderOverrideKey]','[MochyLyricsOrderOverrideKey]')
a=s.index('    private suspend fun resolveLyricsProviders()')
b=s.index('    // the app behaviour switch',a)
s=s[:a]+"""    private suspend fun resolveLyricsProviders(): List<LyricsProvider> {
        val order = context.dataStore[LyricsProviderOrderKey].orEmpty()
        return LyricsProviderRegistry.orderedProviderNames(order)
            .mapNotNull(LyricsProviderRegistry::getProviderByName)
            .filter { it.isEnabled(context) }
    }

"""+s[b:]
a=s.index('        mediaMetadata.localUri?.let')
b=s.index('        // offline mode',a)
s=s[:a]+s[b:]
s=s.replace('!echo.music.iad1tya.utils.OfflineMode.isOn && ', '').replace(' || echo.music.iad1tya.utils.OfflineMode.isOn','')
s=s.replace('        echo.music.iad1tya.modules.graph.ProviderStats.record(echo.music.iad1tya.modules.graph.Slot.Lyrics, provider.name, found)','')
s=s[:s.index('data class LyricsWithProvider(')]
p.write_text(notice+s,encoding='utf-8')
p=module/'lyrics/LyricsProviderRegistry.kt';s=p.read_text(encoding='utf-8')
if 'fun isLastResort(' not in s:
 s=s.replace('object LyricsProviderRegistry {','object LyricsProviderRegistry {\n  fun isLastResort(name:String) = name == "YouTubeSubtitle"\n')
 p.write_text(s,encoding='utf-8')
p=module/'constants/MochyLyricsPreferences.kt';s=p.read_text(encoding='utf-8')
s+='\nval MochyLyricsOrderOverrideKey=androidx.datastore.preferences.core.booleanPreferencesKey("mochyLyricsOrderOverride")\n'
p.write_text(s,encoding='utf-8')

# Bind the ported renderer to per-line readings and the user's motion choice.
p=app/'ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8')
if 'val mochyMotionStyle by' not in s:
 s=s.replace('  val lyricsTextSize = 34f','  val mochyMotionStyle by rememberEnumPreference(echo.music.iad1tya.constants.MochyLyricsMotionStyleKey, echo.music.iad1tya.constants.LyricsMotionStyle.MOTION)\n  val lyricsTextSize = 34f',1)
 marker='            echo.music.iad1tya.ui.player.LyricsGlowLine('
 s=s.replace(marker,'            val mochyReading by item.romanizedTextFlow.collectAsState()\n            val mochyTranslation by item.translatedTextFlow.collectAsState()\n            val mochyRuby by item.rubyFlow.collectAsState()\n'+marker,1)
 s=s.replace('              accentColor = expressiveAccent,','              accentColor = expressiveAccent,\n               subLine = mochyReading.takeIf { currentSongRomanize },\n               translation = mochyTranslation.takeIf { hasActiveTranslations },\n               ruby = mochyRuby.takeIf { currentSongRomanize },\n               motionStyle = mochyMotionStyle,',1)
 p.write_text(s,encoding='utf-8')

p=app/'ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8')
if 'subLine = mochyReading' not in s:
 s=s.replace('              accentColor = expressiveAccent,','              accentColor = expressiveAccent,\n              subLine = mochyReading.takeIf { currentSongRomanize },\n              translation = mochyTranslation.takeIf { hasActiveTranslations },\n              ruby = mochyRuby.takeIf { currentSongRomanize },\n              motionStyle = mochyMotionStyle,',1)
 p.write_text(s,encoding='utf-8')

p=app/'ui/player/MochyLyricsTools.kt'
p.write_text((root/'integrations/original-apps/brand/MochyLyricsTools.kt').read_text(encoding='utf-8'),encoding='utf-8')
p=app/'ui/menu/LyricsMenu.kt';s=p.read_text(encoding='utf-8')
if 'echo.music.iad1tya.ui.player.MochyLyricsTools()' not in s:
 marker='    item {\n      Material3MenuGroup('
 s=s.replace(marker,'    item { echo.music.iad1tya.ui.player.MochyLyricsTools() }\n\n'+marker,1)
 # Remain in the sheet so analysis progress and its result can be read.
 start=s.index('title = { Text("Listen and align lyrics") }')
 end=s.index('            add(',start)
 fragment=s[start:end].replace('                  onDismiss()','')
 s=s[:start]+fragment+s[end:]
 p.write_text(s,encoding='utf-8')

# Do not persist an offline lookup as a negative result. The enclosing database
# query can safely return without changing an existing lyric row.
for path in app.rglob('*.kt'):
 text=path.read_text(encoding='utf-8')
 import re
 pattern=r'(database\.query\s*\{\s*)(upsert\(\s*LyricsEntity\(\s*(?:id\s*=\s*)?(?:mediaMetadata|metadata)\.id,?\s*(?:lyrics\s*=\s*)?([A-Za-z]+)\.lyrics)'
 def guard(m):
  return m.group(1)+'if ('+m.group(3)+'.providerName == echo.music.iad1tya.lyrics.LyricsHelper.NoConnectionProvider) return@query\n            '+m.group(2)
 updated=re.sub(pattern,guard,text)
 if path.name=='LyricsMenuViewModel.kt':
  updated=updated.replace('lyricsHelper.getLyrics(mediaMetadata)', 'lyricsHelper.getLyrics(mediaMetadata, forceRefresh = true)')
  updated=updated.replace('      upsert(\n        LyricsEntity(', '      if (lyricsWithProvider.providerName == echo.music.iad1tya.lyrics.LyricsHelper.NoConnectionProvider) return@query\n      upsert(\n        LyricsEntity(',1) if 'NoConnectionProvider' not in updated else updated
 if updated!=text: path.write_text(updated,encoding='utf-8')

# Translation engine port; platform catalog caption discovery is a separate adapter.
for folder,name in [('lyrics','GoogleTranslateEngine.kt'),('api','TranslationProviders.kt')]:
 target=module/folder/name;target.parent.mkdir(parents=True,exist_ok=True)
 text=adapt((origin/folder/name).read_text(encoding='utf-8'))
 text=text.replace('            engine { preconfigured = echo.music.iad1tya.utils.AppProxy.sharedClient }','')
 target.write_text(notice+text,encoding='utf-8')
p=module/'lyrics/LyricsTranslationHelper.kt'
s=adapt((origin/'lyrics/LyricsTranslationHelper.kt').read_text(encoding='utf-8'))
a=s.index('    /** shows the video')
b=s.index('    // launches a translation job',a)
s=s[:a]+s[b:]
s=s.replace('echo.music.iad1tya.R.string.', 'com.music.echo.lyrics.R.string.')
s=s.replace('object LyricsTranslationHelper {','object LyricsTranslationHelper {\n    fun setErrorStatus(message:String) { _status.value = TranslationStatus.Error(message) }')
p.write_text(notice+s,encoding='utf-8')

for name in ['OpenRouterService.kt','OpenRouterStreamingService.kt']:
 text=adapt((origin/'api'/name).read_text(encoding='utf-8'))
 text='\n'.join(line for line in text.splitlines() if 'echo.music.iad1tya.utils.AppProxy.' not in line)+'\n'
 (module/'api'/name).write_text(notice+text,encoding='utf-8')

p=module/'api/OpenRouterService.kt';s=p.read_text(encoding='utf-8')
s=s.replace('object OpenRouterService {', 'object OpenRouterService {\n    fun isUrlSafe(raw:String):Boolean = raw.toHttpUrlOrNull()?.let(TranslationProviders::allowsUrl) ?: false')
p.write_text(s,encoding='utf-8')

# Mochy rejects redirects rather than following them without credentials.
p=echo/'lyrics/src/test/kotlin/echo/music/iad1tya/api/AimlApiPresetTest.kt';s=p.read_text(encoding='utf-8')
s=s.replace('    assertEquals(translatedLines, result.getOrThrow())\n    assertTrue(redirectedHit.get())', '    assertTrue(result.isFailure)\n    assertFalse(redirectedHit.get())')
s=s.replace('    assertTrue(redirectedHit.get())','    assertFalse(redirectedHit.get())')
s=s.replace('    assertEquals(\n      translatedLines,\n      (chunks.last() as OpenRouterStreamingService.StreamChunk.Complete).translatedLines,\n    )', '    assertTrue(chunks.last() is OpenRouterStreamingService.StreamChunk.Error)')
if 'import org.junit.Assert.assertFalse' not in s: s=s.replace('import org.junit.Test','import org.junit.Assert.assertFalse\nimport org.junit.Test')
p.write_text(s,encoding='utf-8')

p=module/'lyrics/LyricsTranslationHelper.kt';s=p.read_text(encoding='utf-8').replace('data object Translating : TranslationStatus()', 'data object Translating : TranslationStatus() { val logs:List<String> get()=emptyList() }');p.write_text(s,encoding='utf-8')
p=module/'api/OpenRouterService.kt';s=p.read_text(encoding='utf-8')
s=s.replace('object OpenRouterService {','object OpenRouterService {\n    suspend fun testConnection(baseUrl:String,apiKey:String,model:String):Result<String> = withContext(Dispatchers.IO) {\n        val url=baseUrl.ifBlank { "https://openrouter.ai/api/v1/chat/completions" }\n        if(!isUrlSafe(url)) return@withContext Result.failure(SecurityException("Invalid endpoint"))\n        runCatching {\n            val payload=JSONObject().put("model",model).put("max_tokens",10)\n                .put("messages",JSONArray().put(JSONObject().put("role","user").put("content","ping")))\n            val request=Request.Builder().url(url).header("Authorization","Bearer $apiKey").post(payload.toString().toRequestBody(JSON)).build()\n            client.newCall(request).execute().use { response ->\n                check(response.isSuccessful) { "HTTP ${response.code}" }\n                "Connection OK"\n            }\n        }\n    }\n',1)
p.write_text(s,encoding='utf-8')

p=app/'ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8')
if 'val mochyReducedMotion' not in s:
 s=s.replace('  val mochyMotionStyle by',"""  val mochyReducedMotion = remember(context) {
    (context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.isLowRamDevice == true ||
      android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
  }
  val mochyMotionStyle by""",1)
 s=s.replace('blurStage = if (isActiveLine || !isSynced)', 'blurStage = if (mochyReducedMotion || isActiveLine || !isSynced)')
 s=s.replace('motionStyle = mochyMotionStyle,','motionStyle = if(mochyReducedMotion) mochyMotionStyle.withoutShader else mochyMotionStyle,\n              highBloom = !mochyReducedMotion,')
 p.write_text(s,encoding='utf-8')

# Match Mochy's keyless translation fallback without changing the global AI preset.
p=module/'lyrics/LyricsTranslationHelper.kt';s=p.read_text(encoding='utf-8')
marker='        translationJob?.cancel()\n        // each preset'
s=s.replace(marker,"""        if(provider == "Google" || (apiKey.isBlank() && deeplApiKey.isBlank())) {
            translateWithGoogle(lyrics,targetLanguage,mode,scope=scope,songId=songId,database=database)
            return
        }
"""+marker,1)
p.write_text(s,encoding='utf-8')
p=app/'ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8')
s=s.replace('          effectiveApiKey.isNotBlank() &&','          true &&').replace('showLyrics && lines.isNotEmpty() && effectiveApiKey.isNotBlank()', 'showLyrics && lines.isNotEmpty()')
p.write_text(s,encoding='utf-8')
p=app/'ui/menu/LyricsMenu.kt';s=p.read_text(encoding='utf-8')
s=s.replace('  val hasApiKey =\n    if (aiProvider == "DeepL") deeplApiKey.isNotBlank() else openRouterApiKey.isNotBlank()', '  val hasApiKey = true // Google fallback does not require a listener API key')
s=s.replace('      lyricsEntity?.let(::delete)\n      val lyricsWithProvider', '      val lyricsWithProvider') if False else s
p.write_text(s,encoding='utf-8')
p=app/'viewmodels/LyricsMenuViewModel.kt';s=p.read_text(encoding='utf-8')
s=s.replace('      lyricsEntity?.let(::delete)\n', '')
s=s.replace('      upsert(\n        LyricsEntity(', '      lyricsEntity?.let(::delete)\n      upsert(\n        LyricsEntity(',1)
p.write_text(s,encoding='utf-8')

p=app/'ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8')
a=s.index('            echo.music.iad1tya.ui.player.LyricsGlowLine(');b=s.index('              onClick = {',a)
seen=set();clean=[]
for line in s[a:b].splitlines():
 key=line.strip().split(' = ',1)[0]
 if key in {'subLine','translation','ruby','motionStyle','highBloom'}:
  if key in seen: continue
  seen.add(key)
 clean.append(line)
s=s[:a]+'\n'.join(clean)+'\n'+s[b:]
p.write_text(s,encoding='utf-8')

p=app/'ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8').replace('motionStyle = mochyMotionStyle,','motionStyle = if(mochyReducedMotion) mochyMotionStyle.withoutShader else mochyMotionStyle,');p.write_text(s,encoding='utf-8')

p=module/'lyrics/LyricsHelper.kt';s=p.read_text(encoding='utf-8').replace('val cacheKey = "$songArtists-$songTitle".replace(" ", "")', 'val cacheKey = "$mediaId|$duration|$songArtists|$songTitle"');p.write_text(s,encoding='utf-8')
