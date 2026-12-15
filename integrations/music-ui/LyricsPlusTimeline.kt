package com.music.youlyplus

import com.music.youlyplus.models.LyricsItem
import java.util.Locale

/** Lossless bridge into AMBIO's timed-lyric parser: keep each supplied end time. */
object LyricsPlusTimeline {
    fun encode(lines:List<LyricsItem>):String? {
        if(lines.isEmpty())return null
        return lines.joinToString("\n") { line ->
            val singer=line.element?.singer?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{1,32}")) }
            val tokens=line.syllabus.orEmpty().filter { !it.text.isNullOrBlank() && it.time!=null }
            val background=line.isBackground==true || tokens.any { it.isBackground==true }
            val stamp=line.time?.let(::timestamp).orEmpty()
            val markers=(if(singer!=null)"{agent:$singer}" else "")+(if(background)"{bg}" else "")
            val text=line.text?.takeIf { it.isNotBlank() }?:tokens.joinToString("") { it.text.orEmpty() }
            val header=stamp+markers+text.replace('\n',' ')
            if(tokens.isEmpty() || line.time==null)header else {
                val timings=tokens.mapIndexed { index, token ->
                    val start=token.time!!.coerceAtLeast(0)
                    val end=token.duration?.takeIf { it>=0 }?.let { start+it }
                        ?:tokens.getOrNull(index+1)?.time?.coerceAtLeast(start)
                        ?:line.duration?.let { (line.time+it).coerceAtLeast(start) }?:start
                    // The legacy transport uses ':' and '|'; retain display text in header,
                    // while escaping delimiters in the timing fragments only.
                    val word=token.text.orEmpty().replace(':','：').replace('|','｜').replace('\n',' ')
                    "$word:${seconds(start)}:${seconds(end)}"
                }
                header+"\n<"+timings.joinToString("|")+">"
            }
        }
    }
    private fun seconds(ms:Long)=String.format(Locale.ROOT,"%.3f",ms/1000.0)
    private fun timestamp(ms:Long):String {
        val safe=ms.coerceAtLeast(0)
        return String.format(Locale.ROOT,"[%02d:%02d.%03d]",safe/60000,safe/1000%60,safe%1000)
    }
}
