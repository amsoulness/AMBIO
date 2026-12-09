package echo.music.iad1tya.listentogether
import org.junit.Test
import org.junit.Assert.*
class TrackSyncPolicyTest {
 @Test fun playingHostDoesNotSuppressNextTrackWhileSending(){assertTrue(TrackSyncPolicy.mayBroadcast(true,true,true,true));assertFalse(TrackSyncPolicy.mayBroadcast(true,true,true,false))}
 @Test fun rapidRemoteSkipsRejectOlderSequence(){val order=RemoteTrackOrder();assertTrue(order.accept("host",1,10));assertTrue(order.accept("host",3,30));assertFalse(order.accept("host",2,20));assertFalse(order.accept("host",3,30));assertTrue(order.accept("host",4,40))}
 @Test fun hostTransferResetsSequence(){val order=RemoteTrackOrder();assertTrue(order.accept("old",100,1000));assertTrue(order.accept("new",1,1))}
 @Test fun legacyServerFallbackUsesTimestamp(){val order=RemoteTrackOrder();assertTrue(order.accept("host",null,50));assertFalse(order.accept("host",null,40));assertTrue(order.accept("host",null,51))}
 @Test fun seekTargetCompensatesOnlyWhenPlaying(){assertEquals(2500L,TrackSyncPolicy.target(1000,true,100,1600));assertEquals(1000L,TrackSyncPolicy.target(1000,false,100,1600));assertEquals(16000L,TrackSyncPolicy.target(1000,true,0,999999))}
 @Test fun absentExtensionsRemainCompatible(){val order=RemoteTrackOrder();assertTrue(order.accept("host",null,null));assertTrue(order.accept("host",null,null))}
}
