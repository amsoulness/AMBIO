package echo.music.iad1tya.lyrics

/** Original AMBIO ordering rules, independent of Android for testing. */
object ProviderPolicy {
 fun order(known:List<String>,saved:String,primary:String,disabled:Set<String>):List<String> {
  val valid=saved.split(',').filter {it in known}.distinct()
  val ordered=(valid+known).distinct().filter {it !in disabled}
  return if(primary in ordered)listOf(primary)+ordered.filter {it!=primary} else ordered
 }
 fun availableFirst(order:List<String>,available:Set<String>):List<String> =
  order.filter { it in available } + order.filterNot { it in available }
}
