from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'.ambient-build/echo/app/src/main/kotlin/com/music/echo/ui/screens'
for name,anchor,modifier in [
 ('settings/AboutScreen.kt','  val context = LocalContext.current','Column(Modifier.fillMaxSize()'),
 ('WelcomeDialog.kt','  val uri = LocalUriHandler.current','  AlertDialog('),
]:
 p=base/name;s=p.read_text(encoding='utf-8')
 if 'ambientInfoEntrance' not in s:
  s=s.replace('import androidx.compose.runtime.Composable','import androidx.compose.runtime.Composable\nimport androidx.compose.ui.graphics.graphicsLayer')
  s=s.replace(anchor,anchor+'''
  val ambientInfoEntrance = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
  androidx.compose.runtime.LaunchedEffect(Unit) {
    ambientInfoEntrance.animateTo(1f,androidx.compose.animation.core.tween(280))
  }
''')
  layer='Modifier.graphicsLayer { alpha=ambientInfoEntrance.value;translationY=(1f-ambientInfoEntrance.value)*12.dp.toPx() }'
  if name.startswith('settings'):
   s=s.replace(modifier,'Column('+layer+'.fillMaxSize()')
  else:s=s.replace(modifier,modifier+'\n    modifier = '+layer+',')
 # Align previously retained project URLs with the current public repository.
 s=s.replace('github.com/amsoulness/Ambient-Noise','github.com/amsoulness/AMBIO')
 p.write_text(s,encoding='utf-8')
print('One-shot Music About/welcome transitions added; existing Watch About modal transitions retained.')
