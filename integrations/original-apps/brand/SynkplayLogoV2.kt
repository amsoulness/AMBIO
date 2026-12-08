package app.uicomponents

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.painterResource
import syncplaymobile.shared.generated.resources.Res
import syncplaymobile.shared.generated.resources.ambient_logo_v2

@Composable
fun SynkplayLogo(modifier: Modifier) {
  Image(
    painter = painterResource(Res.drawable.ambient_logo_v2),
    contentDescription = "Ambient Noise by Aslns",
    modifier = modifier,
    contentScale = ContentScale.Fit,
  )
}
