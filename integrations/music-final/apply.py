from pathlib import Path
import shutil,re
root=Path(__file__).resolve().parents[2];here=Path(__file__).parent;echo=root/'.ambient-build/echo';base=echo/'app/src/main/kotlin/com/music/echo';design=echo/'app/src/main/kotlin/echo/music/iad1tya/ui/musicdesign'
design.mkdir(parents=True,exist_ok=True)
def edit(p,fn):
 if not p.exists(): return
 s=p.read_text(encoding='utf-8');p.write_text(fn(s),encoding='utf-8')
for name in ['MusicProviderManager','MusicAnime','MusicTransitions','MusicNotices','SafeVolumeRamp','AmbioVersionComparator','AmbioReleaseSource','ListenGlass','AmbioAnimatedAnimeArt','AnimeMotionPolicy','AmbioGlassHub','ObsidianGlass','MusicMiniProgress']:
 shutil.copyfile(here/(name+'.kt'),design/(name+'.kt'))
for name in ['AmbioCreatorHub','AmbioPillFeedback','ReleaseMetadata']:
    source=here/(name+'.kt')
    if source.exists(): shutil.copyfile(source,design/(name+'.kt'))
edit(design/'ListenGlass.kt',lambda s:s.replace('StableMusicArtwork(artwork,title,false,Modifier.size(64.dp))','coil3.compose.AsyncImage(model=artwork,contentDescription=title,modifier=Modifier.size(64.dp),contentScale=androidx.compose.ui.layout.ContentScale.Crop)'))
lyrics=echo/'lyrics/src/main/kotlin/echo/music/iad1tya/lyrics'
for name in ['ProviderPolicy','MusicProviderPrefs','AlignedTranslation','GoogleTranslateEngine']:
 shutil.copyfile(here/(name+'.kt'),lyrics/(name+'.kt'))
resources=echo/'app/src/main/res/drawable-nodpi';resources.mkdir(exist_ok=True)
for p in (here/'assets').glob('*.webp'):shutil.copyfile(p,resources/p.name)

def quick(s):
 s=s.replace('Text("Timing · Source")','Text("Timing")')
 a=s.find('   DropdownMenuItem(text={Text("Choose lyric source")}')
 if a>=0:
  b=s.index('\n   })',a)+len('\n   })');s=s[:a]+s[b:]
 return s
edit(design/'AmbioLyricControls.kt',quick)
edit(base/'ui/menu/LyricsMenu.kt',lambda s:s.replace('    item { echo.music.iad1tya.ui.player.MochyLyricsTools() }','    item { echo.music.iad1tya.ui.musicdesign.MusicProviderManager(perTrack=true) }\n    item { echo.music.iad1tya.ui.player.MochyLyricsTools() }') if 'MusicProviderManager(' not in s else s)
def content(s):
 if 'MusicProviderManager()' not in s:
  i=s.index('    Material3SettingsGroup(',s.index('val scrollState'))
  s=s[:i]+'    echo.music.iad1tya.ui.musicdesign.MusicProviderManager()\n'+s[i:]
 return s
edit(base/'ui/screens/settings/ContentSettings.kt',content)

def helper(s):
 s=s.replace('LyricsProviderRegistry.orderedProviderNames(order)','MusicProviderPrefs.order(context,order)')
 s=s.replace('.filter { it.isEnabled(context) }','.filter { MusicProviderPrefs.enabled(context,it) }')
 s=s.replace('if (!provider.isEnabled(context)) return null','if (!MusicProviderPrefs.enabled(context,provider)) return null')
 if 'musicProviderSignature:' not in s:
  s=s.replace('private var currentLyricsJob: Job? = null','private var currentLyricsJob: Job? = null\n    private var musicProviderSignature:String?=null')
  s=s.replace('        val id = mediaMetadata.id\n        if (forceRefresh)', '        val signature=MusicProviderPrefs.signature(context)\n        if(signature!=musicProviderSignature){bestCache.evictAll();cache.evictAll();musicProviderSignature=signature}\n        val id = mediaMetadata.id\n        if (forceRefresh)',1)
 a=s.find('        // AMBIO LyricsPlus priority:')
 if a>=0:
  b=s.index('    // one provider',a)
  s=s[:a]+'''        val providers = resolveLyricsProviders()
        var plainFallback:LyricsWithProvider?=null
        for((index,provider) in providers.withIndex()) {
            val candidate=fetchCandidate(mediaMetadata,provider,index)?:continue
            if(candidate.sync>=LyricsUtils.SyncKind.LINE)return LyricsWithProvider(candidate.lyrics,candidate.providerName).also {bestCache.put(mediaMetadata.id,it)}
            if(plainFallback==null)plainFallback=LyricsWithProvider(candidate.lyrics,candidate.providerName)
        }
        return plainFallback?.also {bestCache.put(mediaMetadata.id,it)} ?: LyricsWithProvider(LYRICS_NOT_FOUND,"Unknown")
    }

'''+s[b:]
 if 'YouLyPlus.preferredSources=' not in s:
  s=s.replace('        val lyrics = try {','        com.music.youlyplus.YouLyPlus.preferredSources=MusicProviderPrefs.prefs(context).getString("sources","apple,lyricsplus,spotify,qq,musixmatch").orEmpty()\n        val lyrics = try {',1)
 return s
