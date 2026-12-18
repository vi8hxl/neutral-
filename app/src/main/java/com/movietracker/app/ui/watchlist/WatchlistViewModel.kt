package com.movietracker.app.ui.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movietracker.app.data.model.WatchlistItem
import com.movietracker.app.data.repository.AuthRepository
import com.movietracker.app.data.repository.TmdbRepository
import com.movietracker.app.data.repository.WatchlistEntry
import com.movietracker.app.data.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchlistUiState(
    val uid: String? = null,
    val loading: Boolean = true,
    val entries: List<WatchlistEntry> = emptyList(),
    val error: String? = null,
)

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val watchlistRepository: WatchlistRepository,
    private val tmdbRepository: TmdbRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WatchlistUiState())
    val state: StateFlow<WatchlistUiState> = _state.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        val uid = authRepository.currentUid
        if (uid == null) {
            _state.value = WatchlistUiState(loading = false, error = "You're not signed in.")
        } else {
            _state.value = WatchlistUiState(uid = uid)
            viewModelScope.launch {
                watchlistRepository.observeMine(uid).collectLatest { items ->
                    // Publish rows immediately so the list animates in, then resolve
                    // posters/details from TMDB as they arrive (cached per movie id).
                    _state.value = _state.value.copy(
                        loading = false,
                        entries = items.map { WatchlistEntry(it, null) },
                    )
                    val movies = HashMap<Int, com.movietracker.app.data.remote.TmdbMovie>()
                    for (item in items) {
                        runCatching { tmdbRepository.getMovie(item.tmdbId) }
                            .getOrNull()
                            ?.let { movies[item.tmdbId] = it }
                        _state.value = _state.value.copy(
                            entries = items.map { WatchlistEntry(it, movies[it.tmdbId]) }
                        )
                    }
                }
            }
        }
    }

    fun markWatched(tmdbId: Int) {
        val uid = _state.value.uid ?: return
        viewModelScope.launch {
            runCatching { watchlistRepository.markWatched(uid, tmdbId) }
                .onFailure { _messages.send("Couldn't update. Check your connection.") }
        }
    }

    fun saveRating(item: WatchlistItem, rating: Int?, note: String?) {
        val uid = _state.value.uid ?: return
        viewModelScope.launch {
            runCatching { watchlistRepository.updateRating(uid, item.tmdbId, rating, note) }
                .onSuccess { _messages.send("Rating saved") }
                .onFailure { _messages.send("Couldn't save rating.") }
        }
    }
}
