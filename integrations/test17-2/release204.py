"""Apply the release overlay to the generated Android checkout."""
from pathlib import Path
import re
import shutil

overlay = Path(__file__).resolve().parent
echo = overlay.parents[1] / '.ambient-build/echo'
app = echo / 'app/src/main/kotlin/com/music/echo'
tube = echo / 'innertube/src/main/kotlin/com/music/innertube'

def change(path, old, new):
    s = path.read_text(encoding='utf-8')
    if new in s:
        return
    if old not in s:
        return
    path.write_text(s.replace(old,new,1),encoding='utf-8')

def section(path, start, end, replacement):
    s = path.read_text(encoding='utf-8')
    if start not in s or end not in s:
        return
    a = s.index(start)
    b = s.index(end,a+len(start))
    path.write_text(s[:a]+replacement+s[b:],encoding='utf-8')

for name in ('Originality','MusicSources','OfficialMediaResolver'):
    shutil.copyfile(overlay/(name+'.kt'),app/'podcast'/(name+'.kt'))

home = app/'ui/screens/HomeScreen.kt'
home.write_text(''.join(line for line in home.read_text(encoding='utf-8').splitlines(True) if 'item(key="ambio_anime_home")' not in line),encoding='utf-8')

newpipe=tube/'pages/NewPipe.kt'
change(newpipe,'  fun newPipePlayer(videoId:', '''  data class AudioSource(val url: String, val kbps: Int, val mime: String, val itag: Int)

  fun audioFor(id: String, maxKbps: Int): AudioSource? {
    init()
    val info = StreamInfo.getInfo(NewPipe.getService(0), "https://www.youtube.com/watch?v=$id")
    if (info.id != id) return null
    val streams = info.audioStreams.filter { it.content.startsWith("https://") }
    val stream = streams.filter { it.averageBitrate <= maxKbps }.maxByOrNull { it.averageBitrate }
      ?: streams.minByOrNull { it.averageBitrate } ?: return null
    return AudioSource(stream.content,stream.averageBitrate,stream.format?.mimeType ?: "audio/webm",stream.itagItem?.id ?: 0)
  }

  fun searchSongs(query: String): List<Pair<com.music.innertube.models.SongItem, Boolean>> {
    init()
    val service = NewPipe.getService(0)
    val extractor = service.getSearchExtractor(service.searchQHFactory.fromQuery(query,listOf("videos"),""))
    extractor.fetchPage()
    return extractor.initialPage.items.filterIsInstance<org.schabi.newpipe.extractor.stream.StreamInfoItem>().mapNotNull {
      val id = android.net.Uri.parse(it.url).getQueryParameter("v") ?: return@mapNotNull null
      com.music.innertube.models.SongItem(id,it.name,listOf(com.music.innertube.models.Artist(it.uploaderName.orEmpty(),null)),
        thumbnail="https://i.ytimg.com/vi/$id/mqdefault.jpg",duration=it.duration.toInt().takeIf { n -> n>0 },musicVideoType="MUSIC_VIDEO_TYPE_UGC") to it.isUploaderVerified
    }
  }

  fun newPipePlayer(videoId:''')
panel=tube/'models/PlaylistPanelRenderer.kt'
change(panel,'    val automixPreviewVideoRenderer:', '''    val playlistPanelVideoWrapperRenderer: VideoWrapper? = null,
    val automixPreviewVideoRenderer:''')
change(panel,'  data class Content(','''  data class VideoWrapper(val primaryRenderer: Content? = null, val counterpart: List<Content> = emptyList())
  @Serializable
  data class Content(''')
yt=tube/'YouTube.kt'
change(yt,'          content.playlistPanelVideoRenderer?.let(NextPage::fromPlaylistPanelVideoRenderer)?.let {\n            it to content.playlistPanelVideoRenderer.selected','''          val renderer = content.playlistPanelVideoRenderer ?: content.playlistPanelVideoWrapperRenderer?.primaryRenderer?.playlistPanelVideoRenderer
          renderer?.let(NextPage::fromPlaylistPanelVideoRenderer)?.let {
            it to renderer.selected''')
