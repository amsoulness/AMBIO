package app.music

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.preferences.datastore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class MusicState(
    val library: MusicLibrary = MusicLibrary(),
    val results: List<MusicTrack> = emptyList(),
    val busy: Boolean = false,
    val ready: Boolean = false,
    val message: String = "",
)

class MusicViewmodel : ViewModel() {
    private val key = stringPreferencesKey("ambient_music_library_v1")
    private val mutableState = MutableStateFlow(MusicState())
    val state = mutableState.asStateFlow()
    private val writes = Mutex()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                val stored = datastore.data.first()[key]
                val library = stored?.let { musicJson.decodeFromString<MusicLibrary>(it) } ?: MusicLibrary()
                mutableState.value = mutableState.value.copy(library = library, ready = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(ready = true, message = "Could not read the music library. Your saved data has not been overwritten.")
            }
        }
    }

    fun search(query: String, source: MusicSource?) {
        if (query.isBlank()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            mutableState.value = mutableState.value.copy(busy = true, message = "")
            try {
                val catalog = source?.let(::ExtensionCatalog) ?: platformMusicCatalog
                    ?: error("Default music search is available on Android and Windows.")
                val tracks = catalog.search(query.trim())
                mutableState.value = mutableState.value.copy(results = tracks, busy = false,
                    message = if (tracks.isEmpty()) "No tracks found. Try another title or source." else "")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(busy = false, message = failure.message ?: "Search failed. Check your connection.")
            }
        }
    }

    fun addSource(name: String, url: String, lossless: Boolean) = viewModelScope.launch {
        perform {
            val source = MusicSource(name.trim().ifBlank { "Music source" }, normalizeSourceUrl(url), if (lossless) "LOSSLESS" else "HIGH")
            ExtensionCatalog(source).verify()
            save { it.copy(sources = it.sources.filterNot { old -> old.baseUrl == source.baseUrl } + source) }
            mutableState.value = mutableState.value.copy(message = "Source connected.")
        }
    }

    fun removeSource(source: MusicSource) = viewModelScope.launch {
        perform { save { it.copy(sources = it.sources.filterNot { old -> old.baseUrl == source.baseUrl }) } }
    }

    fun toggleFavorite(track: MusicTrack) = viewModelScope.launch {
        perform {
            save { library ->
                val existing = library.favorites.any { sameTrack(it, track) }
                library.copy(favorites = if (existing) library.favorites.filterNot { sameTrack(it, track) } else library.favorites + track)
            }
        }
    }

    fun play(track: MusicTrack, open: suspend (String) -> Unit) = viewModelScope.launch {
        perform {
            val catalog = if (track.sourceUrl.isBlank()) platformMusicCatalog
                else state.value.library.sources.find { it.baseUrl == track.sourceUrl }?.let(::ExtensionCatalog)
            checkNotNull(catalog) { "Reconnect this track's music source before playing." }
            open(catalog.audioUrl(track))
        }
    }

    private suspend fun save(change: (MusicLibrary) -> MusicLibrary) = writes.withLock {
        check(state.value.ready) { "The library is still loading." }
        val library = change(state.value.library)
        datastore.edit { it[key] = musicJson.encodeToString(MusicLibrary.serializer(), library) }
        mutableState.value = mutableState.value.copy(library = library)
    }

    private suspend fun perform(action: suspend () -> Unit) {
        try {
            action()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            mutableState.value = mutableState.value.copy(message = failure.message ?: "The music source is unavailable.")
        }
    }
}

fun sameTrack(first: MusicTrack, second: MusicTrack): Boolean = first.id == second.id && first.sourceUrl == second.sourceUrl
