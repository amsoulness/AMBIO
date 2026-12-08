package app.music

import app.utils.LocalNetworkAccess
import app.utils.httpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Url
import io.ktor.http.encodeURLPathPart
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal val musicJson = Json { ignoreUnknownKeys = true; coerceInputValues = true }

fun normalizeSourceUrl(raw: String): String {
    val url = Url(raw.trim())
    require(url.protocol.name in setOf("https", "http") && url.host.isNotBlank()) { "Enter an HTTP or HTTPS server URL." }
    require(url.user.isNullOrBlank() && url.password.isNullOrBlank()) { "Use a server URL without embedded credentials." }
    require(url.parameters.isEmpty() && url.fragment.isBlank()) { "Use the base URL without a query or fragment." }
    return url.toString().trimEnd('/')
}

class ExtensionCatalog(private val source: MusicSource) : MusicCatalog {
    private class SourceHttpException(val status: Int) : IllegalStateException("The source returned HTTP $status.")
    @Serializable private data class Tracks(val tracks: List<MusicTrack> = emptyList())
    @Serializable private data class Stream(val url: String, val encrypted: Boolean = false)
    @Serializable private data class Manifest(val name: String, val resources: List<String> = emptyList())

    suspend fun verify(): String {
        val manifestBody = try { request("manifest.json") } catch (failure: SourceHttpException) {
            if (failure.status != 404) throw failure
            val spec = musicJson.parseToJsonElement(request("swagger")).jsonObject
            require(spec["info"]?.jsonObject?.get("title")?.jsonPrimitive?.content == "JioSaavn API") { "This server is not a supported music source." }
            return "JioSaavn 320 kbps"
        }
        val manifest = musicJson.decodeFromString<Manifest>(manifestBody)
        require("search" in manifest.resources && "stream" in manifest.resources) { "This server does not offer music search and streaming." }
        return manifest.name
    }

    override suspend fun search(query: String): List<MusicTrack> {
        val result = musicJson.decodeFromString<Tracks>(request("search", query))
        return result.tracks.filter { it.id.isNotBlank() && it.title.isNotBlank() }.distinctBy { it.id }
            .map { it.copy(sourceUrl = source.baseUrl, sourceQuality = source.quality) }
    }

    override suspend fun audioUrl(track: MusicTrack): String {
        val stream = musicJson.decodeFromString<Stream>(request("stream/${track.id.encodeURLPathPart()}"))
        require(!stream.encrypted) { "This stream requires an unsupported encrypted player." }
        val url = Url(stream.url)
        require(url.protocol.name in setOf("http", "https") && url.host.isNotBlank()) { "The provider returned an invalid stream." }
        return stream.url
    }

    private suspend fun request(path: String, query: String? = null): String = withTimeout(30_000) {
        val base = normalizeSourceUrl(source.baseUrl)
        check(LocalNetworkAccess.ensure(LocalNetworkAccess.Purpose.Media, Url(base).host)) { "Local network access is required for this source." }
        val response = httpClient.get("$base/$path") {
            parameter("quality", source.quality)
            query?.let { parameter("q", it) }
        }
        if (response.status.value !in 200..299) throw SourceHttpException(response.status.value)
        response.bodyAsText()
    }
}