change(yt,'  suspend fun next(endpoint:', '''  suspend fun officialCounterpart(id: String): String? {
    val response = innerTube.next(WEB_REMIX,id,null,null,null,null).body<NextResponse>()
    val panel = response.contents.singleColumnMusicWatchNextResultsRenderer?.tabbedRenderer?.watchNextTabbedResultsRenderer
      ?.tabs?.firstOrNull()?.tabRenderer?.content?.musicQueueRenderer?.content?.playlistPanelRenderer
    val wrapper = panel?.contents?.mapNotNull { it.playlistPanelVideoWrapperRenderer }?.firstOrNull {
      it.primaryRenderer?.playlistPanelVideoRenderer?.videoId == id
    }
    return wrapper?.counterpart?.mapNotNull { it.playlistPanelVideoRenderer }?.firstOrNull {
      it.navigationEndpoint.musicVideoType == "MUSIC_VIDEO_TYPE_OMV"
    }?.videoId
  }

  suspend fun next(endpoint:''')
client=tube/'models/YouTubeClient.kt'
if 'val ANDROID_MUSIC' not in client.read_text(encoding='utf-8'):
	change(client,'    val MOBILE =','''    val ANDROID_MUSIC =
      YouTubeClient(
        clientName = "ANDROID_MUSIC",
        clientVersion = "8.30.54",
        clientId = "21",
        userAgent = "com.google.android.apps.youtube.music/8.30.54 (Linux; U; Android 14)",
        osName = "Android",
        osVersion = "14",
        androidSdkVersion = "34",
        packageName = "com.google.android.apps.youtube.music",
      )

    val MOBILE =''')
shutil.copyfile(overlay/'PodcastVideoProvider.kt', app/'podcast/PodcastVideoProvider.kt')
screen=app/'ui/screens/podcast/PodcastVideoScreen.kt'
section(screen,'    isLoadingTracks = true\n    tracks = emptyList()', '    tracks = resolved','''    isLoadingTracks = true
    tracks = emptyList()
    isVideoReady = false
    exoPlayer.stop()
    exoPlayer.clearMediaItems()
    selectedTrack = null
    videoRecoveryMessage = null
    embedFailed = false
    val canonicalTrackId = videoId
    val manual = echo.music.iad1tya.ui.musicdesign.readManualSource(context,canonicalTrackId,true)
    val ids = when {
      manual != null -> listOf(manual)
      isEpisode || mediaMetadata?.musicVideoType == "MUSIC_VIDEO_TYPE_OMV" -> listOf(canonicalTrackId)
      else -> {
        val searchTitle = echo.music.iad1tya.podcast.Originality.cleanTitle(title)
        val match = echo.music.iad1tya.podcast.OfficialMediaResolver.find(context, searchTitle, mediaMetadata?.artists?.joinToString { it.name } ?: author, true)
        if (match != null) listOf(match.selectedId)
        else PodcastVideoProvider.findOfficialCandidates(searchTitle, author, mediaMetadata?.duration ?: 0, canonicalTrackId)
      }
    }
    fallbackVideoId = ids.firstOrNull { it.matches(Regex("[a-zA-Z0-9_-]{11}")) }\n    var resolved = emptyList<VideoTrackOption>()
    for (id in ids) {
      resolved = PodcastVideoProvider.resolveVideoTracks(id)
      if (resolved.isNotEmpty()) { fallbackVideoId=id;break }
    }
    if (resolved.isEmpty() && ids.size == 1 && manual == null && !isEpisode) {
      for (id in PodcastVideoProvider.findOfficialCandidates(echo.music.iad1tya.podcast.Originality.cleanTitle(title),author,mediaMetadata?.duration ?: 0,videoId,false).filterNot { it in ids }) {
        resolved = PodcastVideoProvider.resolveVideoTracks(id)
        if (resolved.isNotEmpty()) { fallbackVideoId=id;break }
      }
    }
''')
# Replace the upstream loose title search with canonical-first official counterpart
# resolution. Anchor this to the whole effect so it remains stable across upstream edits.
section(screen, '  LaunchedEffect(videoId) {', '  val embeddedControls =', '''  LaunchedEffect(videoId,sourceResolutionRevision) {
    isLoadingTracks=true;isVideoReady=false;embedFailed=false;videoRecoveryMessage=null
    exoPlayer.stop();exoPlayer.clearMediaItems();selectedTrack=null;tracks=emptyList()
    val canonicalTrackId=videoId
    val manual=echo.music.iad1tya.ui.musicdesign.readManualSource(context,canonicalTrackId,true)
    val ids:List<String> = when {
      manual!=null -> listOf(manual)
      isEpisode || mediaMetadata?.musicVideoType=="MUSIC_VIDEO_TYPE_OMV" -> listOf(canonicalTrackId)
      else -> {
        val official=runCatching { com.music.innertube.YouTube.officialCounterpart(canonicalTrackId) }.getOrNull()
        if(official!=null) listOf(official) else PodcastVideoProvider.findOfficialCandidates(
          echo.music.iad1tya.podcast.Originality.cleanTitle(title),author,mediaMetadata?.duration ?: 0,canonicalTrackId)
      }
    }
    fallbackVideoId=ids.firstOrNull()
    var resolved:List<VideoTrackOption> = emptyList()
    for(id in ids){resolved=PodcastVideoProvider.resolveVideoTracks(id);if(resolved.isNotEmpty()){fallbackVideoId=id;break}}
    tracks=resolved;isLoadingTracks=false
    val chosen=resolved.firstOrNull { it.height==720 } ?: resolved.firstOrNull {it.height==1080} ?: resolved.firstOrNull()
    selectedTrack=chosen
    if(chosen!=null){exoPlayer.setMediaSource(buildMediaSource(context,chosen,okHttpClient));exoPlayer.prepare();exoPlayer.seekTo(playerConnection.player.currentPosition.coerceAtLeast(0L));exoPlayer.play()}
  }

''')
section(screen,'  if (showSourcePicker) {','  val videoAlpha by','''  if (showSourcePicker) {
    echo.music.iad1tya.ui.musicdesign.ManualSourcePicker(title,author,videoId,videoSources=true,duration=mediaMetadata?.duration ?: 0,
      onSelect={_,_->showSourcePicker=false;sourceResolutionRevision++},
      onReset={showSourcePicker=false;sourceResolutionRevision++},onDismiss={showSourcePicker=false})
  }

''')
change(screen,'var showSourcePicker by remember {','var showSourcePicker by remember(videoId) {')
audio=app/'utils/YTPlayerUtils.kt'
change(audio,'''echo.music.iad1tya.utils.InnerTubeXResolver.extract(
        videoId = videoId,
        maxKbps = targetMaxKbps,
        requireM4a = false,
      )''','echo.music.iad1tya.podcast.MusicSources.audio(videoId,targetMaxKbps)')
