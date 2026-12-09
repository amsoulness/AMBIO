package echo.music.iad1tya.ui.musicdesign
import org.junit.Test
import org.junit.Assert.*
class ArtworkMorphPolicyTest {
 @Test fun listAndRoomSlotsNeverParticipate(){val p=ArtworkMorphPolicy();assertFalse(p.enabled(ArtworkMorphSlot.NONE,true,false,false,true))}
 @Test fun settledReducedAndOtherSheetsDetachMorph(){val p=ArtworkMorphPolicy();assertFalse(p.enabled(ArtworkMorphSlot.MINI,false,false,false,true));assertFalse(p.enabled(ArtworkMorphSlot.MINI,true,true,false,true));assertFalse(p.enabled(ArtworkMorphSlot.FULL,true,false,true,true))}
 @Test fun inactiveMiniCannotRegister(){assertFalse(ArtworkMorphPolicy().enabled(ArtworkMorphSlot.MINI,true,false,false,false))}
 @Test fun oneSourceOneTargetAndCleanHandoff(){val p=ArtworkMorphPolicy();val a=Any();val b=Any();assertTrue(p.claim(ArtworkMorphSlot.MINI,a));assertFalse(p.claim(ArtworkMorphSlot.MINI,b));assertTrue(p.claim(ArtworkMorphSlot.FULL,b));p.release(ArtworkMorphSlot.MINI,b);assertTrue(p.owns(ArtworkMorphSlot.MINI,a));p.release(ArtworkMorphSlot.MINI,a);assertTrue(p.claim(ArtworkMorphSlot.MINI,b))}
 @Test fun keysArePlayerNamespaced(){assertEquals("player_morph_track-a",ArtworkMorphPolicy().key("track-a"))}
 @Test fun artworkSlotsRetainIndependently(){val a=ArtworkRetention();val b=ArtworkRetention();a.update("a","uri-a");b.update("b","uri-b");a.update(null,null);assertEquals("uri-a",a.uri);assertEquals("uri-b",b.uri);assertTrue(a.validTarget(40,40));assertFalse(a.validTarget(0,40))}
}
