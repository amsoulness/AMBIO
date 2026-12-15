from pathlib import Path
import shutil
import re

repo = Path(__file__).resolve().parents[2]
build = repo / '.ambient-build/echo'
source = Path(__file__).parent
app = build / 'app/src/main/kotlin/com/music/echo'

# Canonical song identity searches use a fixed WEB_REMIX version and locale.
yt = build / 'innertube/src/main/kotlin/com/music/innertube/YouTube.kt'
yt_text = yt.read_text(encoding='utf-8')
yt_text = yt_text.replace(
    '''    setLogin: Boolean? = null,
  ): Result<SearchResult> = runCatching {
    val response =
      innerTube.search(WEB_REMIX, query, filter.value, setLogin = setLogin).body<SearchResponse>()''',
    '''    setLogin: Boolean? = null,
    canonicalIdentity: Boolean = false,
  ): Result<SearchResult> = runCatching {
    val canonicalClient = WEB_REMIX.copy(clientVersion = "1.20260101.01.00")
    val response = innerTube.search(
      client = if (canonicalIdentity) canonicalClient else WEB_REMIX,
      query = query,
      params = filter.value,
      setLogin = setLogin,
      localeOverride = if (canonicalIdentity) YouTubeLocale(gl = "US", hl = "en") else null,
    ).body<SearchResponse>()''', 1)
yt_text = yt_text.replace(
    '      val FILTER_SONG = SearchFilter("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")',
    '      val FILTER_SONG = SearchFilter("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")\n      val FILTER_CANONICAL_SONG = SearchFilter("EgWKAQIIAWoKEAoQAxAEEAkQBQ%3D%3D")', 1)
yt_text = re.sub(
    r'(?:      val FILTER_CANONICAL_SONG = SearchFilter\("EgWKAQIIAWoKEAoQAxAEEAkQBQ%3D%3D"\)\n)+',
    '      val FILTER_CANONICAL_SONG = SearchFilter("EgWKAQIIAWoKEAoQAxAEEAkQBQ%3D%3D")\n',
    yt_text,
)
yt.write_text(yt_text, encoding='utf-8')

inner = build / 'innertube/src/main/kotlin/com/music/innertube/InnerTube.kt'
inner_text = inner.read_text(encoding='utf-8')
inner_text = inner_text.replace(
    '''    continuation: String? = null,
    setLogin: Boolean? = null,
  ) = withRetry {
    // When [setLogin] is null''',
    '''    continuation: String? = null,
    setLogin: Boolean? = null,
    localeOverride: YouTubeLocale? = null,
  ) = withRetry {
    // When [setLogin] is null''', 1)
inner_text = inner_text.replace(
    'context = client.toContext(locale, visitorData, if (effectiveLogin) dataSyncId else null),\n          query = query,',
    'context = client.toContext(localeOverride ?: locale, visitorData, if (effectiveLogin) dataSyncId else null),\n          query = query,', 1)
inner.write_text(inner_text, encoding='utf-8')

shutil.copyfile(source / 'CanonicalAudioMatching.kt', app / 'spotify/CanonicalAudioMatching.kt')
resolver = app / 'spotify/SpotifyPlaybackResolver.kt'
text = resolver.read_text(encoding='utf-8')
text = text.replace('val fastCached = getCached(track.id)', 'val fastCached = getCached(track)', 1)
text = text.replace('val cachedSong = synchronized(trackCache) { trackCache[track.id] }', 'val cachedSong = synchronized(trackCache) { trackCache[cacheKey(track)] }', 1)
text = text.replace('synchronized(trackCache) { trackCache[track.id] = resolved }', 'synchronized(trackCache) { trackCache[cacheKey(track)] = resolved }', 1)
old_cache = '  open fun getCached(trackId: String): SongItem? = synchronized(trackCache) { trackCache[trackId] }'
new_cache = '''  private fun cacheKey(track: SpotifyTrack): String =
    "v2|${track.id}|${track.name.trim().lowercase()}|${track.artists.joinToString("|") { it.name.trim().lowercase() }}|${track.durationMs}"

  open fun getCached(track: SpotifyTrack): SongItem? = synchronized(trackCache) { trackCache[cacheKey(track)] }

  /** Legacy ID-only reads cannot validate metadata and do not access the versioned cache. */
  open fun getCached(trackId: String): SongItem? = null'''.replace('\n+', '\n')