conn=app/'playback/PlayerConnection.kt'
section(conn,'  fun playQueue(queue: Queue) {','    if (!playerReadinessFlow.value)', '  fun playQueue(queue: Queue) {\n')
change(conn,'  fun startRadioSeamlessly()', '''  fun reloadSource(canonicalId: String) {
    if (player.currentMediaItem?.mediaId != canonicalId) return
    val position = player.currentPosition
    player.stop()
    player.seekTo(position)
    player.prepare()
  }

  fun startRadioSeamlessly()''')
menu=app/'ui/menu/PlayerMenu.kt'
section(menu,'  if (showManualSourcePicker) {','  if (showSongDnaDialog)', '''  if (showManualSourcePicker) {
    echo.music.iad1tya.ui.musicdesign.ManualSourcePicker(mediaMetadata.title,mediaMetadata.artists.joinToString { it.name },mediaMetadata.id,duration=mediaMetadata.duration,
      onSelect={_,_->showManualSourcePicker=false;playerConnection.reloadSource(mediaMetadata.id)},
      onReset={showManualSourcePicker=false;playerConnection.reloadSource(mediaMetadata.id)},onDismiss={showManualSourcePicker=false})
  }

''')
service=app/'playback/MusicService.kt'
manualStart = '      val manual = runBlocking { echo.music.iad1tya.ui.musicdesign.readManualSource'
audioEnd = '      var shouldBypassCache = bypassCacheForQualityChange.contains(mediaId)'
sourceBinding = """      val manual = runBlocking { echo.music.iad1tya.ui.musicdesign.readManualSource(this@MusicService,mediaId,false) }
      val preferredId = manual ?: runBlocking(Dispatchers.IO) {
        val record = database.song(mediaId).firstOrNull()
        if (record?.song?.isDownloaded == true) return@runBlocking null
        val meta = withContext(Dispatchers.Main) { player.mediaItems.firstOrNull { it.mediaId == mediaId }?.metadata }
        val title = record?.song?.title ?: meta?.title ?: return@runBlocking null
        val artist = record?.artists?.joinToString { it.name }?.takeIf { it.isNotBlank() }
          ?: meta?.artists?.joinToString { it.name } ?: return@runBlocking null
        echo.music.iad1tya.podcast.OfficialMediaResolver.find(this@MusicService,title,artist,false)?.selectedId
      }
      if (preferredId != null && preferredId != mediaId) {
        val source = runBlocking(Dispatchers.IO) {
          YTPlayerUtils.playerResponseForPlayback(preferredId,audioQuality=youtubeQualityFor(getEffectiveAudioQuality()),connectivityManager=connectivityManager)
        }
        if (source.isSuccess) {
          val spec = dataSpec.buildUpon().setKey(preferredId).build()
          return@Factory ResolvedStream.from(source.getOrThrow()).resolve(spec)
        }
      }

"""
if manualStart in service.read_text(encoding="utf8"):
    section(service, manualStart, audioEnd, sourceBinding)
