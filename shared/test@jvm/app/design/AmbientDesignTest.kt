package app.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.music.AmbientShell
import app.music.AmbientTrackRow
import app.music.MusicTrack
import app.theme.AMBIENT_DARK
import app.theme.LocalPalette
import app.theme.LocalSurfacePalette
import app.theme.Palette
import app.theme.ambient
import kotlin.test.Test

class AmbientDesignTest {
    @Test
    fun `phone navigation and music rows retain their labels at normal and large text sizes`() {
        val palette = Palette.from(AMBIENT_DARK.dynamicScheme, AMBIENT_DARK).ambient()
        for (width in listOf(360, 390)) for (scale in listOf(1f, 1.3f)) {
            DesignHarness.render("ambient-music", widthDp = width, heightDp = 760, fontScale = scale, theme = AMBIENT_DARK) {
                CompositionLocalProvider(LocalPalette provides palette, LocalSurfacePalette provides palette) {
                    AmbientShell(0, {}) {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            AmbientTrackRow(MusicTrack("first", "An evening in the city", "Ambient test artist"), false, {}, {})
                            AmbientTrackRow(MusicTrack("second", "A quiet moment", "Another artist"), true, {}, {})
                        }
                    }
                }
            }.assertAllTextFits()
        }
    }
}
