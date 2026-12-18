package com.movietracker.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movietracker.app.data.model.UserProfile
import com.movietracker.app.data.remote.TmdbMovie
import com.movietracker.app.data.repository.AuthRepository
import com.movietracker.app.data.repository.FollowRepository
import com.movietracker.app.data.repository.TmdbRepository
import com.movietracker.app.data.repository.UserRepository
import com.movietracker.app.data.repository.WatchlistEntry
import com.movietracker.app.data.repository.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val uid: String? = null,
    val isOwn: Boolean = false,
    val loading: Boolean = true,
    val profile: UserProfile? = null,
    val watchedCount: Int = 0,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val watched: List<WatchlistEntry> = emptyList(),
    val isFollowing: Boolean = false,
    val followBusy: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val followRepository: FollowRepository,
    private val watchlistRepository: WatchlistRepository,
    private val tmdbRepository: TmdbRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val myUid = authRepository.currentUid
    private var loadedUid: String? = null

    fun load(targetUid: String?) {
        val uid = targetUid ?: myUid
        if (uid == null) {
            _state.value = _state.value.copy(loading = false, error = "You're not signed in.")
            return
        }
        if (loadedUid == uid) return
        loadedUid = uid
        val isOwn = uid == myUid
        _state.value = ProfileUiState(uid = uid, isOwn = isOwn, loading = true)

        viewModelScope.launch {
            userRepository.observeProfile(uid).collect { profile ->
                _state.value = _state.value.copy(
                    profile = profile,
                    loading = false,
                    error = if (profile == null) "Profile not found." else null,
                )
            }
        }

        viewModelScope.launch {
            watchlistRepository.observeWatched(uid).collectLatest { items ->
                _state.value = _state.value.copy(
                    watchedCount = items.size,
                    watched = items.map { WatchlistEntry(it, null) },
                )
                val movies = HashMap<Int, TmdbMovie>()
                for (item in items) {
                    runCatching { tmdbRepository.getMovie(item.tmdbId) }
                        .getOrNull()
                        ?.let { movies[item.tmdbId] = it }
                    _state.value = _state.value.copy(
                        watched = items.map { WatchlistEntry(it, movies[it.tmdbId]) }
                    )
                }
            }
        }

        viewModelScope.launch {
            followRepository.observeFollowers(uid).collect { list ->
                _state.value = _state.value.copy(followersCount = list.size)
            }
        }

        viewModelScope.launch {
            followRepository.observeFollowing(uid).collect { list ->
                _state.value = _state.value.copy(followingCount = list.size)
            }
        }

        if (!isOwn && myUid != null) {
            viewModelScope.launch {
                val following = runCatching { followRepository.isFollowing(myUid, uid) }.getOrDefault(false)
                _state.value = _state.value.copy(isFollowing = following)
            }
        }
    }

    fun toggleFollow() {
        val target = _state.value.uid ?: return
        val me = myUid ?: return
        if (_state.value.followBusy || target == me) return
        val currentlyFollowing = _state.value.isFollowing
        _state.value = _state.value.copy(followBusy = true)
        viewModelScope.launch {
            runCatching {
                if (currentlyFollowing) followRepository.unfollow(me, target)
                else followRepository.follow(me, target)
            }.onSuccess {
                _state.value = _state.value.copy(followBusy = false, isFollowing = !currentlyFollowing)
            }.onFailure {
                _state.value = _state.value.copy(followBusy = false)
                _messages.send("Couldn't update follow. Try again.")
            }
        }
    }

    fun signOut() {
        authRepository.signOut()
    }
}

data class FollowListUiState(
    val loading: Boolean = true,
    val profiles: List<UserProfile> = emptyList(),
    val error: String? = null,
)

@HiltViewModel
class FollowListViewModel @Inject constructor(
    private val followRepository: FollowRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FollowListUiState())
    val state: StateFlow<FollowListUiState> = _state.asStateFlow()

    private var loadedKey: String? = null

    fun load(uid: String, type: String) {
        val key = "$uid/$type"
        if (loadedKey == key) return
        loadedKey = key
        _state.value = FollowListUiState(loading = true)
        val idsFlow: Flow<List<String>> = if (type == "followers") {
            followRepository.observeFollowers(uid).map { list -> list.map { it.followerId } }
        } else {
            followRepository.observeFollowing(uid).map { list -> list.map { it.followingId } }
        }
        viewModelScope.launch {
            idsFlow.collectLatest { ids ->
                val users = runCatching { userRepository.fetchUsers(ids) }.getOrNull()
                if (users == null) {
                    _state.value = FollowListUiState(loading = false, error = "Couldn't load this list.")
                } else {
                    _state.value = FollowListUiState(
                        loading = false,
                        profiles = users.sortedBy { it.usernameLower },
                    )
                }
            }
        }
    }
}