else:
    change(service, audioEnd, sourceBinding + audioEnd)
cache=app/'di/AppModule.kt'
section(cache,'    if (migration.getInt("schema"', '    return SimpleCache(','''    if (migration.getInt("schema", 0) < 300) {
      SimpleCache.delete(cacheDir,databaseProvider)
      context.getSharedPreferences("ambio_manual_sources",Context.MODE_PRIVATE).edit().clear().commit()
      migration.edit().putInt("schema",300).apply()
    }
''')
queue=echo/'playback/src/main/kotlin/echo/music/iad1tya/playback/queues/YouTubePlaylistQueue.kt'
section(queue,'        val selected = startIndex' if 'val selected = startIndex' in queue.read_text() else '        val from =','      } else {','''        val selected = startIndex.coerceIn(initialSongs.indices)
        val to = (selected + WINDOW_AFTER).coerceAtMost(initialSongs.size)
        pendingSongs = initialSongs.drop(to)
        Queue.Status(
          title = playlistTitle,
          items = initialSongs.take(to).map { it.toMediaItem() },
          mediaItemIndex = selected,
        )
'''.replace('        val selected','        val selected'))
change(queue,'          continuation = continuationPage.continuation','          continuation = continuationPage.continuation?.takeUnless { it == currentContinuation }')
change(queue,'        } catch (e: Exception) {','        } catch (cancelled: kotlinx.coroutines.CancellationException) {\n          throw cancelled\n        } catch (e: Exception) {')


spotify = app/'spotify/SpotifyPlaybackResolver.kt'
spotify.write_text(spotify.read_text(encoding='utf8').replace('"v2|','"v300|').replace('"v204|','"v300|'), encoding='utf8')
view = app/'viewmodels/OnlineSearchViewModel.kt'
change(view,'            YouTube.search(query, filter)','''            YouTube.search(query, filter).recoverCatching { failure ->
              if (failure is kotlinx.coroutines.CancellationException || context.dataStore.get(HideExplicitKey,false) ||
                filter !in listOf(YouTube.SearchFilter.FILTER_VIDEO,YouTube.SearchFilter.FILTER_SONG)) throw failure
              val hits = echo.music.iad1tya.podcast.MusicSources.search(query,filter == YouTube.SearchFilter.FILTER_VIDEO)
              if(hits.isEmpty()) throw failure
              com.music.innertube.pages.SearchResult(hits.map { it.song })
            }''')

originality_tests=echo/'app/src/test/kotlin/com/music/echo/podcast'
originality_tests.mkdir(parents=True,exist_ok=True)
shutil.copyfile(overlay/'OriginalityTest.kt',originality_tests/'OriginalityTest.kt')

# Home has a second rotating promo carousel apart from its branded banner.
hs=home.read_text(encoding='utf8')
start=hs.find('            HomeSection.HeroCarousel -> {')
if start >= 0:
    hs=hs[:start]+hs[hs.index('            HomeSection.FromTheCommunity ->',start):]
hs=''.join(line for line in hs.splitlines(True) if not any(k in line for k in (
    'data object HeroCarousel', 'list.add(HomeSection.HeroCarousel)', 'HomeSection.HeroCarousel ->',
    'val (showHeroCarousel)', 'val heroSongs by', '      showHeroCarousel,', '      heroSongs,',
    'import androidx.compose.material3.carousel.', 'import echo.music.iad1tya.constants.ShowHomeHeroCarouselKey')))
home.write_text(hs,encoding='utf8')

# Hand over audio only once a video frame has actually reached the surface.
scr=screen.read_text(encoding='utf8')
if 'var videoRecoveryMessage by' not in scr:
    scr=scr.replace('  var embedFailed by remember(videoId, sourceResolutionRevision) { mutableStateOf(false) }', '  var embedFailed by remember(videoId, sourceResolutionRevision) { mutableStateOf(false) }\n  var videoRecoveryMessage by remember(videoId) { mutableStateOf<String?>(null) }')
