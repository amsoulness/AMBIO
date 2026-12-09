package echo.music.iad1tya.lyrics
class LyricSelectionCache<K,V>(private val limit:Int) {
 private val values=LinkedHashMap<K,V>()
 @Synchronized fun get(key:K,fresh:Boolean=false):V? {if(fresh){values.remove(key);return null};return values[key]}
 @Synchronized fun put(key:K,value:V){values.remove(key);values[key]=value;while(values.size>limit)values.remove(values.keys.first())}
 @Synchronized fun remove(key:K){values.remove(key)}
 @Synchronized fun evictAll(){values.clear()}
}