edit(lyrics/'LyricsHelper.kt',helper)
p=echo/'youlyplus/src/main/kotlin/com/music/youlyplus/YouLyPlus.kt'
edit(p,lambda s:s.replace('  /** Mirror of', '  @Volatile var preferredSources:String="apple,lyricsplus,spotify,qq,musixmatch"\n\n  /** Mirror of',1).replace('        parameter("title", title)','        parameter("source", preferredSources)\n        header("X-Client-Package","AMBIO <https://github.com/amsoulness/AMBIO>")\n        parameter("title", title)',1).replace('import io.ktor.client.request.get','import io.ktor.client.request.header\nimport io.ktor.client.request.get',1) if 'var preferredSources:' not in s else s)

def translate(s):
 if 'GoogleTranslateEngine.clearCache()' not in s:s=s.replace('translationCache.clear()','translationCache.clear()\n        GoogleTranslateEngine.clearCache()')
 s=s.replace('cached.size >= nonEmptyEntries.size','cached.size == nonEmptyEntries.size && cached.none {it.isBlank()}')
 s=s.replace('cachedTranslations.size >= nonEmptyEntries.size','cachedTranslations.size == nonEmptyEntries.size && cachedTranslations.none {it.isBlank()}')
 if 'translatedLines.any {it.isBlank()}' not in s:
  s=s.replace('result.onSuccess { translatedLines ->','result.onSuccess { translatedLines ->\n                    if(translatedLines.size!=nonEmptyEntries.size || translatedLines.any {it.isBlank()}) {\n                        translateWithGoogle(lyrics,targetLanguage,mode,scope=scope,songId=songId,database=database)\n                        return@onSuccess\n                    }',1)
 if 'romanize = mode.contains' not in s:s=s.replace('sourceLanguage = sourceLanguage.ifBlank { "auto" },','sourceLanguage = sourceLanguage.ifBlank { "auto" },\n                romanize = mode.contains("roman",true) || mode.contains("translit",true),',1)
 s=s.replace('if (translated == null) {','if (translated == null || translated.size!=indexed.size || translated.any {it.isBlank()}) {',1)
 return s
edit(lyrics/'LyricsTranslationHelper.kt',translate)
edit(base/'ui/component/Lyrics.kt',lambda s:s.replace('rememberPreference(TranslateLanguageKey, "en")','rememberPreference(TranslateLanguageKey, java.util.Locale.getDefault().language)'))

def theme(s):
 if 'rememberAnimeConfig()' not in s:
  s=s.replace('  val context = LocalContext.current','  val anime=echo.music.iad1tya.ui.musicdesign.rememberAnimeConfig()\n  val animeSeed=when(anime.vibe){"Sakura Glass"->Color(0xFFE7A8C8);"Midnight Cyber"->Color(0xFF45C7E8);else->Color(0xFFAA72FF)}\n  val context = LocalContext.current',1).replace('seedColor = themeColor,','seedColor = if(anime.intensity=="Off")themeColor else animeSeed,',1)
 s=s.replace('content = { echo.music.iad1tya.ui.musicdesign.MusicArtworkRoot(content) },','content = { echo.music.iad1tya.ui.musicdesign.MusicArtworkRoot { androidx.compose.foundation.layout.Box { content();echo.music.iad1tya.ui.musicdesign.MusicNoticeHost() } } },')
 return s
