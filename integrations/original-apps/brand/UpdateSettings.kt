package echo.music.iad1tya.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.echo.installedAppVersion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSettings(navController: NavController, scrollBehavior: TopAppBarScrollBehavior, highlightKey: String? = null) {
  val uri = LocalUriHandler.current
  val installed = LocalContext.current.installedAppVersion()
  Scaffold(topBar = {
    TopAppBar(title = { Text("AMBIO updates") }, scrollBehavior = scrollBehavior,
      navigationIcon = { TextButton(onClick = { navController.navigateUp() }) { Text("Back") } })
  }) { padding ->
    Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Text("AMBIO by ASLNS", style = MaterialTheme.typography.titleLarge)
      Text("Installed: ${installed.name} · Build ${installed.code}")
      Button(onClick = { uri.openUri("https://github.com/amsoulness/AMBIO/releases") }) { Text("Open downloads on GitHub") }
    }
  }
}