premature='''            if (!isVideoReady) {
              isVideoReady = true
              if (playerConnection.player.isPlaying) {
                playerConnection.player.pause()
              }
            }'''
scr=scr.replace(premature,'')
screen.write_text(scr,encoding='utf8')

# Keep this last: subsequent UI callbacks edit a snapshot and would otherwise
# restore the upstream resolver after an earlier section replacement.
section(screen, '  LaunchedEffect(videoId) {', '  val embeddedControls =', '''  LaunchedEffect(videoId,sourceResolutionRevision) {
    isLoadingTracks=true;isVideoReady=false;embedFailed=false;videoRecoveryMessage=null
    exoPlayer.stop();exoPlayer.clearMediaItems();selectedTrack=null;tracks=emptyList()
    val canonicalTrackId=videoId
    val manual=echo.music.iad1tya.ui.musicdesign.readManualSource(context,canonicalTrackId,true)
    val ids:List<String> = when {
      manual!=null -> listOf(manual)
      isEpisode || mediaMetadata?.musicVideoType=="MUSIC_VIDEO_TYPE_OMV" -> listOf(canonicalTrackId)
      else -> {
        val official=runCatching { com.music.innertube.YouTube.officialCounterpart(canonicalTrackId) }.getOrNull()
        if(official!=null) listOf(official) else PodcastVideoProvider.findOfficialCandidates(
          echo.music.iad1tya.podcast.Originality.cleanTitle(title),author,mediaMetadata?.duration ?: 0,canonicalTrackId)
      }
    }
    fallbackVideoId=ids.firstOrNull()
    var resolved:List<VideoTrackOption> = emptyList()
    for(id in ids){resolved=PodcastVideoProvider.resolveVideoTracks(id);if(resolved.isNotEmpty()){fallbackVideoId=id;break}}
    tracks=resolved;isLoadingTracks=false
    val chosen=resolved.firstOrNull { it.height==720 } ?: resolved.firstOrNull {it.height==1080} ?: resolved.firstOrNull()
    selectedTrack=chosen
    if(chosen!=null){exoPlayer.setMediaSource(buildMediaSource(context,chosen,okHttpClient));exoPlayer.prepare();exoPlayer.seekTo(playerConnection.player.currentPosition.coerceAtLeast(0L));exoPlayer.play()}
  }

''')

# The previous compatibility edits above operate on a snapshot of the original
# screen, so apply the canonical resolver after that snapshot is written.
section(screen, '  LaunchedEffect(videoId) {', '  val embeddedControls =', '''  LaunchedEffect(videoId,sourceResolutionRevision) {
    isLoadingTracks=true;isVideoReady=false;embedFailed=false;videoRecoveryMessage=null
    exoPlayer.stop();exoPlayer.clearMediaItems();selectedTrack=null;tracks=emptyList()
    val canonicalTrackId=videoId
    val manual=echo.music.iad1tya.ui.musicdesign.readManualSource(context,canonicalTrackId,true)
    val ids:List<String> = when {
      manual!=null -> listOf(manual)
      isEpisode || mediaMetadata?.musicVideoType=="MUSIC_VIDEO_TYPE_OMV" -> listOf(canonicalTrackId)
      else -> {
        val official=runCatching { com.music.innertube.YouTube.officialCounterpart(canonicalTrackId) }.getOrNull()
        if(official!=null) listOf(official) else PodcastVideoProvider.findOfficialCandidates(
          echo.music.iad1tya.podcast.Originality.cleanTitle(title),author,mediaMetadata?.duration ?: 0,canonicalTrackId)
      }
    }
    fallbackVideoId=ids.firstOrNull()
    var resolved:List<VideoTrackOption> = emptyList()
    for(id in ids){resolved=PodcastVideoProvider.resolveVideoTracks(id);if(resolved.isNotEmpty()){fallbackVideoId=id;break}}
    tracks=resolved;isLoadingTracks=false
    val chosen=resolved.firstOrNull { it.height==720 } ?: resolved.firstOrNull {it.height==1080} ?: resolved.firstOrNull()
    selectedTrack=chosen
    if(chosen!=null){exoPlayer.setMediaSource(buildMediaSource(context,chosen,okHttpClient));exoPlayer.prepare();exoPlayer.seekTo(playerConnection.player.currentPosition.coerceAtLeast(0L));exoPlayer.play()}
  }

''')

