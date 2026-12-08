package app.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.i18n.strings
import app.theme.AmbientType
import app.theme.Radius
import app.theme.Space
import app.theme.palette
import app.uicomponents.LocalIsTelevision
import app.uicomponents.LocalWindowControls
import app.uicomponents.arrowEntersAt
import app.uicomponents.controls.Icon
import app.uicomponents.controls.Text
import app.uicomponents.controls.controlStates

@Composable
internal fun AmbientShell(tab: Int, onSelect: (Int) -> Unit, content: @Composable () -> Unit) {
    val labels = listOf(strings.ambientMusic, strings.ambientLibrary, strings.ambientWatch, strings.ambientSources)
    val icons = listOf(Icons.Filled.PlayCircle, Icons.Filled.LibraryMusic, Icons.Filled.Groups, Icons.Filled.Dns)
    val focus = remember { FocusRequester() }
    BoxWithConstraints(Modifier.fillMaxSize().background(palette.ground).windowInsetsPadding(LocalWindowControls.current)) {
        val wide = maxWidth >= 700.dp || LocalIsTelevision.current
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.width(210.dp).fillMaxHeight().background(palette.panel).padding(Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.gap)) {
                    Text(strings.ambientBrand, style = AmbientType.section)
                    Text(strings.ambientByline, color = palette.inkDim, style = AmbientType.footnote)
                    Column(Modifier.arrowEntersAt(focus), verticalArrangement = Arrangement.spacedBy(Space.gapTight)) {
                        labels.forEachIndexed { index, label ->
                            AmbientNavItem(label, icons[index], tab == index, true,
                                if (index == 0) Modifier.focusRequester(focus) else Modifier,
                                { onSelect(index) })
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    AmbientPageHeading(labels[tab])
                    Box(Modifier.weight(1f)) { content() }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                AmbientPageHeading(labels[tab])
                Box(Modifier.weight(1f)) { content() }
                Row(Modifier.fillMaxWidth().background(palette.panel).navigationBarsPadding().arrowEntersAt(focus)) {
                    labels.forEachIndexed { index, label ->
                        AmbientNavItem(label, icons[index], tab == index, false,
                            Modifier.weight(1f).then(if (index == 0) Modifier.focusRequester(focus) else Modifier),
                            { onSelect(index) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientPageHeading(label: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = Space.gap)) {
        Text(strings.ambientTitle, style = AmbientType.caption, color = palette.inkDim)
        Text(label, style = AmbientType.title)
    }
}

@Composable
private fun AmbientNavItem(label: String, icon: ImageVector, active: Boolean, wide: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val tint = if (active) palette.accent else palette.inkDim
    val target = modifier.heightIn(min = 60.dp)
        .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
        .hoverable(interaction)
        .semantics { contentDescription = label; selected = active }
        .controlStates(interaction, Radius.controlShape)
        .padding(horizontal = Space.gapTight, vertical = Space.gapTight)
    if (wide) Row(target.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.gap)) {
        Icon(icon, null, Modifier.size(28.dp), tint = tint)
        Text(label, style = AmbientType.body, color = tint)
    } else Column(target, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, Modifier.size(28.dp), tint = tint)
        Text(label, style = AmbientType.caption, color = tint, maxLines = 2)
    }
}
