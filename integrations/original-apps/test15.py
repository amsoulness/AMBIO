from pathlib import Path
root=Path(__file__).resolve().parents[2]
echo=root/'.ambient-build/echo/app/src/main/kotlin/com/music/echo'
p=echo/'MainActivity.kt';s=p.read_text(encoding='utf-8')
if 'ambientNavigationMs' not in s:
 s=s.replace('    val context = LocalContext.current',"""    val context = LocalContext.current
    val ambientNavigationMs = androidx.compose.runtime.remember(context) {
      if ((context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.isLowRamDevice == true) 0 else 220
    }
""",1)
 a=s.index('                NavHost(');b=s.index('                  modifier =',a)
 section=s[a:b].replace('tween(400, easing = EmphasizedEasing)','tween(ambientNavigationMs, easing = EmphasizedEasing)').replace('it / 8','it / 24')
 s=s[:a]+section+s[b:];p.write_text(s,encoding='utf-8')
p=root/'.ambient-build/synkplay/shared/src@android/app/utils/PlatformUtils.android.kt';s=p.read_text(encoding='utf-8')
if 'AMBIO low-memory motion' not in s:
 s=s.replace('actual fun reducedMotion(): Boolean = runCatching {',"""actual fun reducedMotion(): Boolean = runCatching {
    // AMBIO low-memory motion: preserve decoding and scrolling resources.
    if ((contextObtainer().getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.isLowRamDevice == true) return@runCatching true
""")
 p.write_text(s,encoding='utf-8')
