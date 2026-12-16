"""Build the AMBIO Music shell without the retired first-launch or Watch Together UI."""
from pathlib import Path

root = Path(__file__).resolve().parents[2]
app = root / '.ambient-build/echo/app'
main_activity = app / 'src/main/kotlin/com/music/echo/MainActivity.kt'
welcome = app / 'src/main/kotlin/com/music/echo/ui/screens/WelcomeDialog.kt'
main_text = main_activity.read_text(encoding='utf-8-sig')

main_text = main_text.replace('import echo.music.iad1tya.ui.screens.WelcomeDialog\n', '')
welcome_state = '''        var showWelcomeDialog by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
          val prefs = context.dataStore.data.first()
          val lastOpened = prefs[echo.music.iad1tya.constants.LastOpenedVersionCodeKey] ?: -1
          if (lastOpened < BuildConfig.VERSION_CODE) {
            showWelcomeDialog = true
          }
        }
'''
welcome_ui = '''          if (showWelcomeDialog) {
            WelcomeDialog(
              onDismissRequest = {
                showWelcomeDialog = false
                coroutineScope.launch {
                  context.dataStore.edit {
                    it[echo.music.iad1tya.constants.LastOpenedVersionCodeKey] =
                      BuildConfig.VERSION_CODE
                  }
                }
              },
            )
          }
'''
main_text = main_text.replace(welcome_state, '', 1).replace(welcome_ui, '', 1)
if 'showWelcomeDialog' in main_text or 'WelcomeDialog(' in main_text:
    raise RuntimeError('Could not fully remove the first-launch welcome dialog from MainActivity.')
main_activity.write_text(main_text, encoding='utf-8')
welcome.unlink(missing_ok=True)

hub = app / 'src/main/kotlin/echo/music/iad1tya/ui/musicdesign/AmbioGlassHub.kt'
launcher = app / 'src/main/kotlin/com/aslns/ambientnoise/CombinedLauncherActivity.kt'
hub.parent.mkdir(parents=True, exist_ok=True)
(app / 'src/main/kotlin/com/music/echo/ui/musicdesign/AmbioGlassHub.kt').unlink(missing_ok=True)
launcher.parent.mkdir(parents=True, exist_ok=True)
hub.write_bytes((root / 'integrations/music-final/AmbioGlassHub.kt').read_bytes())
launcher.write_bytes((root / 'integrations/original-apps/CombinedLauncherActivity.kt').read_bytes())

print('Removed the first-launch welcome dialog and Watch Together entry; retained the AMBIO Music experience.')
