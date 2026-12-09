package app.player.resolver

import org.junit.Assert.*
import org.junit.Test

class HlsQualityTest {
  private val master="""#EXTM3U
#EXT-X-VERSION:6
#EXT-X-INDEPENDENT-SEGMENTS
#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="aac",NAME="Audio",DEFAULT=YES,URI="audio/main.m3u8"
#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="other",NAME="Other",URI="other.m3u8"
#EXT-X-STREAM-INF:BANDWIDTH=300000,CODECS="avc1.42,mp4a.40.2",RESOLUTION=640x360,AUDIO="aac"
low/video.m3u8
#EXT-X-STREAM-INF:BANDWIDTH=2000000,CODECS="avc1.4d,mp4a.40.2",RESOLUTION=1280x720,FRAME-RATE=30,AUDIO="aac"
high/video.m3u8
#EXT-X-STREAM-INF:BANDWIDTH=2400000,CODECS="vp09,mp4a.40.2",RESOLUTION=1280x720,FRAME-RATE=60,AUDIO="aac"
vp9/video.m3u8
"""
  @Test fun variantsKeepMatchingAudioAndAbsoluteUrls() {
    val choices=HlsQuality.parse("https://example.com/root/master.m3u8",master)
    assertEquals(listOf(360,720),choices.map { it.height })
    val hd=choices.last().playlist
    assertTrue(hd.contains("URI=\"https://example.com/root/audio/main.m3u8\""))
    assertTrue(hd.contains("https://example.com/root/high/video.m3u8"))
    assertFalse(hd.contains("low/video"));assertFalse(hd.contains("other.m3u8"));assertFalse(hd.contains("vp9/video"))
    assertEquals(1,hd.lineSequence().count { it.startsWith("#EXT-X-STREAM-INF:") })
  }
  @Test fun missingAudioGroupIsRejected() {
    try { HlsQuality.parse("https://example.com/master.m3u8",master.replace("GROUP-ID=\"aac\"","GROUP-ID=\"wrong\""));fail("Missing audio must not produce silent playback") }
    catch(_:IllegalArgumentException) { }
  }
  @Test fun webpageIsRejectedInsteadOfTreatedAsMedia() {
    try { HlsQuality.parse("https://example.com/master.m3u8","<html>Sign in</html>");fail("Must reject HTML") }
    catch(_:IllegalArgumentException) { }
  }
  @Test fun localFileReferencesAreRejected() {
    try { HlsQuality.parse("https://example.com/master.m3u8",master.replace("high/video.m3u8","file:///private/movie"));fail("Must reject local file URI") }
    catch(_:IllegalArgumentException) { }
  }
}
