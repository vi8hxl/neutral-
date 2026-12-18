package com.movietracker.app.ui.suggestions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movietracker.app.data.model.Suggestion
import com.movietracker.app.data.model.SuggestionStatus
import com.movietracker.app.data.remote.TmdbMovie
import com.movietracker.app.data.repository.AuthRepository
import com.movietracker.app.data.repository.SuggestionRepository
import com.movietracker.app.data.repository.TmdbRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SuggestionEntry(
    val suggestion: Suggestion,
    val movie: TmdbMovie?,
)

data class SuggestionsUiState(
    val uid: String? = null,
    val loading: Boolean = true,
    val received: List<SuggestionEntry> = emptyList(),
    val sent: List<SuggestionEntry> = emptyList(),
    val busyIds: Set<String> = emptySet(),
    val error: String? = null,
)

@HiltViewModel
class SuggestionsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val suggestionRepository: SuggestionRepository,
    private val tmdbRepository: TmdbRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SuggestionsUiState())
    val state: StateFlow<SuggestionsUiState> = _state.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val uid = authRepository.currentUid

    init {
        val myUid = uid
        if (myUid == null) {
            _state.value = SuggestionsUiState(loading = false, error = "You're not signed in.")
        } else {
            _state.value = SuggestionsUiState(uid = myUid)
            viewModelScope.launch {
                combine(
                    suggestionRepository.observeReceived(myUid),
                    suggestionRepository.observeSent(myUid),
                ) { received, sent -> received to sent }
                    .collectLatest { (received, sent) ->
                        _state.value = _state.value.copy(
                            loading = false,
                            received = received.map { SuggestionEntry(it, null) },
                            sent = sent.map { SuggestionEntry(it, null) },
                        )
                        val movies = HashMap<Int, TmdbMovie>()
                        val allIds = (received + sent).map { it.tmdbId }.distinct()
                        for (id in allIds) {
                            runCatching { tmdbRepository.getMovie(id) }.getOrNull()?.let { movies[id] = it }
                            _state.value = _state.value.copy(
                                received = received.map { SuggestionEntry(it, movies[it.tmdbId]) },
                                sent = sent.map { SuggestionEntry(it, movies[it.tmdbId]) },
                            )
                        }
                    }
            }
        }
    }

    fun accept(suggestion: Suggestion) {
        if (suggestion.id in _state.value.busyIds) return
        val busy = _state.value.busyIds + suggestion.id
        _state.value = _state.value.copy(busyIds = busy)
        viewModelScope.launch {
            runCatching { suggestionRepository.accept(suggestion) }
                .onSuccess { _messages.send("Added to your watchlist") }
                .onFailure { _messages.send("Couldn't accept. Try again.") }
            _state.value = _state.value.copy(busyIds = _state.value.busyIds - suggestion.id)
        }
    }

    fun ignore(suggestion: Suggestion) {
        if (suggestion.id in _state.value.busyIds) return
        val busy = _state.value.busyIds + suggestion.id
        _state.value = _state.value.copy(busyIds = busy)
        viewModelScope.launch {
            runCatching { suggestionRepository.ignore(suggestion) }
                .onSuccess { _messages.send("Ignored") }
                .onFailure { _messages.send("Couldn't ignore. Try again.") }
            _state.value = _state.value.copy(busyIds = _state.value.busyIds - suggestion.id)
        }
    }
}
