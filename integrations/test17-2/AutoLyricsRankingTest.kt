package echo.music.iad1tya.lyrics
import org.junit.Test
import org.junit.Assert.*
class AutoLyricsRankingTest {
 data class Result(val source:String,val tier:Int,val order:Int)
 private fun pick(values:List<Result>,primary:String="Auto")=AutoLyricsRanking.select(values,primary,{it.source to (it.tier to it.order)})
 @Test fun laterWordBeatsEarlierLine(){assertEquals("word",pick(listOf(Result("line",2,0),Result("word",3,5)))?.source)}
 @Test fun lineBeatsPlain(){assertEquals("line",pick(listOf(Result("plain",1,0),Result("line",2,2)))?.source)}
 @Test fun explicitSourceSurvivesHigherTier(){assertEquals("chosen",pick(listOf(Result("chosen",1,0),Result("word",3,1)),"chosen")?.source)}
 @Test fun orderBreaksTiesRegardlessOfCompletionOrder(){assertEquals("first",pick(listOf(Result("second",3,1),Result("first",3,0)))?.source)}
 @Test fun noAnswersAreNotCachedAsAProvider(){assertNull(pick(emptyList()))}
 @Test fun disablingLegacySyncPreferenceStillUsesStrictSyncTier(){
  val values=listOf(Result("first",1,0),Result("word",3,4))
  assertEquals("word",AutoLyricsRanking.select(values,"Auto",{it.source to (it.tier to it.order)},false)?.source)
 }
 @Test fun explicitProviderIsStillHonoredWhenSyncPreferenceIsOff(){
  val values=listOf(Result("first",1,0),Result("chosen",2,4))
  assertEquals("chosen",AutoLyricsRanking.select(values,"chosen",{it.source to (it.tier to it.order)},false)?.source)
 }
}
