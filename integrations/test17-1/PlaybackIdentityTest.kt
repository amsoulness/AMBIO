package echo.music.iad1tya.playback
import org.junit.Test
import org.junit.Assert.*
class PlaybackIdentityTest {
 @Test fun staleMetadataCannotReplaceActiveTrack(){assertFalse(PlaybackIdentity.accepts("b","a"));assertTrue(PlaybackIdentity.accepts("b","b"));assertFalse(PlaybackIdentity.accepts(null,null))}
 @Test fun outOfOrderQueueResponseIsRejected(){assertFalse(PlaybackIdentity.currentGeneration(1,2,true));assertFalse(PlaybackIdentity.currentGeneration(2,2,false));assertTrue(PlaybackIdentity.currentGeneration(2,2,true))}
 @Test fun cacheKeysBelongToOneTrack(){assertTrue(PlaybackIdentity.cacheBelongsTo("a","a"));assertTrue(PlaybackIdentity.cacheBelongsTo("a","a_diff"));assertFalse(PlaybackIdentity.cacheBelongsTo("b","a"));assertFalse(PlaybackIdentity.cacheBelongsTo("b",null))}
}
