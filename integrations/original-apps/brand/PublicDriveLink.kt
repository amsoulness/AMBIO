package app.player.resolver

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

data class PublicDriveLink(val id:String,val resourceKey:String?=null) {
  val downloadUrl:String get()="https://drive.usercontent.google.com/download?id=${encode(id)}&export=download"+
    (resourceKey?.let{"&resourcekey=${encode(it)}"}?:"")
  companion object {
    fun encode(value:String)=URLEncoder.encode(value,"UTF-8")
    fun parse(url:String):PublicDriveLink?=runCatching {
      val u=URI(url.trim())
      require(u.scheme in listOf("https","http") && u.userInfo==null && u.port in listOf(-1,80,443))
      require(u.host?.lowercase() in listOf("drive.google.com","www.drive.google.com","docs.google.com","drive.usercontent.google.com"))
      val query=u.rawQuery.orEmpty().split('&').mapNotNull{p->
        if(!p.contains('='))null else URLDecoder.decode(p.substringBefore('='),"UTF-8") to URLDecoder.decode(p.substringAfter('='),"UTF-8")
      }.toMap()
      val id=Regex("/file/d/([A-Za-z0-9_-]+)(?:/|$)").find(u.path.orEmpty())?.groupValues?.get(1)?:query["id"]?:error("Missing file ID")
      require(id.matches(Regex("[A-Za-z0-9_-]{10,200}")))
      val key=query["resourcekey"]?.also{require(it.matches(Regex("[A-Za-z0-9_-]{1,200}")))}
      PublicDriveLink(id,key)
    }.getOrNull()
  }
}

/** Parse only the public download confirmation form; never submit login or permission forms. */
object PublicDriveConfirmation {
  private fun unescape(s:String)=s.replace("&amp;","&").replace("&#39;","'").replace("&quot;","\"")
  private fun attrs(tag:String):Map<String,String> = Regex("([A-Za-z][A-Za-z0-9_-]*)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')")
    .findAll(tag).associate{it.groupValues[1].lowercase() to unescape(it.groupValues[2].ifEmpty{it.groupValues[3]})}
  fun next(base:String,html:String,expected:PublicDriveLink):String? {
    require(html.length<=1024*1024)
    val form=Regex("<form\\b[^>]*>.*?</form>",setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL))
      .findAll(html).firstOrNull{attrs(it.value.substringBefore('>'))["id"]=="download-form"}?.value ?: return null
    val head=attrs(form.substringBefore('>'))
    require(head["method"].orEmpty().ifBlank{"get"}.equals("get",true)){"Unsupported Drive confirmation"}
    val action=URI(base).resolve(head["action"]?:return null)
    require(action.scheme=="https" && action.userInfo==null && action.port in listOf(-1,443) &&
      action.host in listOf("drive.usercontent.google.com","drive.google.com","docs.google.com") && action.path in listOf("/download","/uc")) {"Unexpected Drive confirmation host"}
    val inputs=Regex("<input\\b[^>]*>",RegexOption.IGNORE_CASE).findAll(form).map{attrs(it.value)}
      .filter{it["type"].equals("hidden",true)}.mapNotNull{a->a["name"]?.let{it to a["value"].orEmpty()}}.toMap()
    require(inputs["id"]==expected.id){"Drive confirmation refers to another file"}
    val allowed=setOf("id","export","confirm","uuid","at","resourcekey")
    val values=inputs.filterKeys{it in allowed}.toMutableMap()
    expected.resourceKey?.let{values["resourcekey"]=it}
    require(values.values.all{it.length<=2048 && !it.contains('\r') && !it.contains('\n')})
    return URI(action.scheme,action.authority,action.path,null,null).toASCIIString()+"?"+
      values.entries.joinToString("&"){PublicDriveLink.encode(it.key)+"="+PublicDriveLink.encode(it.value)}
  }
}
