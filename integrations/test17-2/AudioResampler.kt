package echo.music.iad1tya.recognition

import android.media.AudioFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class DecodedAudio(val data: ByteArray, val channelCount: Int, val sampleRate: Int, val pcmEncoding: Int)

/** PCM16 little-endian linear interpolation, with a single output allocation. */
object AudioResampler {
  suspend fun resample(decodedAudio: DecodedAudio, outputSampleRate: Int): Result<DecodedAudio> =
    withContext(Dispatchers.Default) {
      try {
        require(decodedAudio.pcmEncoding == AudioFormat.ENCODING_PCM_16BIT) { "PCM16 required" }
        require(decodedAudio.channelCount > 0 && decodedAudio.sampleRate > 0 && outputSampleRate > 0)
        require(decodedAudio.data.size % (2 * decodedAudio.channelCount) == 0) { "Incomplete PCM frame" }
        val frames = decodedAudio.data.size / (2 * decodedAudio.channelCount)
        require(frames > 0) { "Empty PCM audio" }
        val outputCount = frames.toLong() * outputSampleRate / decodedAudio.sampleRate
        require(outputCount in 1..(Int.MAX_VALUE / 2).toLong()) { "Unsupported PCM length" }
        val outputFrames = outputCount.toInt()
        val result = ByteArray(outputFrames * 2)
        fun mono(frame: Int): Int {
          var sum = 0L
          val offset = frame * decodedAudio.channelCount * 2
          for (channel in 0 until decodedAudio.channelCount) {
            val index = offset + channel * 2
            sum += ((decodedAudio.data[index + 1].toInt() shl 8) or
              (decodedAudio.data[index].toInt() and 0xff)).toShort().toInt()
          }
          return (sum / decodedAudio.channelCount).toInt()
        }
        for (i in 0 until outputFrames) {
          if ((i and 4095) == 0) ensureActive()
          val numerator = i.toLong() * decodedAudio.sampleRate
          val base = (numerator / outputSampleRate).toInt().coerceAtMost(frames - 1)
          val next = (base + 1).coerceAtMost(frames - 1)
          val fraction = (numerator % outputSampleRate).toDouble() / outputSampleRate
          val sample = (mono(base) * (1.0 - fraction) + mono(next) * fraction)
            .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
          result[i * 2] = sample.toByte()
          result[i * 2 + 1] = (sample shr 8).toByte()
        }
        Result.success(DecodedAudio(result, 1, outputSampleRate, AudioFormat.ENCODING_PCM_16BIT))
      } catch (error: Exception) {
        ensureActive()
        Result.failure(error)
      }
    }
}
