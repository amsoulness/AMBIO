"""Keep the generated Android release overlay aligned with current upstream APIs."""
from pathlib import Path
import re
import shutil

root = Path(__file__).resolve().parents[2]
echo = root / '.ambient-build/echo'

def edit(relative, transform):
    path = echo / relative
    if not path.is_file():
        return
    text = path.read_text(encoding='utf-8')
    updated = transform(text)
    if updated != text:
        path.write_text(updated, encoding='utf-8')

def updater_models(text):
    old = 'data class AmbioRelease(val version:String,val code:Long?,val url:String,val notes:String="",val draft:Boolean=false,val prerelease:Boolean=false)'
    new = '''data class AmbioRelease(
 val version:String,val code:Long?,val url:String,val notes:String="",val draft:Boolean=false,val prerelease:Boolean=false,
 val size:Long=0,val sha256:String="",val notesUrl:String="",val checksumUrl:String="",val warning:String="",
) { val isMainApk:Boolean get()=AmbioUpdatePolicy.isMainApk(url) }'''
    if old in text:
        text = text.replace(old, new)
    if ' fun isMainApk(url:String)' not in text:
        text = text.replace('object AmbioUpdatePolicy {', r'''object AmbioUpdatePolicy {
 private val mainApkName=Regex("AMBIO-v?\\d+\\.\\d+\\.\\d+(?:-[0-9A-Za-z.-]+)?\\.apk",RegexOption.IGNORE_CASE)
 fun isMainApk(url:String):Boolean {
  if(!url.startsWith("https://github.com/amsoulness/AMBIO/releases/download/"))return false
  val asset=url.substringBefore('?').substringBefore('#').substringAfterLast('/')
  return mainApkName.matches(asset)
 }''')
    if 'private val mainApkName=' not in text:
        text = text.replace('object AmbioUpdatePolicy {', 'object AmbioUpdatePolicy {\n private val mainApkName=Regex("AMBIO-v?\\\\d+\\\\.\\\\d+\\\\.\\\\d+(?:-[0-9A-Za-z.-]+)?\\\\.apk",RegexOption.IGNORE_CASE)')
    text = text.replace(
        ' fun isMainApk(url:String)=url.startsWith("https://github.com/amsoulness/AMBIO/releases/download/")&&url.substringBefore(\'?\').endsWith(".apk",true)',
        r''' fun isMainApk(url:String):Boolean {
  if(!url.startsWith("https://github.com/amsoulness/AMBIO/releases/download/"))return false
  val asset=url.substringBefore('?').substringBefore('#').substringAfterLast('/')
  return mainApkName.matches(asset)
 }''',
    )
    text = text.replace(
        'it.url.startsWith("https://github.com/amsoulness/AMBIO/releases/download/")&&it.url.substringBefore(\'?\').endsWith(".apk",true)',
        'isMainApk(it.url)',
    )
    return text

comparator = echo / 'app/src/main/kotlin/echo/music/iad1tya/ui/musicdesign/AmbioVersionComparator.kt'
comparator.parent.mkdir(parents=True, exist_ok=True)
shutil.copyfile(root / 'integrations/music-final/AmbioVersionComparator.kt', comparator)
edit('app/src/main/kotlin/echo/music/iad1tya/ui/musicdesign/AmbioVersionComparator.kt', updater_models)

def service(text):
    text = text.replace('      ambientNotification.lyricLine=line\n', '')
    text = re.sub(
        r'    lyricsHelper\.bestUpdates\.collect\(scope\) \{.*?\n    \}\n\n',
        '', text, count=1, flags=re.S,
    )
    return text

edit('app/src/main/kotlin/com/music/echo/playback/MusicService.kt', service)

def providers(text):
    old = 'val result=withContext(Dispatchers.IO){helper.fetchCandidate(track,(if(name=="Local")LocalLrcProvider(context) else LyricsProviderRegistry.getProviderByName(name)!!),index,fresh=true)}'
    new = 'val provider=if(name=="Local") LocalLrcProvider(context) else LyricsProviderRegistry.getProviderByName(name)!!\n           val result=withContext(Dispatchers.IO){helper.fetchCandidates(track,listOf(provider)).firstOrNull()}'
    return text.replace(old, new)

edit('app/src/main/kotlin/com/music/echo/ui/musicdesign/MusicProviderManager.kt', providers)

def thumbnails(text):
    text = text.replace(',participates=isCurrentItem)', ')')
    text = text.replace(',morphSlot=echo.music.iad1tya.ui.musicdesign.ArtworkMorphSlot.MINI', '')
    return text

edit('app/src/main/kotlin/com/music/echo/ui/player/Thumbnail.kt', thumbnails)
edit('app/src/main/kotlin/com/music/echo/ui/player/FloatingMiniPlayer.kt', thumbnails)
edit('app/src/main/kotlin/com/music/echo/ui/player/MiniPlayer.kt', thumbnails)
print('Generated release overlay aligned with current updater, lyrics, notification, and thumbnail APIs.')
