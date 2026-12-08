package app.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.home.HomeScreenUI
import app.home.HomeViewmodel
import app.home.PendingJoin
import app.i18n.strings
import app.theme.Space
import app.theme.Type
import app.uicomponents.DroppedMedia
import app.uicomponents.LocalWindowControls
import app.uicomponents.arrowEntersAt
import app.uicomponents.controls.AccentAction
import app.uicomponents.controls.Field
import app.uicomponents.controls.SecondaryAction
import app.uicomponents.controls.Text
import app.utils.ExitRoomMode

@Composable
fun AmbientHome(home: HomeViewmodel) {
    ExitRoomMode()
    val music = viewModel { MusicViewmodel() }
    val state by music.state.collectAsState()
    var tab by rememberSaveable { mutableStateOf(0) }
    val firstTab = remember { FocusRequester() }
    val tabs = listOf(strings.ambientMusic, strings.ambientLibrary, strings.ambientWatch, strings.ambientSources)

    LaunchedEffect(Unit) {
        PendingJoin.waiting.collect { if (it != null) tab = 2 }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(LocalWindowControls.current)) {
        Column(Modifier.fillMaxWidth().padding(Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.gap)) {
            Text(strings.ambientTitle, style = Type.display)
            Text(strings.ambientSubtitle)
            LazyRow(Modifier.fillMaxWidth().arrowEntersAt(firstTab), horizontalArrangement = Arrangement.spacedBy(Space.gap)) {
                items(tabs.withIndex().toList()) { item ->
                    val modifier = if (item.index == 0) Modifier.focusRequester(firstTab) else Modifier
                    if (tab == item.index) AccentAction(item.value, { tab = item.index }, modifier)
                    else SecondaryAction(item.value, { tab = item.index }, modifier)
                }
            }
        }
        Box(Modifier.weight(1f)) {
            when (tab) {
                0 -> MusicSearch(state, music, home)
                1 -> MusicTracks(state.library.favorites, state, music, home, strings.ambientEmptyLibrary)
                2 -> HomeScreenUI(home)
                3 -> MusicSources(state, music)
            }
        }
    }
}

@Composable
private fun MusicSearch(state: MusicState, music: MusicViewmodel, home: HomeViewmodel) {
    var query by rememberSaveable { mutableStateOf("") }
    var sourceUrl by rememberSaveable { mutableStateOf("") }
    val source = state.library.sources.find { it.baseUrl == sourceUrl }
    Column(Modifier.fillMaxSize().padding(horizontal = Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.gap)) {
        Field(query, { query = it }, placeholder = strings.ambientSearchHint, name = strings.ambientSearch,
            modifier = Modifier.fillMaxWidth(), onImeAction = { music.search(query, source) })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.gap)) {
            item { SecondaryAction(strings.ambientCatalog, { sourceUrl = "" }) }
            items(state.library.sources, key = { it.baseUrl }) { provider ->
                SecondaryAction(provider.name, { sourceUrl = provider.baseUrl })
            }
        }
        Text(source?.name ?: strings.ambientCatalog, style = Type.label)
        AccentAction(if (state.busy) strings.ambientSearching else strings.ambientSearch,
            { music.search(query, source) }, Modifier.fillMaxWidth(), enabled = !state.busy && query.isNotBlank())
        Box(Modifier.weight(1f)) {
            MusicTracks(state.results, state, music, home, strings.ambientSearchHelp)
        }
    }
}

@Composable
private fun MusicTracks(tracks: List<MusicTrack>, state: MusicState, music: MusicViewmodel, home: HomeViewmodel, empty: String) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.gap)) {
        if (state.message.isNotBlank()) item { Text(state.message) }
        if (tracks.isEmpty()) item { Text(empty, Modifier.padding(vertical = 18.dp)) }
        items(tracks, key = { "${it.sourceUrl}|${it.id}" }) { track ->
            Column(Modifier.fillMaxWidth().padding(vertical = Space.gapTight), verticalArrangement = Arrangement.spacedBy(Space.gapTight)) {
                Text(track.title, style = Type.label, maxLines = 2)
                Text(listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" / "), maxLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(Space.gap)) {
                    AccentAction(strings.play, {
                        music.play(track) { home.joinRoom(null, DroppedMedia.Link(it)) }
                    }, Modifier.weight(1f))
                    val saved = state.library.favorites.any { sameTrack(it, track) }
                    SecondaryAction(if (saved) strings.ambientUnsave else strings.save,
                        { music.toggleFavorite(track) }, Modifier.weight(1f), enabled = state.ready)
                }
            }
        }
    }
}

@Composable
private fun MusicSources(state: MusicState, music: MusicViewmodel) {
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var lossless by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.gap)) {
        item { Text(strings.ambientSourcesHelp) }
        item { Field(name, { name = it }, placeholder = strings.ambientSourceName, name = strings.ambientSourceName, modifier = Modifier.fillMaxWidth()) }
        item { Field(url, { url = it }, placeholder = "https://your-server.workers.dev", name = strings.ambientSourceUrl, modifier = Modifier.fillMaxWidth()) }
        item {
            SecondaryAction(if (lossless) strings.ambientLossless else strings.ambientHigh,
                { lossless = !lossless }, Modifier.fillMaxWidth())
        }
        item { AccentAction(strings.ambientConnect, { music.addSource(name, url, lossless) }, Modifier.fillMaxWidth(), enabled = state.ready && url.isNotBlank()) }
        if (state.message.isNotBlank()) item { Text(state.message) }
        items(state.library.sources, key = { it.baseUrl }) { source ->
            Column(verticalArrangement = Arrangement.spacedBy(Space.gapTight)) {
                Text(source.name, style = Type.label)
                Text(source.baseUrl)
                SecondaryAction(strings.delete, { music.removeSource(source) }, Modifier.fillMaxWidth())
            }
        }
    }
}
