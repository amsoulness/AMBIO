package echo.music.iad1tya.ui.musicdesign
import org.junit.Test
import org.junit.Assert.*
class AnimeMotionPolicyTest {
 @Test fun reducedMotionStopsAnime(){assertFalse(AnimeMotionPolicy.enabled("Everywhere",true,true,true))}
 @Test fun hiddenAndOffStopAnime(){assertFalse(AnimeMotionPolicy.enabled("Everywhere",true,false,false));assertFalse(AnimeMotionPolicy.enabled("Off",true,false,true))}
 @Test fun preferenceStopsAnime(){assertFalse(AnimeMotionPolicy.enabled("Subtle",false,false,true));assertTrue(AnimeMotionPolicy.enabled("Subtle",true,false,true));assertTrue(AnimeMotionPolicy.enabled("Everywhere",true,false,true))}
}
