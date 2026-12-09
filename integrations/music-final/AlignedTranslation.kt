package echo.music.iad1tya.lyrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/** Cache only complete responses; retain every input row, including empty/instrumental rows. */
class AlignedTranslation(private val engines:List<suspend (List<String>,String,String,Boolean)->List<String>?>) {
 private val cache=ConcurrentHashMap<String,List<String>>()
 suspend fun translate(lines:List<String>,target:String,source:String="auto",romanize:Boolean=false):List<String>? {
  if(lines.isEmpty())return emptyList()
  val key=MessageDigest.getInstance("SHA-256").digest((listOf(target,source,romanize.toString())+lines).joinToString("\u0000").toByteArray()).joinToString(""){"%02x".format(it)}
  cache[key]?.let {return it}
  val indexes=lines.indices.filter {lines[it].isNotBlank() && !lines[it].matches(Regex("[♫♪♬\\s….-]+"))}
  if(indexes.isEmpty())return lines
  for(engine in engines) {
   val result=try {engine(indexes.map {lines[it]},target,source,romanize)}catch(c:CancellationException){currentCoroutineContext().ensureActive();null}catch(_:Exception){null}
   if(result==null || result.size!=indexes.size || result.any {it.isBlank()})continue
   val aligned=lines.toMutableList();indexes.forEachIndexed {i,j->aligned[j]=result[i]}
   if(cache.size>=64)cache.clear()
   cache[key]=aligned;return aligned
  }
  return null
 }
 fun clear(){cache.clear()}
}
