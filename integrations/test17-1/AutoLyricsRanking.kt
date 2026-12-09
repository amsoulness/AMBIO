package echo.music.iad1tya.lyrics
/** Deterministic Auto ordering; explicit user provider always takes precedence when available. */
object AutoLyricsRanking {
 fun <T> select(candidates:List<T>,primary:String,attributes:(T)->Pair<String,Pair<Int,Int>>):T? =
  candidates.firstOrNull { primary != "Auto" && attributes(it).first == primary }
   ?: candidates.maxWithOrNull(compareBy<T> { attributes(it).second.first }.thenBy { -attributes(it).second.second })
}
