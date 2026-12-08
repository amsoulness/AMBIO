package app.music

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class MusicContractTest {
    @Test
    fun `provider prefixes survive URL normalization`() {
        assertEquals("https://music.example/c", normalizeSourceUrl(" https://music.example/c/ "))
    }

    @Test
    fun `server credentials and query strings are rejected`() {
        assertFailsWith<IllegalArgumentException> { normalizeSourceUrl("https://user:secret@music.example") }
        assertFailsWith<IllegalArgumentException> { normalizeSourceUrl("https://music.example?q=song") }
        assertFailsWith<IllegalArgumentException> { normalizeSourceUrl("file:///music") }
    }

    @Test
    fun `Saavn optional null metadata does not discard a playable track`() {
        val track = musicJson.decodeFromString<MusicTrack>("""{"id":"abc","title":"Song","duration":null,"artworkURL":null,"albumArtworkURL":null}""")
        assertEquals("Song", track.title)
        assertEquals(0L, track.duration)
        assertEquals("", track.artworkURL)
    }

    @Test
    fun `tracks with equal IDs from different sources stay distinct`() {
        val first = MusicTrack("one", "Song", sourceUrl = "https://first.example")
        assertFalse(sameTrack(first, first.copy(sourceUrl = "https://second.example")))
    }

    @Test
    fun `library round trip preserves sources and saved tracks`() {
        val library = MusicLibrary(listOf(MusicSource("Lossless", "https://music.example/c", "LOSSLESS")), listOf(MusicTrack("one", "Song")))
        val restored = musicJson.decodeFromString<MusicLibrary>(musicJson.encodeToString(MusicLibrary.serializer(), library))
        assertEquals(library, restored)
    }
}
