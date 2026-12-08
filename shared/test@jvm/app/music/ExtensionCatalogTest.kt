package app.music

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ExtensionCatalogTest {
    @Test
    fun `the original 320 kbps server can be recognized without a manifest`() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/manifest.json") { exchange ->
            exchange.sendResponseHeaders(404, -1)
            exchange.close()
        }
        server.createContext("/swagger") { exchange ->
            val body = """{"info":{"title":"JioSaavn API"}}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val catalog = ExtensionCatalog(MusicSource("Saavn", "http://127.0.0.1:${server.address.port}"))
            assertEquals("JioSaavn 320 kbps", catalog.verify())
        } finally { server.stop(0) }
    }

    @Test
    fun `extension manifest search and playback use the provider prefix`() = runBlocking {
        val requests = mutableListOf<String>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/c/") { exchange ->
            synchronized(requests) { requests += exchange.requestURI.toString() }
            val body = when (exchange.requestURI.path) {
                "/c/manifest.json" -> """{"name":"Fixture lossless","resources":["search","stream"]}"""
                "/c/search" -> """{"tracks":[{"id":"one","title":"Song","artist":null,"duration":null,"artworkURL":null}]}"""
                "/c/stream/one" -> """{"url":"https://audio.example/song.flac","format":"flac","encrypted":false}"""
                else -> "{}"
            }.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val base = "http://127.0.0.1:${server.address.port}/c"
            val catalog = ExtensionCatalog(MusicSource("Lossless", base, "LOSSLESS"))
            assertEquals("Fixture lossless", catalog.verify())
            val tracks = catalog.search("a & b")
            assertEquals(base, tracks.single().sourceUrl)
            assertEquals("", tracks.single().artist)
            assertEquals("https://audio.example/song.flac", catalog.audioUrl(tracks.single()))
            assertEquals(3, requests.size)
            assertEquals(true, requests[1].contains("quality=LOSSLESS"))
            assertEquals(true, requests[1].contains("q=a+%26+b") || requests[1].contains("q=a%20%26%20b"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `a non-addon server is not accepted`(): Unit = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/manifest.json") { exchange ->
            val body = """{"name":"Not an addon","resources":[]}""".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val catalog = ExtensionCatalog(MusicSource("Invalid", "http://127.0.0.1:${server.address.port}"))
            assertFailsWith<IllegalArgumentException> { catalog.verify() }
        } finally {
            server.stop(0)
        }
    }
}