if old_cache in text:
    text = text.replace(old_cache, new_cache, 1)
start = text.index('  private suspend fun findBestMatch(')
end = text.index('\n  open suspend fun resolveTracks(', start)
replacement = '''  private suspend fun findBestMatch(track: SpotifyTrack, hideExplicit: Boolean): SongItem? {
    val firstArtist = track.artists.firstOrNull()?.name.orEmpty().trim()
    val queries = listOf(SpotifyMapper.buildSearchQuery(track), "${track.name} $firstArtist", track.name)
      .map(String::trim).filter(String::isNotBlank).distinct()
    val candidates = linkedMapOf<String, SongItem>()
    for (query in queries) {
      for (login in listOf(false, null)) {
      YouTube.search(query, YouTube.SearchFilter.FILTER_CANONICAL_SONG, setLogin = login, canonicalIdentity = true).getOrNull()
          ?.items?.filterIsInstance<SongItem>()?.filter { !hideExplicit || !it.explicit }
          ?.forEach { candidates.putIfAbsent(it.id, it) }
      }
    }
    val original = CanonicalAudioMatching.select(track, candidates.values.toList())
    if (original != null || hideExplicit) return original
    val alternatives = echo.music.iad1tya.podcast.MusicSources.search(queries.firstOrNull() ?: return null,false)
    return CanonicalAudioMatching.select(track,alternatives.map { it.song })
  }
'''.replace('\n+', '\n')
text = text[:start] + replacement + text[end:]
resolver.write_text(text, encoding='utf-8')

playlist_vm = app / 'ui/screens/playlist/SpotifyPlaylistDetailViewModel.kt'
text = playlist_vm.read_text(encoding='utf-8')
text = text.replace('spotifyPlaybackResolver.getCached(t.id)', 'spotifyPlaybackResolver.getCached(t)')
text = text.replace('spotifyPlaybackResolver.getCached(nextTrack.id)', 'spotifyPlaybackResolver.getCached(nextTrack)')
text = text.replace('spotifyPlaybackResolver.getCached(prevTrack.id)', 'spotifyPlaybackResolver.getCached(prevTrack)')
playlist_vm.write_text(text, encoding='utf-8')

queue = app / 'spotify/SpotifyQueue.kt'
text = queue.read_text(encoding='utf-8')
old = 'val item = resolvedMap[track.id]?.toMediaItem() ?: preloadItem?.toMediaItem()'
new = '''val item = resolvedMap[track.id]?.toMediaItem() ?: preloadItem?.takeIf { fallback ->
            val titleMatches = echo.music.iad1tya.spotify.SpotifyMapper.titleSimilarity(track.name, fallback.title) >= 0.60
            val durationMatches = track.durationMs <= 0 || fallback.duration <= 0 || kotlin.math.abs(track.durationMs / 1000 - fallback.duration) <= 25
            titleMatches && durationMatches
          }?.toMediaItem()'''
text = text.replace(old, new, 1)
needle = '      val safeIndex =\n        if (resolvedItems.isNotEmpty()) {'
guard = '''      val selectedTrackWasQueued = initialWindow.getOrNull(safeStartIndex - from)?.let { selected ->
        resolvedItems.any { it.mediaId == resolvedMap[selected.id]?.id || it.mediaId == preloadItem?.id }
      } == true
      if (!selectedTrackWasQueued) {
        isInitialized = true
        return@withContext Queue.Status(title = title, items = emptyList(), mediaItemIndex = 0)
      }

'''
if needle in text:
    text = text.replace(needle, guard + needle, 1)
text = text.replace(guard + guard, guard, 1)
first_guard = text.find('      val selectedTrackWasQueued =')
second_guard = text.find('      val selectedTrackWasQueued =', first_guard + 1)
if second_guard >= 0:
    safe_index = text.find('      val safeIndex =', second_guard)
    if safe_index < 0:
        raise SystemExit('Spotify queue selected-track validation cleanup point changed')
    text = text[:second_guard] + text[safe_index:]
queue.write_text(text, encoding='utf-8')