# Show a retry action over the artwork when all video stream qualities fail.
change(screen, '''        Text(
          text = "Official video unavailable · your studio audio and artwork remain available",
          color = Color.White,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )''', '''        Text(
          text = videoRecoveryMessage ?: "Official video unavailable · your studio audio and artwork remain available",
          color = Color.White,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        if (videoRecoveryMessage != null) {
          androidx.compose.material3.Button(onClick = { sourceResolutionRevision++; videoRecoveryMessage = null }) {
            Text("Retry video")
          }
        }
        androidx.compose.material3.TextButton(onClick={com.music.echo.BugReporter.open(context,"Video",title)}) { Text("Report a video problem") }
        ''')
section(screen, '        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {', '        override fun onIsPlayingChanged(playing: Boolean) {', '''        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
          // Never fall back to the background audio player here: that leaves this video
          // surface black while audio continues. Keep the artwork visible and let the
          // user retry a freshly resolved stream.
          isBuffering = false
          isVideoReady = false
          playerConnection.player.pause()
          val remaining = tracks.filterNot { it == selectedTrack }
          tracks = remaining
          val next = remaining.firstOrNull()
          if (next != null) {
            selectedTrack = next
            exoPlayer.setMediaSource(buildMediaSource(context,next,okHttpClient))
            exoPlayer.prepare()
            exoPlayer.seekTo(lastKnownPosition)
            exoPlayer.play()
          } else {
            selectedTrack = null
            tracks = emptyList()
            embedFailed = true
            exoPlayer.stop()
            videoRecoveryMessage = "Video stream stopped. Tap Retry video to reconnect."
          }
        }

''')

change(screen, '  val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)', '  val okHttpFactory = OkHttpDataSource.Factory(okHttpClient).setDefaultRequestProperties(option.headers)')
# Let Media3 sniff progressive streams. Proxy URLs frequently omit a file extension.
section(screen,'  val videoMime =','  val videoSource =','''  val videoMime = if(option.hls || option.videoUrl.substringBefore('?').endsWith(".m3u8")) MimeTypes.APPLICATION_M3U8 else null
  val videoMediaItem = MediaItem.Builder().setUri(option.videoUrl).setMimeType(videoMime).build()
''')
start='    OkHttpClient.Builder()\n      .proxy(YouTube.proxy)'
section(screen,start,'  var tracks by','''    OkHttpClient.Builder()
      .proxy(YouTube.proxy)
      .build()
  }

''')

change(tube/'models/response/PlayerResponse.kt', '    val expiresInSeconds: Int,','    val expiresInSeconds: Int,\n    val hlsManifestUrl: String? = null,')

change(screen,'Text("Switch Source", color = Color.White','Text("Video Sources", color = Color.White')
canvas = app/'canvas/YouTubeVideoCanvasProvider.kt'
shutil.copyfile(overlay/canvas.name, canvas)

change(screen, 'DefaultDataSource.Factory(context, chunkedFactory)', 'DefaultDataSource.Factory(context, if (option.hls) okHttpFactory else chunkedFactory)')

shutil.copyfile(overlay/'OfficialVideoPlayer.kt',screen.parent/'OfficialVideoPlayer.kt')
shutil.copyfile(overlay/'VideoPlaybackWatchdog.kt',screen.parent/'VideoPlaybackWatchdog.kt')
watchdog_tests=echo/'app/src/test/kotlin/com/music/echo/ui/screens/podcast'
watchdog_tests.mkdir(parents=True,exist_ok=True)
shutil.copyfile(overlay/'VideoPlaybackWatchdogTest.kt',watchdog_tests/'VideoPlaybackWatchdogTest.kt')
layout = echo / 'app/src/main/res/layout/ambio_video_texture.xml'
layout.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(overlay/layout.name, layout)
change(screen, 'PlayerView(viewContext).apply {', '''(android.view.LayoutInflater.from(viewContext)
          .inflate(R.layout.ambio_video_texture, android.widget.FrameLayout(viewContext), false) as PlayerView).apply {''')
change(screen, '''update = { textureView ->
        exoPlayer.setVideoTextureView(textureView)
        textureView.scaleX = if(resizeZoom) 1.12f else 1f
        textureView.scaleY = if(resizeZoom) 1.12f else 1f
      },
      onRelease = { exoPlayer.clearVideoTextureView(it) },''', '''update = { playerView ->
        (playerView.videoSurfaceView as? android.view.TextureView)?.let { surface ->
          surface.scaleX = if(resizeZoom) 1.12f else 1f
          surface.scaleY = if(resizeZoom) 1.12f else 1f
        }
      },
      onRelease = { playerView ->
        exoPlayer.clearVideoTextureView(playerView.videoSurfaceView as? android.view.TextureView)
        playerView.player = null
      },''')
