package echo.music.iad1tya.lyrics
import org.junit.Assert.*
import org.junit.Test
class MochyLyricsRankingTest {
 private fun g(t:Boolean=true,w:Boolean=false,d:Boolean=false,b:Boolean=false,c:Boolean=true,s:Boolean=true)=MochyLyricsRanking.Grade(t,w,d,b,c,s)
 @Test fun timedOutranksPlainRegardlessOfRichFeatures(){assertTrue(MochyLyricsRanking.score(g(),9)>MochyLyricsRanking.score(g(false,true,true,true),0))}
 @Test fun completeTimelineOutranksTruncatedWords(){assertTrue(MochyLyricsRanking.score(g(),9)>MochyLyricsRanking.score(g(w=true,d=true,b=true,c=false),0))}
 @Test fun multipleFeaturesOutrankSingleDuet(){assertTrue(MochyLyricsRanking.score(g(w=true,b=true),9)>MochyLyricsRanking.score(g(d=true),0))}
 @Test fun providerOrderBreaksEqualQualityTies(){assertTrue(MochyLyricsRanking.score(g(),0)>MochyLyricsRanking.score(g(),1))}
 @Test fun zeroTimeTagsAreNotSynced(){assertFalse(MochyLyricsRanking.grade("[00:00.00]First\n[00:00.00]Second","Song",180).timed)}
}