# ExoPlayer's streamed-byte cache is keyed by media ID and survives process death. Invalidate
# legacy mappings once on upgrade; keep the separate downloaded-song cache intact.
module = app / 'di/AppModule.kt'
text = module.read_text(encoding='utf-8')
text = text.replace(
    '    val cacheSize = context.dataStore[MaxSongCacheSizeKey] ?: 1024',
    '    val requestedCacheSize = context.dataStore[MaxSongCacheSizeKey] ?: 200\n    val cacheSize = if (requestedCacheSize == -1) -1 else requestedCacheSize.coerceAtMost(200)',
    1,
)
text = text.replace(
    '    val cacheSize = context.dataStore[MaxSongCacheSizeKey] ?: 1024',
    '    val requestedCacheSize = context.dataStore[MaxSongCacheSizeKey] ?: 200\n    val cacheSize = if (requestedCacheSize == -1) -1 else requestedCacheSize.coerceAtMost(200)',
    1,
)
old = '''    val requestedCacheSize = context.dataStore[MaxSongCacheSizeKey] ?: 200
    val cacheSize = if (requestedCacheSize == -1) -1 else requestedCacheSize.coerceAtMost(200)
    return SimpleCache(
      context.filesDir.resolve("exoplayer"),'''.replace('\n+', '\n')
new = '''    val requestedCacheSize = context.dataStore[MaxSongCacheSizeKey] ?: 200
    val cacheSize = if (requestedCacheSize == -1) -1 else requestedCacheSize.coerceAtMost(200)
    val cacheDir = context.filesDir.resolve("exoplayer")
    val migration = context.getSharedPreferences("ambio_stream_cache", Context.MODE_PRIVATE)
    if (migration.getInt("schema", 0) < 201) {
      runCatching {
        SimpleCache(cacheDir, NoOpCacheEvictor(), databaseProvider).let { oldCache ->
          oldCache.keys.toList().forEach(oldCache::removeResource)
          oldCache.release()
        }
      }
      migration.edit().putInt("schema", 201).apply()
    }
    return SimpleCache(
      cacheDir,'''.replace('\n+', '\n')
if old in text:
    text = text.replace(old, new, 1)
else:
    if 'ambio_stream_cache' not in text:
        raise SystemExit('Player stream cache migration insertion point changed')
module.write_text(text, encoding='utf-8')

# Exact media-library requests must resolve an exact local playlist or an actual YouTube playlist
# result; fuzzy local-name fallback previously substituted a different playlist's track list.
callback = app / 'playback/MediaLibrarySessionCallback.kt'
text = callback.read_text(encoding='utf-8')
old = '''    val match =
      database.playlistsByCreateDateAsc().first().firstOrNull {
        searchWords(it.playlist.name) == words
      } ?: database.searchPlaylists(query).first().firstOrNull().takeUnless { exact } ?: return null'''.replace('\n+', '\n')
new = '''    val match =
      database.playlistsByCreateDateAsc().first().firstOrNull {
        searchWords(it.playlist.name) == words
      } ?: return null'''.replace('\n+', '\n')
text = text.replace(old, new, 1)
callback.write_text(text, encoding='utf-8')

yt_queue = build / 'playback/src/main/kotlin/echo/music/iad1tya/playback/queues/YouTubePlaylistQueue.kt'
text = yt_queue.read_text(encoding='utf-8')
text = text.replace('mediaItemIndex = startIndex,', 'mediaItemIndex = startIndex.coerceIn(0, (playlistPage.songs.size - 1).coerceAtLeast(0)),', 1)
yt_queue.write_text(text, encoding='utf-8')

test = build / 'app/src/test/kotlin/com/music/echo/spotify/CanonicalAudioMatchingTest.kt'
test.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(source / 'CanonicalAudioMatchingTest.kt', test)
queue_test = build / 'app/src/test/kotlin/com/music/echo/spotify/SpotifyQueueMismatchTest.kt'
shutil.copyfile(source / 'SpotifyQueueMismatchTest.kt', queue_test)
youtube_test = build / 'app/src/test/kotlin/com/music/echo/spotify/YouTubePlaylistQueueIdentityTest.kt'
shutil.copyfile(source / 'YouTubePlaylistQueueIdentityTest.kt', youtube_test)
