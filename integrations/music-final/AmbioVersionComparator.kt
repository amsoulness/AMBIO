package echo.music.iad1tya.ui.musicdesign

object AmbioVersionComparator {
 private val pattern=Regex("^[vV]?(\\d+)\\.(\\d+)\\.(\\d+)(?:-([0-9A-Za-z.-]+))?(?:\\+[0-9A-Za-z.-]+)?$")
 fun valid(v:String)=pattern.matches(v.trim())
 fun isPrerelease(v:String)=pattern.matchEntire(v.trim())?.groupValues?.get(4)?.isNotEmpty()==true
 fun compare(a:String,b:String,aCode:Long?=null,bCode:Long?=null):Int {
  val x=requireNotNull(pattern.matchEntire(a.trim()));val y=requireNotNull(pattern.matchEntire(b.trim()))
  for(i in 1..3){val c=x.groupValues[i].toBigInteger().compareTo(y.groupValues[i].toBigInteger());if(c!=0)return c}
  val ap=x.groupValues[4];val bp=y.groupValues[4]
  if(ap!=bp){
   if(ap.isEmpty())return 1
   if(bp.isEmpty())return -1
   val aa=ap.split('.');val bb=bp.split('.')
   for(i in 0 until minOf(aa.size,bb.size)){
    val an=aa[i].toBigIntegerOrNull();val bn=bb[i].toBigIntegerOrNull()
    val c=when {an!=null&&bn!=null->an.compareTo(bn);an!=null->-1;bn!=null->1;else->aa[i].compareTo(bb[i])}
    if(c!=0)return c
   }
   val c=aa.size.compareTo(bb.size);if(c!=0)return c
  }
  return if(aCode!=null&&bCode!=null)aCode.compareTo(bCode) else 0
 }
}
data class AmbioRelease(val version:String,val code:Long?,val url:String,val notes:String="",val draft:Boolean=false,val prerelease:Boolean=false)
object AmbioUpdatePolicy {
 private val mainApkName=Regex("AMBIO-v?\\d+\\.\\d+\\.\\d+(?:-[0-9A-Za-z.-]+)?\\.apk",RegexOption.IGNORE_CASE)
 fun isMainApk(url:String):Boolean {
  if(!url.startsWith("https://github.com/amsoulness/AMBIO/releases/download/"))return false
  val asset=url.substringBefore('?').substringBefore('#').substringAfterLast('/')
  return mainApkName.matches(asset)
 }
 fun select(releases:List<AmbioRelease>,includeTests:Boolean)=releases.filter {
  !it.draft&&AmbioVersionComparator.valid(it.version)&&isMainApk(it.url)&&(includeTests||(!it.prerelease&&!AmbioVersionComparator.isPrerelease(it.version)))
 }.maxWithOrNull {a,b->AmbioVersionComparator.compare(a.version,b.version,a.code,b.code)}
 fun status(current:String,currentCode:Long,remote:AmbioRelease):String {
  val c=AmbioVersionComparator.compare(remote.version,current,remote.code,currentCode)
  return when {c>0->"Update available ($current → ${remote.version})";c==0->"You're up to date ($current)";else->"Ahead of published release ($current installed; latest published: ${remote.version})"}
 }
 fun failure(code:Int?)=if(code==403)"GitHub denied the request (HTTP 403; API rate limit or access restriction). Retry later or open GitHub Releases." else "Could not check updates${code?.let {" (HTTP $it)"}.orEmpty()}. Check your connection and retry."
}
