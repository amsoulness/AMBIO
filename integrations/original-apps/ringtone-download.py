from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2];echo=root/'.ambient-build/echo';here=Path(__file__).parent
p=echo/'app/src/main/kotlin/com/music/echo/utils/RingtoneHelper.kt';s=p.read_text(encoding='utf-8-sig')
if 'RingtoneSourceDownloader.download' not in s:
 a=s.index('  suspend fun getStreamUrl(');b=s.index('  suspend fun downloadAndTrimAsRingtone(',a)
 s=s[:a]+'''  private suspend fun getStreamSource(context: Context, songId: String): YTPlayerUtils.PlaybackData? =
     withContext(Dispatchers.IO) {
       val manager = context.getSystemService<ConnectivityManager>() ?: return@withContext null
       YTPlayerUtils.playerResponseForPlayback(videoId = songId, audioQuality = AudioQuality.OPUS,
         connectivityManager = manager).getOrNull()
     }
 
   suspend fun getStreamUrl(context: Context, songId: String): String? =
     getStreamSource(context, songId)?.streamUrl
 
 '''+s[b:]
 a=s.index('        val streamUrl = getStreamUrl(context, songId)');b=s.index('        onProgress(0.6f,',a)
 s=s[:a]+'''        var downloaded = false
         var downloadFailure: java.io.IOException? = null
         val job = kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]
         for (attempt in 0 until 2) {
           val source = getStreamSource(context, songId)
             ?: throw java.io.IOException("Unable to refresh the audio stream. Please try again.")
           tempFile.delete()
           try {
             var lastPercent = -1
             RingtoneSourceDownloader.download(source.streamUrl, source.headers.orEmpty(), tempFile,
               checkCancelled = { if (job?.isActive == false) throw kotlinx.coroutines.CancellationException() },
               progress = { bytes, total ->
                 val percent = if (total > 0) ((bytes.toDouble()/total)*100).toInt().coerceIn(0,100) else 0
                 if (percent != lastPercent) {
                   lastPercent = percent
                   onProgress(0.1f + percent / 250f, "Downloading audio… $percent%")
                 }
               })
             downloaded = true
             break
           } catch (e: java.io.IOException) {
             downloadFailure=e
             onProgress(0.1f, "Connection interrupted. Refreshing audio source…")
           }
         }
         if (!downloaded) throw downloadFailure ?: java.io.IOException("Audio download failed. Please retry.")
 
 '''+s[b:]
 s=s.replace('''    withContext(Dispatchers.IO) {
       try {
         onProgress(0.05f, "Getting audio stream...")''','''    withContext(Dispatchers.IO) {
       val id = java.util.UUID.randomUUID().toString()
       val tempFile = File(context.cacheDir, "ringtone_source_$id")
       val trimmedFile = File(context.cacheDir, "ringtone_clip_$id.m4a")
       try {
         require(startMs >= 0 && endMs > startMs) { "Choose a valid ringtone range" }
         onProgress(0.05f, "Getting audio stream...")''')
 s=s.replace('        val trimmedFile = File(context.cacheDir, "trimmed_ringtone_$songId.m4a")','')
 s=s.replace('''      } catch (e: Exception) {
         e.printStackTrace()
         withContext(Dispatchers.Main) { onComplete(false, "Error: ${e.message}", null) }
       }
     }''','''      } catch (e: kotlinx.coroutines.CancellationException) {
         throw e
       } catch (e: Exception) {
         e.printStackTrace()
         withContext(Dispatchers.Main) { onComplete(false, "Could not save ringtone: ${e.message}. Tap Close and retry.", null) }
       } finally {
         tempFile.delete()
         trimmedFile.delete()
       }
     }''')
 p.write_text(s,encoding='utf-8')
shutil.copyfile(here/'brand/RingtoneSourceDownloader.kt',echo/'app/src/main/kotlin/com/music/echo/utils/RingtoneSourceDownloader.kt')
tests=echo/'core/src/test/kotlin/echo/music/iad1tya/utils';tests.mkdir(parents=True,exist_ok=True)
for name in ('RingtoneSourceDownloader.kt','RingtoneSourceDownloaderTest.kt'):
 shutil.copyfile(here/'brand'/name,tests/name)
print('Ringtone downloads preserve headers, resume validated ranges, retry and refresh URLs; temporary files always cleaned.')
