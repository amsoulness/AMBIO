package echo.music.iad1tya.test171
import androidx.compose.runtime.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import echo.music.iad1tya.LocalPlayerConnection
import echo.music.iad1tya.LocalPlayerAwareWindowInsets
import echo.music.iad1tya.db.InternalDatabase
import echo.music.iad1tya.ui.musicdesign.AnimePrefs
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[33],application=android.app.Application::class)
class ColdStartDefaultsTest {
 private class EmptyApplier:AbstractApplier<Unit>(Unit) {
  override fun insertTopDown(index:Int,instance:Unit){};override fun insertBottomUp(index:Int,instance:Unit){}
  override fun remove(index:Int,count:Int){};override fun move(from:Int,to:Int,count:Int){};override fun onClear(){}
 }
 @Test fun unboundFirstFrameHasSafeRootLocals()=runBlocking {
  val recomposer=Recomposer(coroutineContext)
  val composition=Composition(EmptyApplier(),recomposer)
  var composed=false
  try {
   composition.setContent {
    assertNull(LocalPlayerConnection.current)
    assertEquals(0,LocalPlayerAwareWindowInsets.current.getBottom(Density(1f)))
    assertEquals(0,LocalPlayerAwareWindowInsets.current.getLeft(Density(1f),LayoutDirection.Ltr))
    composed=true
   }
   assertTrue(composed)
  } finally {composition.dispose();recomposer.cancel()}
 }
 @Test fun emptyPreferencesAndRoomInitializeWithoutFirstRunData(){
  val context=RuntimeEnvironment.getApplication()
  for(name in listOf("ambio.music.anime","ambio.music.notices","ambio.music.providers"))context.getSharedPreferences(name,0).edit().clear().commit()
  assertEquals("Everywhere",AnimePrefs.read(context).intensity)
  assertFalse(context.getSharedPreferences("ambio.music.notices",0).getBoolean("betaShown",false))
  val db=Room.inMemoryDatabaseBuilder(context,InternalDatabase::class.java).allowMainThreadQueries().build()
  try {assertTrue(db.openHelper.writableDatabase.isOpen)} finally {db.close()}
 }
}