edit(base/'ui/theme/Theme.kt',theme)
edit(base/'ui/screens/settings/AppearanceSettings.kt',lambda s:s.replace('    echo.music.iad1tya.ui.musicdesign.MusicAtmosphereSettings()','    echo.music.iad1tya.ui.musicdesign.MusicAtmosphereSettings()\n    echo.music.iad1tya.ui.musicdesign.MusicAnimeSettings()') if 'MusicAnimeSettings()' not in s else s)
edit(base/'ui/screens/settings/PlayerSettings.kt',lambda s:s.replace('    var showCrossfadeBetaDialog', '    echo.music.iad1tya.ui.musicdesign.MusicTransitionSettings()\n    var showCrossfadeBetaDialog',1) if 'MusicTransitionSettings()' not in s else s)
edit(base/'ui/screens/settings/SettingsScreen.kt',lambda s:s.replace('    TextField(\n      value = searchQuery,','    echo.music.iad1tya.ui.musicdesign.AnimeHero("Music Settings")\n    TextField(\n      value = searchQuery,',1) if 'AnimeHero(' not in s else s)
edit(design/'AmbioCreatorHub.kt',lambda s:s.replace('     Image(painterResource','     AnimeHero("AMSOULNESS / ASLNS",creator=true)\n     Image(painterResource',1).replace('   Text("Connect",','   MusicNoticeSettings()\n   Text("Connect",',1) if 'MusicNoticeSettings()' not in s else s)
edit(design/'AmbioOverlay.kt',lambda s:s.replace('    icon?.let {','    AnimeArt("peek",Modifier.fillMaxWidth().height(64.dp))\n    icon?.let {',1) if 'AnimeArt("peek"' not in s else s)
edit(base/'ui/component/Lyrics.kt',lambda s:s.replace('      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {\n        Text(\n          text = stringResource(R.string.lyrics_not_found),','      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {\n        echo.music.iad1tya.ui.musicdesign.AnimeArt("empty",Modifier.size(180.dp).align(Alignment.TopCenter))\n        Text(\n          text = stringResource(R.string.lyrics_not_found),',1))

def service(s):
 if 'private var musicVolumeRamp:' not in s:
  i=s.index('  private var crossfadeEnabled')
  s=s[:i]+'''  private var musicVolumeRamp:echo.music.iad1tya.ui.musicdesign.SafeVolumeRamp?=null
  fun smoothMusicPlay(play:Boolean) {
    if(!::player.isInitialized)return
    val prefs=getSharedPreferences("ambio.music.transitions",0)
    if(!prefs.getBoolean("smooth",true) || isCrossfading.value || castConnectionHandler?.isCasting?.value==true) {if(play)player.play() else player.pause();return}
    if(musicVolumeRamp==null)musicVolumeRamp=echo.music.iad1tya.ui.musicdesign.SafeVolumeRamp(scope,{player.volume},{player.volume=it},::skipFadeTargetVolume)
    val ramp=musicVolumeRamp!!
    if(play && !player.playWhenReady)player.volume=0f
    ramp.request(play,(prefs.getLong("ramp",200)*(if(play).85f else 1f)).toLong()) {ready->if(ready)player.play() else player.pause()}
  }
  fun toggleSmoothMusicPlay(){smoothMusicPlay(!(musicVolumeRamp?.desired?:player.playWhenReady))}

'''+s[i:]
  s=s.replace('    crossfadeEnabled &&\n      crossfadeManualSkip &&','    crossfadeManualSkip &&',1)
  s=s.replace('  fun runWithSkipFade(towardNext: Boolean, skip: () -> Unit) {','  fun runWithSkipFade(towardNext: Boolean, skip: () -> Unit) {\n    musicVolumeRamp?.cancel()\n    echo.music.iad1tya.ui.musicdesign.MusicSkipDirection.next=towardNext',1)
  s=s.replace('    if (reason == Player.DISCONTINUITY_REASON_SEEK) {','    if (reason == Player.DISCONTINUITY_REASON_SEEK) {\n      musicVolumeRamp?.cancel()',1)
  s=s.replace('  override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {','  override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {\n    if(musicVolumeRamp?.ownsChange!=true)musicVolumeRamp?.cancel()',1)
  s=s.replace('    musicLiveLyrics?.close()','    musicVolumeRamp?.cancel()\n    musicLiveLyrics?.close()',1)
  s=s.replace('if (player.isPlaying) player.pause() else player.play()','toggleSmoothMusicPlay()')
  s=s.replace('onPauseRequested = { player.pause() }','onPauseRequested = { smoothMusicPlay(false) }')
 return s
