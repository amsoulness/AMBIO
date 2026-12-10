package echo.music.iad1tya.ui.musicdesign
import echo.music.iad1tya.lyrics.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class MusicUpgradeRegressionTest {
 @Test fun artworkSurvivesNullMetadataAndBothSettledHandoffs() {
  val state=ArtworkRetention();state.update("track-a","https://image/a");assertTrue(state.validTarget(44,44))
  assertFalse(state.showBase(true,true));assertTrue(state.showBase(false,true))
  state.update(null,null);state.update("","");assertEquals("track-a",state.mediaId);assertEquals("https://image/a",state.uri)
  assertTrue(state.showBase(false,false));state.update("track-b",null);assertNotNull(state.uri)
  state.update("track-b","https://image/b-hd");assertEquals("track-b",state.mediaId);assertTrue(state.showBase(false,true));assertFalse(state.validTarget(0,44))
 }
 @Test fun providerPriorityAndDisabledRules() {
  assertEquals(listOf("Local","LrcLib","YouLyPlus"),ProviderPolicy.order(listOf("Local","YouLyPlus","LrcLib"),"Local,LrcLib,LrcLib,unknown","Auto",emptySet()))
  assertEquals(listOf("LrcLib","Local"),ProviderPolicy.order(listOf("Local","YouLyPlus","LrcLib"),"Local,YouLyPlus,LrcLib","LrcLib",setOf("YouLyPlus")))
 }
 @Test fun currentlyAvailableLyricsProvidersAreGroupedFirstWithoutChangingSavedOrder() {
  assertEquals(listOf("Local","YouLyPlus","LrcLib","BetterLyrics"), ProviderPolicy.availableFirst(listOf("Local","YouLyPlus","LrcLib","BetterLyrics"),setOf("YouLyPlus","Local")))
 }
 @Test fun explicitLookupBypassesStaleCachedChoice(){val c=LyricSelectionCache<String,String>(2);c.put("song","old");assertEquals("old",c.get("song"));assertNull(c.get("song",true));c.put("song","new");assertEquals("new",c.get("song"))}
 @Test fun rateLimitAndInnerTimeoutFallBackWithoutLosingRows()=runTest {
  val pipeline=AlignedTranslation(listOf({_,_,_,_->error("HTTP 429")},{_,_,_,_->withTimeout(1){delay(20);emptyList()}},{lines,_,_,_->lines.map {"translated:$it"}}))
  val input=listOf("Hello","","♫","مرحبا","മലയാളം","हिन्दी","中文 🎵")
  val result=pipeline.translate(input,"en")!!;assertEquals(input.size,result.size);assertEquals("",result[1]);assertEquals("♫",result[2]);assertEquals("translated:中文 🎵",result.last())
 }
 @Test fun partialAndEmptyTranslationsAreNeverCached()=runTest {
  var calls=0;var good=false
  val pipeline=AlignedTranslation(listOf({lines,_,_,_->calls++;if(good)lines.map {"ok"}else listOf("")}))
  assertNull(pipeline.translate(listOf("a","b"),"en"));assertNull(pipeline.translate(listOf("a","b"),"en"));assertEquals(2,calls)
  good=true;assertEquals(listOf("ok","ok"),pipeline.translate(listOf("a","b"),"en"));pipeline.translate(listOf("a","b"),"en");assertEquals(3,calls)
 }
 @Test fun rapidPauseResumeRestoresVolumeAndCancelsPendingPause()=runTest {
  var volume=1f;var playing=true;val ramp=SafeVolumeRamp(this,{volume},{volume=it},{1f})
  ramp.request(false,200){playing=it};advanceTimeBy(80);assertTrue(volume<1f)
  ramp.request(true,180){playing=it};advanceUntilIdle();assertTrue(playing);assertEquals(1f,volume,0f)
 }
 @Test fun skipSeekCancellationAndFocusDuckRestoreSafeTarget()=runTest {
  var volume=1f;var target=1f;val ramp=SafeVolumeRamp(this,{volume},{volume=it},{target})
  repeat(3){ramp.request(false,200){};advanceTimeBy(40);ramp.cancel();assertEquals(1f,volume,0f)}
  target=.2f;ramp.request(true,200){};advanceUntilIdle();assertEquals(.2f,volume,0f)
  target=1f;ramp.cancel();assertEquals(1f,volume,0f)
 }
}
