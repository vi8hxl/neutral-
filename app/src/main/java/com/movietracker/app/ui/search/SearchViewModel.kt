package com.movietracker.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movietracker.app.data.model.UserProfile
import com.movietracker.app.data.remote.TmdbMovie
import com.movietracker.app.data.repository.AuthRepository
import com.movietracker.app.data.repository.TmdbConfigException
import com.movietracker.app.data.repository.TmdbRepository
import com.movietracker.app.data.repository.UserRepository
import com.movietracker.app.data.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val movieQuery: String = "",
    val movieResults: List<TmdbMovie> = emptyList(),
    val movieLoading: Boolean = false,
    val movieError: String? = null,
    val peopleQuery: String = "",
    val peopleResults: List<UserProfile> = emptyList(),
    val peopleLoading: Boolean = false,
    val peopleError: String? = null,
    val myWatchlistIds: Set<Int> = emptySet(),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val tmdbRepository: TmdbRepository,
    private val userRepository: UserRepository,
    private val watchlistRepository: WatchlistRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val uid = authRepository.currentUid
    private var movieJob: Job? = null
    private var peopleJob: Job? = null

    init {
        if (uid != null) {
            viewModelScope.launch {
                watchlistRepository.observeMine(uid).collect { items ->
                    _state.value = _state.value.copy(myWatchlistIds = items.map { it.tmdbId }.toSet())
                }
            }
        }
    }

    private fun friendlyError(error: Throwable): String {
        if (error is TmdbConfigException) return error.message ?: "TMDB API key missing."
        val msg = error.message.orEmpty().lowercase()
        return if (msg.contains("unable to resolve") || msg.contains("network") || msg.contains("timeout")) {
            "No internet connection."
        } else if (msg.contains("tmdb")) {
            "TMDB API key missing. Add it to local.properties and rebuild."
        } else {
            "Search failed. Try again."
        }
    }

    fun onMovieQueryChange(value: String) {
        _state.value = _state.value.copy(movieQuery = value, movieError = null)
        movieJob?.cancel()
        if (value.isBlank()) {
            _state.value = _state.value.copy(movieResults = emptyList(), movieLoading = false)
            return
        }
        movieJob = viewModelScope.launch {
            delay(420)
            _state.value = _state.value.copy(movieLoading = true)
            runCatching { tmdbRepository.searchMovies(value) }
                .onSuccess { results ->
                    if (_state.value.movieQuery == value) {
                        _state.value = _state.value.copy(movieResults = results, movieLoading = false, movieError = null)
                    }
                }
                .onFailure { error ->
                    if (_state.value.movieQuery == value) {
                        _state.value = _state.value.copy(
                            movieResults = emptyList(),
                            movieLoading = false,
                            movieError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun onPeopleQueryChange(value: String) {
        _state.value = _state.value.copy(peopleQuery = value, peopleError = null)
        peopleJob?.cancel()
        if (value.isBlank()) {
            _state.value = _state.value.copy(peopleResults = emptyList(), peopleLoading = false)
            return
        }
        peopleJob = viewModelScope.launch {
            delay(380)
            _state.value = _state.value.copy(peopleLoading = true)
            runCatching { userRepository.searchUsers(value, excludeUid = uid) }
                .onSuccess { results ->
                    if (_state.value.peopleQuery == value) {
                        _state.value = _state.value.copy(peopleResults = results, peopleLoading = false)
                    }
                }
                .onFailure { error ->
                    if (_state.value.peopleQuery == value) {
                        _state.value = _state.value.copy(
                            peopleResults = emptyList(),
                            peopleLoading = false,
                            peopleError = friendlyError(error),
                        )
                    }
                }
        }
    }

    fun addMovie(movie: TmdbMovie) {
        val myUid = uid ?: return
        viewModelScope.launch {
            runCatching { watchlistRepository.addToWatchlist(myUid, movie.id) }
                .onSuccess { added ->
                    _messages.send(if (added) "Added to your watchlist" else "Already in your watchlist")
                }
                .onFailure { _messages.send("Couldn't add the movie.") }
        }
    }
}
