package echo.music.iad1tya.recognition

import android.media.AudioFormat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AudioResamplerTest {
  @Test fun pcm16StereoAndMonoResampleWithoutMedia3() = runBlocking {
    for (rate in listOf(44100, 48000)) for (channels in listOf(1, 2)) {
      val frames = rate / 10
      val pcm = ByteArray(frames * channels * 2)
      for (frame in 0 until frames) for (channel in 0 until channels) {
        val sample = if (channel == 0) 12000 else -4000
        val index = (frame * channels + channel) * 2
        pcm[index] = sample.toByte(); pcm[index + 1] = (sample shr 8).toByte()
      }
      val result = AudioResampler.resample(DecodedAudio(pcm, channels, rate, AudioFormat.ENCODING_PCM_16BIT), 16000).getOrThrow()
      assertEquals(1, result.channelCount)
      assertEquals(16000, result.sampleRate)
      assertEquals(3200, result.data.size)
      val sample = ((result.data[1].toInt() shl 8) or (result.data[0].toInt() and 0xff)).toShort().toInt()
      assertEquals(if(channels == 1) 12000 else 4000, sample)
    }
  }
}