edit(base/'playback/MusicService.kt',service)
edit(base/'playback/PlayerConnection.kt',lambda s:s.replace('        player.togglePlayPause()','        service.toggleSmoothMusicPlay()',1).replace('        player.playWhenReady = true','        service.smoothMusicPlay(true)',1).replace('        player.playWhenReady = false','        service.smoothMusicPlay(false)',1))
edit(base/'playback/AmbientPlaybackNotification.kt',lambda s:s.replace('override fun onPlay() { currentPlayer?.play() }','override fun onPlay() { (service as? MusicService)?.smoothMusicPlay(true) ?: currentPlayer?.play() }').replace('currentPlayer?.pause() }','(service as? MusicService)?.smoothMusicPlay(false) ?: currentPlayer?.pause() }'))
edit(base/'playback/SessionArtworkPlayer.kt',lambda s:s.replace('  private val listeners =', '''  override fun play(){(context as? MusicService)?.smoothMusicPlay(true) ?: super.play()}
  override fun pause(){(context as? MusicService)?.smoothMusicPlay(false) ?: super.pause()}
  override fun setPlayWhenReady(playWhenReady:Boolean){(context as? MusicService)?.smoothMusicPlay(playWhenReady) ?: super.setPlayWhenReady(playWhenReady)}

  private val listeners =''',1) if 'override fun setPlayWhenReady' not in s else s)
edit(base/'ui/player/Thumbnail.kt',lambda s:s.replace('import echo.music.iad1tya.ui.musicdesign.musicSharedArtwork','import echo.music.iad1tya.ui.musicdesign.musicTrackEntrance\nimport echo.music.iad1tya.ui.musicdesign.musicSharedArtwork',1).replace('true,modifier.fillMaxSize(),if(cropArtwork)','true,modifier.fillMaxSize().musicTrackEntrance(sharedMediaId),if(cropArtwork)') if '.musicTrackEntrance(sharedMediaId)' not in s else s)
edit(base/'ui/player/Player.kt',lambda s:s.replace('tween(800)','tween(450)'))
print('AMBIO Music expanded pass applied')

# Complete optional artwork/theme placements and translation safeguards.
shutil.copyfile(here/'AnimePillIcon.kt',design/'AnimePillIcon.kt')
for name in ['LocalLrcProvider','LyricSelectionCache']:shutil.copyfile(here/(name+'.kt'),lyrics/(name+'.kt'))
p=echo/'youlyplus/src/main/kotlin/com/music/youlyplus/BuiltinLyricsTracks.kt';shutil.copyfile(here/'BuiltinLyricsTracks.kt',p)
p=echo/'youlyplus/src/main/kotlin/com/music/youlyplus/models/LyricsResponse.kt'
def response(s):
 if 'val translations:' not in s:s=s.replace('  val duration: Double? = null,','  val duration: Double? = null,\n  val translations:kotlinx.serialization.json.JsonElement?=null,\n  val translation:kotlinx.serialization.json.JsonElement?=null,\n  val romanization:kotlinx.serialization.json.JsonElement?=null,',1)
 return s
