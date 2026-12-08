package echo.music.iad1tya.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.R

@Composable
fun WelcomeDialog(onDismissRequest: () -> Unit) {
  val uri = LocalUriHandler.current
  AlertDialog(
    onDismissRequest = onDismissRequest,
    icon = { Image(painterResource(R.drawable.ambient_logo), null, Modifier.size(72.dp)) },
    title = { Text("Ambient Noise") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("by Aslns", style = MaterialTheme.typography.titleMedium)
        Text("Discord: @amsoulness", style = MaterialTheme.typography.bodyMedium)
        Text("Your music and watch-together sessions, in one place.")
        Text("Choose Music or Watch Together from the app's home screen.")
      }
    },
    confirmButton = { Button(onClick = onDismissRequest) { Text("Continue") } },
    dismissButton = {
      TextButton(onClick = { uri.openUri("https://github.com/amsoulness/Ambient-Noise") }) { Text("Project") }
    },
  )
}
