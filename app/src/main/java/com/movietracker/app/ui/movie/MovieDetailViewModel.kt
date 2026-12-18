package com.movietracker.app.ui.movie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movietracker.app.data.model.UserProfile
import com.movietracker.app.data.model.WatchlistItem
import com.movietracker.app.data.remote.TmdbMovieDetail
import com.movietracker.app.data.repository.AuthRepository
import com.movietracker.app.data.repository.FollowRepository
import com.movietracker.app.data.repository.SuggestionRepository
import com.movietracker.app.data.repository.TmdbRepository
import com.movietracker.app.data.repository.UserRepository
import com.movietracker.app.data.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MovieDetailUiState(
    val loading: Boolean = true,
    val detail: TmdbMovieDetail? = null,
    val error: String? = null,
    val myItem: WatchlistItem? = null,
    val friends: List<UserProfile> = emptyList(),
    val friendsLoading: Boolean = false,
    val busy: Boolean = false,
)

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val tmdbRepository: TmdbRepository,
    private val watchlistRepository: WatchlistRepository,
    private val suggestionRepository: SuggestionRepository,
    private val followRepository: FollowRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MovieDetailUiState())
    val state: StateFlow<MovieDetailUiState> = _state.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var loadedId: Int? = null
    private var friendsLoaded = false

    fun load(tmdbId: Int) {
        if (loadedId == tmdbId && _state.value.detail != null) return
        loadedId = tmdbId
        val uid = authRepository.currentUid
        _state.value = MovieDetailUiState(
            loading = true,
            myItem = _state.value.myItem?.takeIf { it.tmdbId == tmdbId },
            friends = _state.value.friends,
            friendsLoading = _state.value.friendsLoading,
        )
        viewModelScope.launch {
            val detailResult = runCatching { tmdbRepository.getMovieDetail(tmdbId) }
            val item = uid?.let { runCatching { watchlistRepository.find(it, tmdbId) }.getOrNull() }
            _state.value = _state.value.copy(
                loading = false,
                detail = detailResult.getOrNull(),
                error = detailResult.exceptionOrNull()?.let { friendlyMessage(it) },
                myItem = item,
            )
        }
    }

    private fun friendlyMessage(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            msg.contains("TMDB API key") -> msg
            msg.contains("Unable to resolve host") || msg.contains("network") -> "No internet connection."
            else -> "Couldn't load movie details."
        }
    }

    private fun refreshItem(tmdbId: Int) {
        val uid = authRepository.currentUid ?: return
        viewModelScope.launch {
            val item = runCatching { watchlistRepository.find(uid, tmdbId) }.getOrNull()
            _state.value = _state.value.copy(myItem = item)
        }
    }

    fun addToWatchlist(tmdbId: Int) {
        val uid = authRepository.currentUid ?: return
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true)
        viewModelScope.launch {
            val result = runCatching { watchlistRepository.addToWatchlist(uid, tmdbId) }
            _state.value = _state.value.copy(busy = false)
            result.onSuccess { added ->
                _messages.send(if (added) "Added to your watchlist" else "Already in your watchlist")
                refreshItem(tmdbId)
            }.onFailure { _messages.send(friendlyMessage(it)) }
        }
    }

    fun markWatched(tmdbId: Int) {
        val uid = authRepository.currentUid ?: return
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true)
        viewModelScope.launch {
            runCatching { watchlistRepository.markWatched(uid, tmdbId) }
                .onSuccess {
                    _state.value = _state.value.copy(busy = false)
                    _messages.send("Moved to Watched")
                    refreshItem(tmdbId)
                }
                .onFailure {
                    _state.value = _state.value.copy(busy = false)
                    _messages.send("Couldn't mark as watched.")
                }
        }
    }

    fun updateRating(tmdbId: Int, rating: Int?, note: String?) {
        val uid = authRepository.currentUid ?: return
        _state.value = _state.value.copy(busy = true)
        viewModelScope.launch {
            runCatching { watchlistRepository.updateRating(uid, tmdbId, rating, note) }
                .onSuccess {
                    _state.value = _state.value.copy(busy = false)
                    _messages.send("Rating saved")
                    refreshItem(tmdbId)
                }
                .onFailure {
                    _state.value = _state.value.copy(busy = false)
                    _messages.send("Couldn't save rating.")
                }
        }
    }

    fun remove(tmdbId: Int) {
        val uid = authRepository.currentUid ?: return
        _state.value = _state.value.copy(busy = true)
        viewModelScope.launch {
            runCatching { watchlistRepository.remove(uid, tmdbId) }
                .onSuccess {
                    _state.value = _state.value.copy(busy = false, myItem = null)
                    _messages.send("Removed from your watchlist")
                }
                .onFailure {
                    _state.value = _state.value.copy(busy = false)
                    _messages.send("Couldn't remove the movie.")
                }
        }
    }

    fun loadFriends() {
        if (friendsLoaded) return
        val uid = authRepository.currentUid ?: return
        friendsLoaded = true
        _state.value = _state.value.copy(friendsLoading = true)
        viewModelScope.launch {
            val friends = runCatching {
                val ids = followRepository.getFollowingIds(uid)
                userRepository.fetchUsers(ids).sortedBy { it.usernameLower }
            }.getOrDefault(emptyList())
            _state.value = _state.value.copy(friends = friends, friendsLoading = false)
        }
    }

    fun suggestTo(friend: UserProfile, tmdbId: Int) {
        val uid = authRepository.currentUid ?: return
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true)
        viewModelScope.launch {
            runCatching {
                val me = userRepository.getProfile(uid)
                suggestionRepository.suggest(
                    fromUid = uid,
                    fromUsername = me?.username.orEmpty(),
                    toUid = friend.uid,
                    toUsername = friend.username,
                    tmdbId = tmdbId,
                )
            }.onSuccess {
                _state.value = _state.value.copy(busy = false)
                _messages.send("Suggested to @${friend.username}")
            }.onFailure {
                _state.value = _state.value.copy(busy = false)
                _messages.send("Couldn't send suggestion.")
            }
        }
    }
}
