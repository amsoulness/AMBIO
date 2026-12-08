package echo.music.iad1tya.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import echo.music.iad1tya.BuildConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSettings(navController: NavController, scrollBehavior: TopAppBarScrollBehavior, highlightKey: String? = null) {
  val uri = LocalUriHandler.current
  Scaffold(topBar = {
    TopAppBar(title = { Text("Ambient Noise updates") }, scrollBehavior = scrollBehavior,
      navigationIcon = { TextButton(onClick = { navController.navigateUp() }) { Text("Back") } })
  }) { padding ->
    Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Text("Ambient Noise by Aslns", style = MaterialTheme.typography.titleLarge)
      Text("Installed: " + BuildConfig.VERSION_NAME)
      Button(onClick = { uri.openUri("https://github.com/amsoulness/Ambient-Noise/releases") }) { Text("Open downloads on GitHub") }
    }
  }
}
