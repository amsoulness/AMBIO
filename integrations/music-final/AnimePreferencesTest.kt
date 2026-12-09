package echo.music.iad1tya.ui.musicdesign
import android.app.Application
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],manifest=Config.NONE,application=Application::class)
class AnimePreferencesTest {
 @Test fun intensityPersistsForEveryThemeMode(){
  val c=RuntimeEnvironment.getApplication();val p=AnimePrefs.prefs(c)
  for(mode in listOf("Off","Subtle","Everywhere")){assertTrue(p.edit().putString("intensity",mode).commit());assertEquals(mode,AnimePrefs.read(c).intensity)}
  p.edit().clear().commit()
 }
 @Test fun animationChoiceSurvivesPreferencesReopening(){
  val c=RuntimeEnvironment.getApplication();val p=AnimePrefs.prefs(c)
  p.edit().putBoolean("animate",false).putBoolean("reactive",false).commit()
  assertFalse(AnimePrefs.prefs(c).getBoolean("animate",true));assertFalse(AnimePrefs.prefs(c).getBoolean("reactive",true))
  assertFalse(AnimeMotionPolicy.enabled("Everywhere",AnimePrefs.prefs(c).getBoolean("animate",true),false,true))
  p.edit().clear().commit()
 }
}
