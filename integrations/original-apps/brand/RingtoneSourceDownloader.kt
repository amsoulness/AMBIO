package echo.music.iad1tya.utils

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Resumes only validated byte ranges; never appends a server's full response to a partial file. */
object RingtoneSourceDownloader {
  fun download(url: String, headers: Map<String, String>, target: File,
               checkCancelled: () -> Unit = {}, progress: (Long, Long) -> Unit = { _, _ -> }) {
    var validator: String? = null
    var expected = -1L
    var failure: IOException? = null
    repeat(4) {
      checkCancelled()
      val offset = target.takeIf { it.exists() }?.length() ?: 0L
      val connection = URL(url).openConnection() as HttpURLConnection
      try {
        connection.connectTimeout = 20_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "Mozilla/5.0")
        headers.filterKeys { !it.equals("Range", true) && !it.equals("Accept-Encoding", true) }
          .forEach { (k,v) -> connection.setRequestProperty(k,v) }
        connection.setRequestProperty("Accept-Encoding", "identity")
        if (offset > 0) {
          connection.setRequestProperty("Range", "bytes=$offset-")
          validator?.let { connection.setRequestProperty("If-Range", it) }
        }
        val code = connection.responseCode
        if (code == 416 && expected > 0 && offset == expected) return
        if (code !in listOf(200,206)) throw IOException("Audio server returned HTTP $code")
        val range = connection.getHeaderField("Content-Range")?.let {
          Regex("bytes (\\d+)-(\\d+)/(\\d+|\\*)").matchEntire(it.trim())
        }
        val append = code == 206 && offset > 0
        if (code == 206 && (range == null || range.groupValues[1].toLong() != offset)) {
          target.delete()
          throw IOException("Audio server returned an invalid download range")
        }
        val nextValidator = connection.getHeaderField("ETag") ?: connection.getHeaderField("Last-Modified")
        if (append && validator != null && nextValidator != null && validator != nextValidator) {
          target.delete()
          validator = null
          throw IOException("Audio source changed; restarting download")
        }
        validator = nextValidator
        val length = connection.contentLengthLong
        expected = range?.groupValues?.get(3)?.toLongOrNull() ?: if (length >= 0) (if(append) offset else 0L)+length else -1
        val start = if(append) offset else 0L
        var received = 0L
        connection.inputStream.use { input ->
          java.io.FileOutputStream(target, append).use { output ->
            val buffer = ByteArray(32*1024)
            while (true) {
              checkCancelled()
              val count = input.read(buffer)
              if (count < 0) break
              output.write(buffer,0,count)
              received += count
              progress(start+received,expected)
            }
          }
        }
        if (length >= 0 && received != length || expected > 0 && target.length() != expected)
          throw IOException("Audio download interrupted")
        if (target.length() <= 0) throw IOException("Audio server returned an empty file")
        return
      } catch (e: IOException) { failure=e }
      finally { connection.disconnect() }
    }
    throw failure ?: IOException("Audio download failed")
  }
}
