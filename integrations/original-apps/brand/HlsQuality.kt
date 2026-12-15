package app.player.resolver

import java.net.URI

/** A complete master with one video variant and its associated audio/subtitle groups. */
data class HlsChoice(val label: String, val height: Int, val playlist: String)

object HlsQuality {
  private val attributes = Regex("([A-Z0-9-]+)=(\"[^\"]*\"|[^,]*)")
  private fun attrs(line: String) = attributes.findAll(line.substringAfter(':')).associate {
    it.groupValues[1] to it.groupValues[2].removeSurrounding("\"")
  }
  private fun absolute(base: URI, value: String): String {
    val uri = base.resolve(value)
    require(uri.scheme in setOf("https", "http") && uri.host != null && uri.userInfo == null) { "Invalid playlist URL" }
    return uri.toASCIIString()
  }
  private fun rewrite(base: URI, line: String) = Regex("URI=\"([^\"]+)\"").replace(line) {
    "URI=\"${absolute(base,it.groupValues[1])}\""
  }
  fun parse(url: String, text: String): List<HlsChoice> {
    require(text.length <= 1024*1024 && text.trimStart('\uFEFF', ' ', '\r', '\n').startsWith("#EXTM3U")) { "Source did not return an HLS playlist" }
    val base = URI(url)
    val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    val media = lines.filter { it.startsWith("#EXT-X-MEDIA:") }
    data class Variant(val line: String,val uri: String,val height: Int,val fps: Double,val rank: Int,val bandwidth: Long)
    val variants = mutableListOf<Variant>()
    for (i in lines.indices) {
      val line = lines[i]
      if (!line.startsWith("#EXT-X-STREAM-INF:")) continue
      val a=attrs(line)
      val height=a["RESOLUTION"]?.substringAfter('x')?.toIntOrNull()?.takeIf { it>0 } ?: continue
      val next=lines.getOrNull(i+1)?.takeUnless { it.startsWith('#') } ?: continue
      val codecs=a["CODECS"].orEmpty()
      val fps=a["FRAME-RATE"]?.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 30.0
      val rank=(if(codecs.contains("avc1"))0 else 100)+(if(a["VIDEO-RANGE"] in listOf(null,"SDR"))0 else 50)+
        (if(codecs.contains("mp4a.40.2"))0 else 10)+(if(fps<=30.1)0 else 1)
      variants += Variant(line,absolute(base,next),height,fps,rank,a["BANDWIDTH"]?.toLongOrNull() ?: Long.MAX_VALUE)
    }
    return variants.groupBy { it.height }.toSortedMap().map { (height, choices) ->
      val v=choices.minWith(compareBy<Variant> { it.rank }.thenBy { it.bandwidth })
      val selected=attrs(v.line)
      val groups=media.filter { row ->
        val a=attrs(row)
        when(a["TYPE"]) {
          "AUDIO" -> a["GROUP-ID"]==selected["AUDIO"]
          "SUBTITLES" -> a["GROUP-ID"]==selected["SUBTITLES"]
          "CLOSED-CAPTIONS" -> a["GROUP-ID"]==selected["CLOSED-CAPTIONS"]
          else -> false
        }
      }
      // Keep the audio group rather than sending a silent video-only child to a native engine.
      for(type in listOf("AUDIO","SUBTITLES")) {
        selected[type]?.let { id -> require(groups.any { attrs(it)["TYPE"]==type && attrs(it)["GROUP-ID"]==id }) { "Missing HLS $type group" } }
      }
      val headers=lines.filter { it.startsWith("#EXT-X-VERSION:") || it=="#EXT-X-INDEPENDENT-SEGMENTS" }
      val playlist=(listOf("#EXTM3U")+headers+groups.map { rewrite(base,it) }+v.line+v.uri).joinToString("\n",postfix="\n")
      HlsChoice("${height}p"+(if(v.fps>30.1) " · ${v.fps.toInt()}fps" else ""),height,playlist)
    }
  }
}
