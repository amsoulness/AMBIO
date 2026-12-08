package app.music

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontFamily
import app.theme.LocalPalette
import app.theme.LocalSurfacePalette
import app.theme.LocalType
import app.theme.TypeRoles
import app.theme.ambient

@Composable
internal fun EchoMusicSurface(content: @Composable () -> Unit) {
    val musicPalette = LocalPalette.current.copy(isDark = isSystemInDarkTheme()).ambient()
    CompositionLocalProvider(
        LocalPalette provides musicPalette,
        LocalSurfacePalette provides musicPalette,
        LocalType provides TypeRoles.from(FontFamily.SansSerif),
        content = content,
    )
}
