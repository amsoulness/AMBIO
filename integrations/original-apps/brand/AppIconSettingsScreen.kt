package echo.music.iad1tya.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import echo.music.iad1tya.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppIconSettingsScreen(navController: NavController, activity: Activity, snackbarHostState: SnackbarHostState) {
  Scaffold(topBar = {
    TopAppBar(title = { Text("App icon") }, navigationIcon = {
      TextButton(onClick = { navController.navigateUp() }) { Text("Back") }
    })
  }) { padding ->
    Column(Modifier.fillMaxSize().padding(padding).padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Image(painterResource(R.drawable.ambient_logo), "Ambient Noise icon", Modifier.size(112.dp))
      Text("Ambient Noise", style = MaterialTheme.typography.headlineSmall)
      Text("by Aslns")
    }
  }
}