change(screen, '''update = { playerView ->
        playerView.player = exoPlayer
        playerView.resizeMode =
          if (resizeZoom) AspectRatioFrameLayout.RESIZE_MODE_ZOOM
          else AspectRatioFrameLayout.RESIZE_MODE_FIT
      },
      modifier = Modifier.fillMaxSize().alpha(videoAlpha),''', '''update = { playerView ->
        playerView.player = exoPlayer
        playerView.resizeMode =
          if (resizeZoom) AspectRatioFrameLayout.RESIZE_MODE_ZOOM
          else AspectRatioFrameLayout.RESIZE_MODE_FIT
      },
      onRelease = { playerView ->
        exoPlayer.clearVideoTextureView(playerView.videoSurfaceView as? android.view.TextureView)
        playerView.player = null
      },
      modifier = Modifier.fillMaxSize().alpha(videoAlpha),''')
if 'OfficialVideoPlayer(embeddedId' not in screen.read_text(encoding='utf8'): change(screen, '    // 3. Center buffering', '''    if (!isVideoReady) {
      AsyncImage(model = mediaMetadata?.thumbnailUrl, contentDescription = null,
        contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().background(Color.Black))
    }
    // 3. Center buffering''')
change(screen, 'visible = controlsVisible,', 'visible = controlsVisible || !isVideoReady,')
change(screen, 'targetValue = if (isVideoReady) 1f else 0f,', 'targetValue = if (isVideoReady && !isBuffering) 1f else 0f,')

shutil.copyfile(overlay/'BugReporter.kt', app/'BugReporter.kt')
shutil.copyfile(overlay.parents[0]/'original-apps/brand/AboutScreen.kt',app/'ui/screens/settings/AboutScreen.kt')
settings_screen=app/'ui/screens/settings/SettingsScreen.kt'
change(app/'ui/player/PlaybackError.kt','    Button(\n      onClick = retry,','    val reportContext=androidx.compose.ui.platform.LocalContext.current\n    androidx.compose.material3.TextButton(onClick={com.music.echo.BugReporter.open(reportContext,"Player error")}) { Text("Report a bug") }\n    Button(\n      onClick = retry,')
scr=screen.read_text(encoding='utf8')
if 'var sourceResolutionRevision by' not in scr:
    scr=scr.replace('  var isVideoReady by remember { mutableStateOf(false) }', '''  var isVideoReady by remember { mutableStateOf(false) }
  var sourceResolutionRevision by remember(videoId) { mutableStateOf(0) }
  var fallbackVideoId by remember(videoId, sourceResolutionRevision) { mutableStateOf<String?>(null) }
  var embedFailed by remember(videoId, sourceResolutionRevision) { mutableStateOf(false) }
  var videoRecoveryMessage by remember(videoId) { mutableStateOf<String?>(null) }''')
if 'val embeddedControls =' not in scr:
    scr=scr.replace('  val videoAlpha by', """  val embeddedControls = remember(videoId,sourceResolutionRevision) { EmbeddedControls() }
  val embeddedId = fallbackVideoId?.takeIf { !isLoadingTracks && tracks.isEmpty() && !embedFailed }
  val videoAlpha by""")
if 'OfficialVideoPlayer(embeddedId' not in scr:
    scr=scr.replace('    if (!isVideoReady) {\n      AsyncImage', """    if (embeddedId != null) {
      key(embeddedId, sourceResolutionRevision) {
        OfficialVideoPlayer(embeddedId, playerConnection.player.currentPosition,embeddedControls,resizeZoom,
          onProgress={playing,position,total ->
            if(playing && playerConnection.player.isPlaying) playerConnection.player.pause()
            isVideoReady=true;isBuffering=false;isPlaying=playing
            if(!isScrubbing)currentPosition=position
            lastKnownPosition=position
            if(total>0)duration=total
          },
          onUnavailable={ embedFailed=true;isVideoReady=false;playerConnection.player.seekTo(lastKnownPosition);playerConnection.player.play();isBuffering=false;videoRecoveryMessage="Video stream unavailable. Audio continued from the same position. Tap Retry video to reconnect." })
      }
      Box(Modifier.fillMaxSize().clickable {controlsVisible=!controlsVisible})
    }
    if (!isVideoReady && embeddedId == null) {
      AsyncImage""")
