package echo.music.iad1tya.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import echo.music.iad1tya.R
import com.music.echo.installedAppVersion
import echo.music.iad1tya.LocalPlayerAwareWindowInsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(navController: NavController, scrollBehavior: TopAppBarScrollBehavior,
                onBack: (() -> Unit)? = null, highlightKey: String? = null) {
  val uri = LocalUriHandler.current
  val context = LocalContext.current
  val installed = remember(context) { context.installedAppVersion() }
  Scaffold(
    topBar = {
      TopAppBar(title = { Text("About AMBIO") }, scrollBehavior = scrollBehavior,
        navigationIcon = { TextButton(onClick = { onBack?.invoke() ?: navController.navigateUp() }) { Text("Back") } })
    },
  ) { padding ->
    Column(Modifier.fillMaxSize().padding(padding)
      .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
      .verticalScroll(rememberScrollState()).padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp)) {
      // Compose painterResource accepts raster or vector resources. ambient_logo is a
      // platform bitmap XML alias, so load the underlying raster directly to avoid a crash.
      Image(painterResource(R.drawable.ambient_logo_v2), null, Modifier.size(96.dp))
      Text("AMBIO", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
      Text("by ASLNS", style = MaterialTheme.typography.titleMedium)
      Text("${installed.name} · Build ${installed.code}", style = MaterialTheme.typography.bodySmall)
      Text("Music, lyrics, and listening experiences—together.")
      Button(onClick = { uri.openUri("https://github.com/amsoulness/AMBIO") }, modifier = Modifier.fillMaxWidth()) { Text("AMBIO on GitHub") }
      Button(onClick = { com.music.echo.BugReporter.coffee(context) }, modifier = Modifier.fillMaxWidth()) { Text("Support AMBIO · Buy Me a Coffee") }
      OutlinedButton(onClick = { com.music.echo.BugReporter.open(context,"About") }, modifier = Modifier.fillMaxWidth()) { Text("Report a bug") }
      OutlinedButton(onClick = { uri.openUri("https://github.com/amsoulness") }, modifier = Modifier.fillMaxWidth()) { Text("Aslns · GitHub profile") }
      OutlinedButton(onClick = {
        (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager)
          .setPrimaryClip(android.content.ClipData.newPlainText("Discord contact", "amsoulness"))
        android.widget.Toast.makeText(context, "Discord handle copied", android.widget.Toast.LENGTH_SHORT).show()
      }, modifier = Modifier.fillMaxWidth()) { Text("Discord · @amsoulness · Copy") }
      OutlinedButton(onClick = { uri.openUri("https://github.com/amsoulness/AMBIO/releases") }, modifier = Modifier.fillMaxWidth()) { Text("Downloads and release notes") }
      HorizontalDivider()
      Text("Open-source acknowledgements", style = MaterialTheme.typography.titleMedium)
      Text("AMBIO is built on the open-source Echo Music project. Its original authors and contributors retain credit for their work. This edition and integration are by ASLNS.", style = MaterialTheme.typography.bodyMedium)
      TextButton(onClick = { uri.openUri("https://github.com/amsoulness/AMBIO/tree/main/LICENSES") }) { Text("Licenses and source credits") }
      Spacer(Modifier.height(48.dp))
    }
  }
}
