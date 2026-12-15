/*
 * Lyric feature ranking adapted from Mochy Music by realidkroo.
 * https://github.com/realidkroo/Mochy-Music
 * Reference commit aeda25a089012898f557cb96e4de8412e58dde86.
 * GPL-3.0; AMBIO adaptation: existing providers, parser and duration guard.
 */
package echo.music.iad1tya.lyrics

object MochyLyricsRanking {
  data class Candidate(val provider:String,val text:String,val order:Int)
  data class Grade(val timed:Boolean,val wordTimed:Boolean,val duet:Boolean,val background:Boolean,val coverage:Boolean,val scriptMatch:Boolean)
  fun grade(text:String,metadata:String,durationSeconds:Int):Grade {
    val lines=LyricsUtils.parseLyrics(text)
    val timed=lines.count { it.time>0 }>=2
    val words=lines.flatMap { it.words.orEmpty() }.filter { it.endTime>it.startTime && it.startTime>=0 }
    val wordTimed=timed && words.size>=3
    val duet=lines.filterNot { it.isBackground }.mapNotNull { it.agent }.distinct().size>1
    val background=lines.any { it.isBackground }
    val last=lines.maxOfOrNull { it.time }?:0L
    val coverage=timed && (durationSeconds<=0 || last in (durationSeconds*650L)..(durationSeconds*1000L+10000L))
    val wanted=script(metadata)
    val actual=script(lines.joinToString(" "){it.text})
    return Grade(timed,wordTimed,duet,background,coverage,wanted!=null&&actual==wanted)
  }
  private fun script(text:String):Character.UnicodeScript? {
    val scripts=text.filter { it.isLetter() }.groupingBy { Character.UnicodeScript.of(it.code) }.eachCount()
    return scripts.filterKeys { it!=Character.UnicodeScript.LATIN }.maxByOrNull { it.value }?.takeIf{it.value>=2}?.key
      ?:scripts.maxByOrNull { it.value }?.key
  }
  fun score(grade:Grade,order:Int):Int {
    // Mochy feature weights: duet 4, word timing 3, background vocals 2.
    val features=(if(grade.duet)4 else 0)+(if(grade.wordTimed)3 else 0)+(if(grade.background)2 else 0)
    return (if(grade.timed)1000000 else 0)+(if(grade.coverage)200000 else 0)+
      (if(grade.scriptMatch)100000 else 0)+features*1000-order.coerceIn(0,999)
  }
  fun choose(candidates:List<Candidate>,metadata:String,durationSeconds:Int):Candidate? =
    candidates.filter { it.text.isNotBlank() }.maxByOrNull { score(grade(it.text,metadata,durationSeconds),it.order) }
}
