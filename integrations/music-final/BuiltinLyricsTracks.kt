package com.music.youlyplus
import kotlinx.serialization.json.*
import java.util.concurrent.ConcurrentHashMap

/** Optional auxiliary tracks. Malformed or unaligned server tracks are ignored. */
object BuiltinLyricsTracks {
 private data class Tracks(val translations:JsonElement?,val romanization:JsonElement?)
 private val tracks=ConcurrentHashMap<String,Tracks>()
 private fun key(lines:List<String>)=lines.filter {it.isNotBlank()}.joinToString("\n"){it.trim()}
 fun record(lines:List<String>,translation:JsonElement?,romanization:JsonElement?) {
  if(translation==null && romanization==null)return
  if(tracks.size>=32)tracks.clear()
  tracks[key(lines)]=Tracks(translation,romanization)
 }
 fun lookup(lines:List<String>,language:String,romanize:Boolean):List<String>? {
  val track=tracks[key(lines)]?:return null
  val element=(if(romanize)track.romanization else track.translations)?:return null
  val selected=if(element is JsonObject)element[language]?:element[language.substringBefore('-')] else element
  val array=selected as? JsonArray?:return null
  val result=array.map {item->when(item){is JsonPrimitive->item.contentOrNull;is JsonObject->item["text"]?.jsonPrimitive?.contentOrNull;else->null}?:return null}
  return result.takeIf {it.size==lines.size && it.none {line->line.isBlank()}}
 }
}