edit(p,response)
p=echo/'youlyplus/src/main/kotlin/com/music/youlyplus/YouLyPlus.kt'
def plus(s):
 if 'forceReload:Boolean=false' not in s:
  a=s.index('  suspend fun getLyrics(');b=s.index('  /**',a+20)
  body=s[a:b].replace('    isrc: String? = null,','    isrc: String? = null,\n    forceReload:Boolean=false,',1).replace('fetchFromServer(server, title, artist, duration, album, id, isrc)','fetchFromServer(server, title, artist, duration, album, id, isrc,forceReload)')
  body=body.replace('          lastWorkingServer.set(winServer)','          winLyrics?.let {BuiltinLyricsTracks.record(it.lyrics.orEmpty().mapNotNull {line->line.text},it.translations?:it.translation,it.romanization)}\n          lastWorkingServer.set(winServer)',1)
  s=s[:a]+body+s[b:]
  a=s.index('  private suspend fun fetchFromServer(');body=s[a:]
  body=body.replace('    isrc: String? = null,','    isrc: String? = null,\n    forceReload:Boolean=false,',1).replace('        parameter("source", preferredSources)','        if(forceReload)parameter("forceReload",true)\n        parameter("source", preferredSources)',1)
  s=s[:a]+body
 return s
edit(p,plus)
p=lyrics/'LyricsHelper.kt'
def fresh(s):
 s=s.replace('.mapNotNull(LyricsProviderRegistry::getProviderByName)','.mapNotNull {if(it=="Local")LocalLrcProvider(context) else LyricsProviderRegistry.getProviderByName(it)}')
 s=s.replace('private val bestCache = LruCache<String, LyricsWithProvider>(BEST_CACHE_SIZE)','private val bestCache = LyricSelectionCache<String, LyricsWithProvider>(BEST_CACHE_SIZE)')
 s=s.replace('            bestCache.remove(id)\n            return lookup(mediaMetadata)','            bestCache.get(id,true)\n            inFlight.remove(id)?.cancel()\n            return lookup(mediaMetadata)',1)
 s=s.replace('        order: Int,\n    ): ProviderCandidate?','        order: Int,\n        fresh:Boolean=false,\n    ): ProviderCandidate?',1)
 if 'if(fresh){bestCache.get' not in s:
  s=s.replace('        if (!MusicProviderPrefs.enabled(context,provider)) return null','        if(fresh){bestCache.get(mediaMetadata.id,true);inFlight.remove(mediaMetadata.id)?.cancel()}\n        if (!MusicProviderPrefs.enabled(context,provider)) return null',1)
  a=s.index('    suspend fun fetchCandidate(');b=s.index('    /** Remembers',a)
  body=s[a:b].replace('                provider.getLyrics(','                if(fresh && provider.name=="YouLyPlus") com.music.youlyplus.YouLyPlus.getLyrics(mediaMetadata.title,mediaMetadata.artists.joinToString {it.name},mediaMetadata.duration,mediaMetadata.album?.title,mediaMetadata.id,forceReload=true).getOrNull() else provider.getLyrics(',1)
  s=s[:a]+body+s[b:]
 return s
edit(p,fresh)
p=design/'AmbioLyricControls.kt'
edit(p,lambda s:s.replace('    database.query {upsert(echo.music.iad1tya.db.entities.LyricsEntity(id,file.text,"Custom"))}','    echo.music.iad1tya.lyrics.LocalLrcStore.save(context,id,file.text)\n    database.query {upsert(echo.music.iad1tya.db.entities.LyricsEntity(id,file.text,"Custom"))}',1) if 'LocalLrcStore.save' not in s else s)
p=lyrics/'LyricsTranslationHelper.kt'
def reliable(s):
 s=s.replace('private val translationCache = mutableMapOf<String, List<String>>()','private val translationCache = java.util.concurrent.ConcurrentHashMap<String, List<String>>()')
 marker='        val translatedLines = lyricsEntity.translatedLyrics.lines()'
 if 'translatedLines.any {it.isBlank()}) {_hasActiveTranslations.value=false;return false}' not in s:
  a=s.index(marker);b=s.index('        nonEmptyEntries.forEachIndexed',a)
  s=s[:b]+'        if(translatedLines.size!=nonEmptyEntries.size || translatedLines.any {it.isBlank()}) {_hasActiveTranslations.value=false;return false}\n\n'+s[b:]
 s=s.replace('                    val errorMessage = error.message ?: context.getString(com.music.echo.lyrics.R.string.ai_error_unknown)\n                    _status.value = TranslationStatus.Error(errorMessage)','                    translateWithGoogle(lyrics,targetLanguage,mode,scope=scope,songId=songId,database=database)',1)
 s=s.replace('fun hasTranslations(lyricsEntity: LyricsEntity?): Boolean = !lyricsEntity?.translatedLyrics.isNullOrBlank()', 'fun hasTranslations(lyricsEntity: LyricsEntity?): Boolean {\n        if(lyricsEntity==null || lyricsEntity.translatedLyrics.isBlank())return false\n        val original=LyricsUtils.parseLyrics(lyricsEntity.lyrics).filter {it.text.isNotBlank()}\n        val translated=lyricsEntity.translatedLyrics.lines()\n        return translated.size==original.size && translated.none {it.isBlank()}\n    }')
 return s
