package echo.music.iad1tya.lyrics
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import java.net.URLEncoder

/** Original AMBIO bounded network fallback; no failed/partial song response is cached. */
object GoogleTranslateEngine {
 private val json=Json {ignoreUnknownKeys=true}
 private val client by lazy {HttpClient(OkHttp){expectSuccess=false;install(HttpTimeout){connectTimeoutMillis=3000;requestTimeoutMillis=8000;socketTimeoutMillis=8000}}}
 private val pipeline=AlignedTranslation(listOf(::google,::lingva))
 fun clearCache()=pipeline.clear()
 suspend fun translate(lines:List<String>,targetLanguage:String,sourceLanguage:String="auto",romanize:Boolean=false):List<String>? = withContext(Dispatchers.IO) {
  com.music.youlyplus.BuiltinLyricsTracks.lookup(lines,targetLanguage,romanize)?.let {return@withContext it}
  if(romanize) {
   val local=runCatching {val tr=android.icu.text.Transliterator.getInstance("Any-Latin; Latin-ASCII");lines.map {tr.transliterate(it)}}.getOrNull()
   if(local!=null && local.size==lines.size)return@withContext local
  }
  withTimeoutOrNull(90000L){pipeline.translate(lines,targetLanguage,sourceLanguage,romanize)}
 }
 private suspend fun google(lines:List<String>,target:String,source:String,romanize:Boolean):List<String>? {
  val out=mutableListOf<String>();val chunks=mutableListOf<List<String>>();var chunk=mutableListOf<String>();var bytes=0
  for(line in lines){val n=URLEncoder.encode(line,"UTF-8").length;if(n>3500)return null;if(bytes+n>3500 && chunk.isNotEmpty()){chunks+=chunk;chunk=mutableListOf();bytes=0};chunk+=line;bytes+=n+15};if(chunk.isNotEmpty())chunks+=chunk
  for(batch in chunks){
   val r=client.get("https://translate.googleapis.com/translate_a/single"){header("User-Agent","AMBIO/1.0 (+https://github.com/amsoulness/AMBIO)");parameter("client","gtx");parameter("sl",source);parameter("tl",target);parameter("dt",if(romanize)"rm" else "t");parameter("q",batch.joinToString("\n@@@\n"))}
   if(r.status.value!=200)return null
   val segments=json.parseToJsonElement(r.bodyAsText()).jsonArray[0].jsonArray
   val text=segments.joinToString(""){(it as? JsonArray)?.getOrNull(if(romanize)3 else 0)?.jsonPrimitive?.contentOrNull.orEmpty()}
   val parts=text.split(Regex("\\s*@@@\\s*")).map {it.trim()}
   if(parts.size!=batch.size || parts.any {it.isBlank()})return null
   out+=parts
  }
  return out
 }
 private suspend fun lingva(lines:List<String>,target:String,source:String,romanize:Boolean):List<String>? {
  if(romanize)return null
  val out=mutableListOf<String>()
  for(line in lines){
   val encoded=URLEncoder.encode(line,"UTF-8").replace("+","%20");if(encoded.length>3500)return null
   val r=client.get("https://lingva.ml/api/v1/$source/$target/$encoded"){header("User-Agent","AMBIO/1.0")}
   if(r.status.value!=200)return null
   val text=json.parseToJsonElement(r.bodyAsText()).jsonObject["translation"]?.jsonPrimitive?.contentOrNull?.takeIf {it.isNotBlank()}?:return null
   out+=text;delay(120)
  }
  return out
 }
}
