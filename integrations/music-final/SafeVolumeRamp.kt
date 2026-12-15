package echo.music.iad1tya.ui.musicdesign
import kotlinx.coroutines.*

/** One owner for pause/resume volume. Superseded ramps cannot restore stale volume. */
class SafeVolumeRamp(private val scope:CoroutineScope,private val read:()->Float,private val write:(Float)->Unit,private val target:()->Float) {
 private var generation=0L
 private var job:Job?=null
 var desired:Boolean?=null;private set
 var ownsChange=false;private set
 fun request(play:Boolean,duration:Long,change:(Boolean)->Unit) {
  val token=++generation;job?.cancel();desired=play
  job=scope.launch {
   try {
    val start=read()
    if(play){ownsChange=true;try{change(true);write(start)}finally{ownsChange=false}}
    val steps=(duration/12).coerceIn(1,40).toInt()
    repeat(steps){i->val end=if(play)target() else 0f;write((start+(end-start)*(i+1f)/steps).coerceIn(0f,target().coerceAtLeast(0f)));delay(duration/steps)}
    if(!play){ownsChange=true;try{change(false)}finally{ownsChange=false}}
   } finally {if(token==generation){write(target());desired=null}}
  }
 }
 fun cancel(){generation++;job?.cancel();job=null;desired=null;write(target())}
}