edit(p,reliable)
p=design/'AmbioPillFeedback.kt'
edit(p,lambda s:s.replace('            row.addView(TextView(activity).apply {text=when','            if(AnimePrefs.read(activity).intensity=="Everywhere")row.addView(ImageView(activity).apply {post {AnimePillIcon.load(this)}},LinearLayout.LayoutParams(dp(36),dp(36)))\n            row.addView(TextView(activity).apply {text=when',1) if 'AnimePillIcon.load' not in s else s)
p=base/'ui/player/Queue.kt'
edit(p,lambda s:s.replace('          item(key = "queue_top_spacer") {','          if(mutableQueueWindows.isEmpty())item(key="ambio_empty_queue") { echo.music.iad1tya.ui.musicdesign.AnimeArt("empty",Modifier.fillMaxWidth().height(160.dp)) }\n          item(key = "queue_top_spacer") {',1) if 'ambio_empty_queue' not in s else s)
p=base/'ui/screens/search/OnlineSearchResult.kt'
edit(p,lambda s:s.replace('                  text = stringResource(R.string.no_results_found),','                  text = stringResource(R.string.no_results_found),'))
# Add artwork as a dedicated lazy item in each empty results branch.
edit(p,lambda s:s.replace('            if (searchSummary?.summaries?.isEmpty() == true) {','            if (searchSummary?.summaries?.isEmpty() == true) {\n              item(key="ambio_empty_search") {echo.music.iad1tya.ui.musicdesign.AnimeArt("empty",Modifier.fillMaxWidth().height(160.dp))}',1).replace('            if (itemsPage?.items?.isEmpty() == true) {','            if (itemsPage?.items?.isEmpty() == true) {\n              item(key="ambio_empty_filter") {echo.music.iad1tya.ui.musicdesign.AnimeArt("empty",Modifier.fillMaxWidth().height(160.dp))}',1) if 'ambio_empty_search' not in s else s)
p=base/'ui/theme/Theme.kt'
edit(p,lambda s:s.replace('if (darkTheme && !pureBlack && !isMonochrome && themeColor == DefaultThemeColor)','if (anime.intensity=="Off" && darkTheme && !pureBlack && !isMonochrome && themeColor == DefaultThemeColor)'))
for relative,anchor in [('ui/component/Lyrics.kt','modifier = modifier.fillMaxSize().padding(bottom = 12.dp)'),('ui/screens/settings/SettingsScreen.kt','Modifier.windowInsetsPadding(')]:
 p=base/relative
 def watermark(s):
  if 'import echo.music.iad1tya.ui.musicdesign.musicAnimeWatermark' not in s:s=s.replace('import androidx.compose.ui.Modifier','import echo.music.iad1tya.ui.musicdesign.musicAnimeWatermark\nimport androidx.compose.ui.Modifier',1)
  if relative.endswith('Lyrics.kt'):s=s.replace(anchor,'modifier = modifier.fillMaxSize().musicAnimeWatermark().padding(bottom = 12.dp)',1)
  else:s=s.replace(anchor,'Modifier.musicAnimeWatermark().windowInsetsPadding(',1)
  return s
 edit(p,watermark)
