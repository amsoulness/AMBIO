from pathlib import Path
import shutil

root=Path(__file__).resolve().parents[2]
echo=root/'.ambient-build/echo'
here=Path(__file__).parent
p=echo/'app/src/main/kotlin/com/music/echo/utils/RingtoneHelper.kt'
s=p.read_text(encoding='utf-8-sig')

if 'RingtoneSourceDownloader.download' not in s:
    a=s.index('  suspend fun getStreamUrl(')
    b=s.index('  suspend fun downloadAndTrimAsRingtone(',a)
    s=s[:a]+'''  private suspend fun getStreamSource(context: Context, songId: String): YTPlayerUtils.PlaybackData? =
      withContext(Dispatchers.IO) {
        val manager = context.getSystemService<ConnectivityManager>() ?: return@withContext null
        YTPlayerUtils.playerResponseForPlayback(videoId = songId, audioQuality = AudioQuality.OPUS,
          connectivityManager = manager).getOrNull()
      }

  suspend fun getStreamUrl(context: Context, songId: String): String? =
      getStreamSource(context, songId)?.streamUrl

'''+s[b:]
    s=s.replace('''        val streamUrl = getStreamUrl(context, songId)
        if (streamUrl == null) {
          withContext(Dispatchers.Main) { onComplete(false, "Failed to get audio stream", null) }
          return@withContext
        }

        onProgress(0.1f, "Fetching audio...")

        val tempFile = File(context.cacheDir, "temp_ringtone_source_$songId")

        val connection = java.net.URL(streamUrl).openConnection()
        connection.connect()
        val contentLength = connection.contentLength.toLong()

        connection.getInputStream().use { input ->
          tempFile.outputStream().use { output ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            var totalBytesRead = 0L

            while (input.read(buffer).also { bytesRead = it } != -1) {
              output.write(buffer, 0, bytesRead)
              totalBytesRead += bytesRead

              if (contentLength > 0) {
                val progress = 0.1f + (totalBytesRead.toFloat() / contentLength) * 0.4f
                withContext(Dispatchers.Main) {
                  onProgress(progress, "Downloading... ${(progress * 100).toInt()}%")
                }
              }
            }
          }
        }

''','''        var downloaded = false
        var failure: java.io.IOException? = null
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
            failure=e
            onProgress(0.1f, "Connection interrupted. Refreshing audio source…")
          }
        }
        if (!downloaded) throw failure ?: java.io.IOException("Audio download failed. Please retry.")

''')
    s=s.replace('''        val trimmedFile = File(context.cacheDir, "trimmed_ringtone_$songId.m4a")
''','')
    method=s.index('  suspend fun downloadAndTrimAsRingtone(')
    block='    withContext(Dispatchers.IO) {'
    start=s.index(block,method)+len(block)
    if 'val ringtoneTempId' not in s:
        s=s[:start]+'''
      val ringtoneTempId = java.util.UUID.randomUUID().toString()
      val tempFile = File(context.cacheDir, "ringtone_source_$ringtoneTempId")
      val trimmedFile = File(context.cacheDir, "ringtone_clip_$ringtoneTempId.m4a")'''+s[start:]

p.write_text(s,encoding='utf-8')
shutil.copyfile(here/'brand/RingtoneSourceDownloader.kt',echo/'app/src/main/kotlin/com/music/echo/utils/RingtoneSourceDownloader.kt')
tests=echo/'core/src/test/kotlin/echo/music/iad1tya/utils'
tests.mkdir(parents=True,exist_ok=True)
for name in ('RingtoneSourceDownloader.kt','RingtoneSourceDownloaderTest.kt'):
    shutil.copyfile(here/'brand'/name,tests/name)
print('Ringtone download source resolution integration applied.')