scr=scr.replace('if (!isLoadingTracks && tracks.isEmpty()) {','if (!isLoadingTracks && tracks.isEmpty() && embeddedId == null) {')
scr=scr.replace('              if (exoPlayer.isPlaying) {','              if (embeddedId!=null) embeddedControls.play(!isPlaying) else if (exoPlayer.isPlaying) {')
scr=scr.replace('val target = (exoPlayer.currentPosition','val target = (currentPosition')
for v in ['target','scrubPosition']:
    pattern='              exoPlayer.seekTo('+v+')'
    scr=scr.replace(pattern,'              if (embeddedId!=null) embeddedControls.seek('+v+') else exoPlayer.seekTo('+v+')')
scr=scr.replace('                exoPlayer.setPlaybackSpeed(playbackSpeed)','                if(embeddedId!=null) embeddedControls.speed(playbackSpeed) else exoPlayer.setPlaybackSpeed(playbackSpeed)')
scr=scr.replace('selectedTrack?.label ?: "Quality"','selectedTrack?.label ?: if(embeddedId!=null) "Auto" else "Quality"')
scr=scr.replace('onClick = { qualityMenuOpen = true }','onClick = { qualityMenuOpen = tracks.isNotEmpty() }')
scr=scr.replace('onUnavailable={ embedFailed=true;isVideoReady=false;playerConnection.player.play() }', 'onUnavailable={ embedFailed=true;isVideoReady=false;playerConnection.player.seekTo(lastKnownPosition);playerConnection.player.play();isBuffering=false;videoRecoveryMessage="Video stream unavailable. Audio continued from the same position. Tap Retry video to reconnect." }')
scr=re.sub(r'onUnavailable=\{[^}]*\}', 'onUnavailable={ embedFailed=true;isVideoReady=false;playerConnection.player.seekTo(lastKnownPosition);playerConnection.player.play();isBuffering=false;videoRecoveryMessage="Video stream unavailable. Audio continued from the same position. Tap Retry video to reconnect." }', scr)
scr=scr.replace('val remaining = tracks.filterNot { it == selectedTrack }',"""val refusal = generateSequence<Throwable>(error) { it.cause }.filterIsInstance<androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException>().any { it.responseCode==403 }
          val remaining = if(refusal) emptyList() else tracks.filterNot { it == selectedTrack }""")
if 'import androidx.compose.runtime.key\n' not in scr:
    scr=''.join(line+'import androidx.compose.runtime.key\n' if line.startswith('import androidx.compose.runtime.Composable\n') else line for line in scr.splitlines(True))
screen.write_text(scr,encoding='utf8')

# Re-apply after all screen snapshot edits above.
section(screen, '  LaunchedEffect(videoId) {', '  val embeddedControls =', '''  LaunchedEffect(videoId,sourceResolutionRevision) {
    isLoadingTracks=true;isVideoReady=false;embedFailed=false;videoRecoveryMessage=null
    exoPlayer.stop();exoPlayer.clearMediaItems();selectedTrack=null;tracks=emptyList()
    val canonicalTrackId=videoId
    val manual=echo.music.iad1tya.ui.musicdesign.readManualSource(context,canonicalTrackId,true)
    val ids:List<String> = when {
      manual!=null -> listOf(manual)
      isEpisode || mediaMetadata?.musicVideoType=="MUSIC_VIDEO_TYPE_OMV" -> listOf(canonicalTrackId)
      else -> {
        val official=runCatching { com.music.innertube.YouTube.officialCounterpart(canonicalTrackId) }.getOrNull()
        if(official!=null) listOf(official) else PodcastVideoProvider.findOfficialCandidates(
          echo.music.iad1tya.podcast.Originality.cleanTitle(title),author,mediaMetadata?.duration ?: 0,canonicalTrackId)
      }
    }
    fallbackVideoId=ids.firstOrNull()
    var resolved:List<VideoTrackOption> = emptyList()
    for(id in ids){resolved=PodcastVideoProvider.resolveVideoTracks(id);if(resolved.isNotEmpty()){fallbackVideoId=id;break}}
    tracks=resolved;isLoadingTracks=false
    val chosen=resolved.firstOrNull { it.height==720 } ?: resolved.firstOrNull {it.height==1080} ?: resolved.firstOrNull()
    selectedTrack=chosen
    if(chosen!=null){exoPlayer.setMediaSource(buildMediaSource(context,chosen,okHttpClient));exoPlayer.prepare();exoPlayer.seekTo(playerConnection.player.currentPosition.coerceAtLeast(0L));exoPlayer.play()}
  }

''')