# Sleep reminders reuse the notice host; existing destructive/permission dialogs use AmbioOverlay.
p=base/'ui/player/Queue.kt'
edit(p,lambda s:s.replace('  LaunchedEffect(sleepTimerEnabled) {','  LaunchedEffect(sleepTimerEnabled) {\n    if(sleepTimerEnabled)echo.music.iad1tya.ui.musicdesign.MusicNotices.show(echo.music.iad1tya.ui.musicdesign.MusicNotice("sleep","Sleep timer active","Music will pause at the selected time."))',1) if 'MusicNotice("sleep"' not in s else s)
p=base/'playback/MusicService.kt'
edit(p,lambda s:s.replace('.map { it[CrossfadeManualSkipKey] ?: false }','.map { it[CrossfadeManualSkipKey] ?: false }'))
p=base/'ui/screens/settings/PlayerSettings.kt'
edit(p,lambda s:s.replace('rememberPreference(CrossfadeManualSkipKey, defaultValue = false)','rememberPreference(CrossfadeManualSkipKey, defaultValue = false)').replace('                      valueRange = 1f..15f,\n                      steps = 14,','                      valueRange = 1f..12f,\n                      steps = 10,'))
# Real code copied to JVM regression tests, without changing any shared dependencies.
tests=echo/'core/src/test/kotlin/echo/music/iad1tya/musicupgrade';tests.mkdir(parents=True,exist_ok=True)
for source in [here/'AnimeMotionPolicy.kt',here/'AnimeMotionPolicyTest.kt',here/'AmbioVersionComparator.kt',here/'AmbioUpdaterTest.kt',here/'AmbioReleaseSourceTest.kt',here/'ProviderPolicy.kt',here/'AlignedTranslation.kt',here/'LyricSelectionCache.kt',here/'SafeVolumeRamp.kt',here/'MusicUpgradeRegressionTest.kt',root/'integrations/music-overlays/ArtworkRetention.kt']:
 if source.exists(): shutil.copyfile(source,tests/source.name)

# Keep lyric translation rows at a fixed height between loading and the final fade.
p=base/'ui/player/LyricsGlowLine.kt'
def steady(s):
 a=s.index('private fun TranslationSubText(');b=s.index('// a small line under',a)
 body=s[a:b]
 if 'heightIn(min = 48.dp' not in body:
  body=body.replace('    if (loading && translation.isNullOrBlank()) {','    if(!loading && translation.isNullOrBlank())return\n    androidx.compose.foundation.layout.Box(Modifier.heightIn(min = 48.dp, max = 48.dp)) {\n    if (loading && translation.isNullOrBlank()) {',1)
  end=body.rfind('}');body=body[:end]+'    }\n'+body[end:]
  s=s[:a]+body+s[b:]
 return s
edit(p,steady)
p=base/'ui/screens/settings/SettingsScreen.kt'
edit(p,lambda s:s.replace('    echo.music.iad1tya.ui.musicdesign.AnimeHero("Music Settings")','    echo.music.iad1tya.ui.musicdesign.AnimeHero("Music Settings")\n    echo.music.iad1tya.ui.musicdesign.MusicProviderManager()',1) if 'MusicProviderManager()' not in s else s)

# Fixed-height subtext uses the existing foundation layout API.
p=base/'ui/player/LyricsGlowLine.kt'
edit(p,lambda s:s.replace('import androidx.compose.foundation.layout.Box','import androidx.compose.foundation.layout.heightIn\nimport androidx.compose.foundation.layout.Box',1) if 'import androidx.compose.foundation.layout.heightIn' not in s else s)
p=lyrics/'LyricsHelper.kt'
def localAndPrimary(s):
 if 'val offlineLocal=' not in s:s=s.replace('        if (!isNetworkAvailable) {','        if (!isNetworkAvailable) {\n            val offlineLocal=if("Local" in MusicProviderPrefs.order(context,""))LocalLrcStore.read(context,mediaMetadata.id) else null\n            if(!offlineLocal.isNullOrBlank())return LyricsWithProvider(offlineLocal,"Local")',1)
 s=s.replace('if(candidate.sync>=LyricsUtils.SyncKind.LINE)return LyricsWithProvider','if(provider.name==MusicProviderPrefs.prefs(context).getString("primary","Auto") || candidate.sync>=LyricsUtils.SyncKind.LINE)return LyricsWithProvider',1)
 return s
edit(p,localAndPrimary)
# Avoid duplicate imports when reapplying the original layer before this expansion.
for p in base.rglob('*.kt'):
 original=p.read_text(encoding='utf-8');seen=set();lines=[]
 for line in original.splitlines(keepends=True):
  if line.startswith('import '):
   if line.strip() in seen:continue
   seen.add(line.strip())
  lines.append(line)
 updated=''.join(lines)
 if updated!=original:p.write_text(updated,encoding='utf-8')
