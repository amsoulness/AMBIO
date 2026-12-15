package com.music.echo.spotify

import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import echo.music.iad1tya.models.MediaMetadata
import echo.music.iad1tya.spotify.models.SpotifySimpleArtist
import echo.music.iad1tya.spotify.models.SpotifyTrack
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SpotifyQueueMismatchTest {
  private fun track(id: String, name: String) = SpotifyTrack(
    id = id, name = name, artists = listOf(SpotifySimpleArtist("artist", "Known Artist")), durationMs = 180_000,
  )

  @Test fun incorrectPreloadCannotReplaceAnUnresolvedSelectedPlaylistTrack() = runBlocking {
    val first = track("sp-first", "First Song")
    val selected = track("sp-selected", "Wanted Song")
    val realFirst = SongItem(
      id = "yt-first", title = "First Song", artists = listOf(Artist("Known Artist", "a")),
      duration = 180, thumbnail = "https://example.test/first.jpg",
    )
    val resolver = object : SpotifyPlaybackResolver() {
      override suspend fun resolveTracks(tracks: List<SpotifyTrack>, hideExplicit: Boolean) =
        mapOf(first.id to realFirst)
    }
    val wrongPreload = MediaMetadata(
      id = "yt-wrong", title = "Completely Different Song", artists = emptyList(), duration = 180,
      thumbnailUrl = null,
    )
    val status = SpotifyQueue(
      title = "Playlist", tracks = listOf(first, selected), startIndex = 1,
      preloadItem = wrongPreload, resolver = resolver,
    ).getInitialStatus()

    assertEquals(emptyList<androidx.media3.common.MediaItem>(), status.items)
    assertEquals(0, status.mediaItemIndex)
  }
}
