package echo.music.iad1tya.lyrics
import android.content.Context

object MusicProviderPrefs {
 fun prefs(context:Context)=context.getSharedPreferences("ambio.music.providers",Context.MODE_PRIVATE)
 fun order(context:Context,legacy:String):List<String> {
  val p=prefs(context)
  return ProviderPolicy.order(listOf("Local")+LyricsProviderRegistry.providerNames,p.getString("order",legacy).orEmpty(),p.getString("primary","Auto").orEmpty(),p.getStringSet("disabled",emptySet()).orEmpty())
 }
 fun enabled(context:Context,provider:LyricsProvider):Boolean {val p=prefs(context);return if(p.contains("disabled"))provider.name !in p.getStringSet("disabled",emptySet()).orEmpty() else provider.isEnabled(context)}
 fun signature(context:Context):String = prefs(context).all.toSortedMap().toString()
}
