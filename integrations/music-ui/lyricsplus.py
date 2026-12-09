from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
echo=root/'.ambient-build/echo'
module=echo/'youlyplus/src/main/kotlin/com/music/youlyplus'
shutil.copyfile(Path(__file__).with_name('LyricsPlusTimeline.kt'),module/'LyricsPlusTimeline.kt')
p=module/'models/LyricsResponse.kt';s=p.read_text(encoding='utf-8')
if 'data class LyricElement' not in s:
 s=s.replace('data class LyricsItem(', 'data class LyricsItem(\n  val element: LyricElement? = null,\n  val isBackground: Boolean? = null,',1)
 s+='\n@Serializable\ndata class LyricElement(val singer:String?=null,val key:String?=null,val songPartIndex:Int?=null)\n'
p.write_text(s,encoding='utf-8')
p=module/'YouLyPlus.kt';s=p.read_text(encoding='utf-8')
a=s.index('  private fun List<com.music.youlyplus.models.LyricsItem>.convertToLrc()')
b=s.index('  private fun formatTime(',a)
s=s[:a]+'  private fun List<com.music.youlyplus.models.LyricsItem>.convertToLrc():String? = LyricsPlusTimeline.encode(this)\n\n'+s[b:]
p.write_text(s,encoding='utf-8')
# Exact service order requested for Music; cache and explicit source selection remain.
p=echo/'lyrics/src/main/kotlin/echo/music/iad1tya/lyrics/LyricsHelper.kt';s=p.read_text(encoding='utf-8')
a=s.index('        val providers = resolveLyricsProviders()',s.index('    private suspend fun lookup('))
b=s.index('        val orderFirst =',a)
if 'AMBIO LyricsPlus priority' not in s[a:b]:
 s=s[:a]+"""        // AMBIO LyricsPlus priority: no parallel fallback can race the primary source.
        val providers = resolveLyricsProviders()
        var plainFallback:LyricsWithProvider?=null
        for(name in listOf("YouLyPlus","LrcLib")) {
            val provider=LyricsProviderRegistry.getProviderByName(name)?:continue
            if(!provider.isEnabled(context))continue
            val candidate=withTimeoutOrNull(12000L) { fetchCandidate(mediaMetadata,provider,0) }?:continue
            if(LyricsUtils.syncKind(candidate.lyrics)>=LyricsUtils.SyncKind.LINE) {
                return LyricsWithProvider(candidate.lyrics,candidate.providerName).also { bestCache.put(mediaMetadata.id,it) }
            }
            if(plainFallback==null)plainFallback=LyricsWithProvider(candidate.lyrics,candidate.providerName)
        }
        if(plainFallback!=null)return plainFallback.also { bestCache.put(mediaMetadata.id,it) }
"""+s[b:]
p.write_text(s,encoding='utf-8')
print('LyricsPlus timeline metadata and Music priority integration applied.')

test=echo/'lyrics/src/test/kotlin/echo/music/iad1tya/lyrics/LyricsPlusTimelineTest.kt'
shutil.copyfile(Path(__file__).with_name('LyricsPlusTimelineTest.kt'),test)

p=echo/'app/src/main/kotlin/com/music/echo/ui/component/Lyrics.kt';s=p.read_text(encoding='utf-8')
if 'alignment = when (item.agent)' not in s:
 marker='              accentColor = expressiveAccent,'
 s=s.replace(marker,marker+\
 '\n              alignment = when (item.agent) { "v2" -> echo.music.iad1tya.ui.player.LyricsAlignment.END; "v1000" -> echo.music.iad1tya.ui.player.LyricsAlignment.CENTER; else -> if(item.isBackground) echo.music.iad1tya.ui.player.LyricsAlignment.CENTER else echo.music.iad1tya.ui.player.LyricsAlignment.START },',1)
p.write_text(s,encoding='utf-8')
