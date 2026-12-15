package com.music.echo.spotify

import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import echo.music.iad1tya.playback.queues.YouTubePlaylistQueue
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class YouTubePlaylistQueueIdentityTest {
  @Test fun playlistQueueKeepsRealTrackIdsMetadataOrderAndSelectedIndex() = runBlocking {
    val actualTracks = listOf(
      SongItem("yt-a", "A", listOf(Artist("Artist A", "a")), duration = 181, thumbnail = "https://example.test/a.jpg"),
      SongItem("yt-b", "B", listOf(Artist("Artist B", "b")), duration = 202, thumbnail = "https://example.test/b.jpg"),
      SongItem("yt-c", "C", listOf(Artist("Artist C", "c")), duration = 163, thumbnail = "https://example.test/c.jpg"),
    )
    val status = YouTubePlaylistQueue(
      playlistId = "playlist-id", playlistTitle = "Actual Playlist", initialSongs = actualTracks, startIndex = 1,
    ).getInitialStatus()
    assertEquals(listOf("yt-a", "yt-b", "yt-c"), status.items.map { it.mediaId })
    assertEquals(listOf("A", "B", "C"), status.items.map { it.mediaMetadata.title.toString() })
    assertEquals(1, status.mediaItemIndex)
  }
}
