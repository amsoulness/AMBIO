package echo.music.iad1tya.listentogether
import org.junit.Test
import org.junit.Assert.*
class PlaybackEnvelopeTest {
 @Test fun authoritativeTrackStateRoundTripsBothWireFormats(){
  for(format in MessageFormat.entries){
   val codec=MessageCodec(format,false)
   val original=PlaybackActionPayload(PlaybackActions.CHANGE_TRACK,trackId="new-track",position=250,trackInfo=TrackInfo("new-track","New song","Artist",duration=180000),isPlaying=true,sequence=123,clientTime=1000)
   val (_,bytes)=codec.decode(codec.encode(MessageTypes.PLAYBACK_ACTION,original))
   val result=codec.decodePayload(MessageTypes.SYNC_PLAYBACK,bytes,format) as PlaybackActionPayload
   assertEquals("new-track",result.trackId);assertEquals("new-track",result.trackInfo?.id);assertEquals(true,result.isPlaying);assertEquals(123L,result.sequence);assertEquals(250L,result.position)
  }
 }
 @Test fun legacyPayloadWithoutNewFieldsStillDecodes(){
  val codec=MessageCodec(MessageFormat.PROTOBUF,false)
  val (_,bytes)=codec.decode(codec.encode(MessageTypes.PLAYBACK_ACTION,PlaybackActionPayload(PlaybackActions.PLAY,trackId="a",position=0)))
  val result=codec.decodePayload(MessageTypes.SYNC_PLAYBACK,bytes,MessageFormat.PROTOBUF) as PlaybackActionPayload
  assertEquals("a",result.trackId);assertNull(result.isPlaying);assertNull(result.sequence)
 }
}
