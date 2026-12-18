package com.movietracker.app.ui.auth

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movietracker.app.data.model.UserProfile
import com.movietracker.app.data.repository.AuthRepository
import com.movietracker.app.data.repository.UserRepository
import com.movietracker.app.data.repository.UsernameTakenException
import com.movietracker.app.ui.nav.Routes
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

sealed interface AuthEvent {
    data class Navigate(val route: String) : AuthEvent
    data class Message(val text: String) : AuthEvent
}

fun friendlyAuthMessage(error: Throwable): String {
    if (error is UsernameTakenException) return error.message ?: "That username is already taken."
    val raw = error.message.orEmpty()
    val lower = raw.lowercase()
    return when {
        lower.contains("password is invalid") || lower.contains("invalid credential") ||
            lower.contains("wrong password") || lower.contains("no user record") ->
            "Wrong email or password."
        lower.contains("email address is already in use") || lower.contains("already in use") ->
            "That email is already registered."
        lower.contains("badly formatted") || lower.contains("email address is badly") ->
            "Please enter a valid email address."
        lower.contains("at least 6 characters") || lower.contains("weak password") ->
            "Password must be at least 6 characters."
        lower.contains("network") || lower.contains("timeout") || lower.contains("unavailable") ->
            "No internet connection. Try again."
        lower.contains("api key") || lower.contains("api-key") || lower.contains("google-services") ->
            "Firebase isn't configured yet. Add app/google-services.json."
        raw.isBlank() -> "Something went wrong. Try again."
        else -> raw
    }
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {
    private val _target = MutableStateFlow<String?>(null)
    val target: StateFlow<String?> = _target.asStateFlow()

    init {
        viewModelScope.launch {
            delay(450) // let the logo animation breathe
            val uid = authRepository.currentUid
            _target.value = when {
                uid == null -> Routes.LOGIN
                else -> {
                    val profile = runCatching { userRepository.getProfile(uid) }.getOrNull()
                    if (profile == null) Routes.SETUP else Routes.WATCHLIST
                }
            }
        }
    }
}

data class LoginState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    private fun MutableStateFlow<LoginState>.update(block: (LoginState) -> LoginState) {
        value = block(value)
    }

    fun submit() {
        val current = _state.value
        if (current.loading) return
        if (current.email.isBlank() || current.password.isBlank()) {
            _state.value = current.copy(error = "Enter your email and password.")
            return
        }
        _state.value = current.copy(loading = true, error = null)
        viewModelScope.launch {
            runCatching { authRepository.signIn(current.email, current.password) }
                .onSuccess {
                    val uid = authRepository.currentUid
                    val profile = uid?.let { runCatching { userRepository.getProfile(it) }.getOrNull() }
                    _state.value = _state.value.copy(loading = false)
                    _events.send(
                        AuthEvent.Navigate(if (profile == null) Routes.SETUP else Routes.WATCHLIST)
                    )
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(loading = false, error = friendlyAuthMessage(error))
                }
        }
    }
}

enum class UsernameStatus { IDLE, INVALID, CHECKING, AVAILABLE, TAKEN }

data class SignUpState(
    val email: String = "",
    val password: String = "",
    val username: String = "",
    val usernameStatus: UsernameStatus = UsernameStatus.IDLE,
    val loading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class SignUpViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SignUpState())
    val state: StateFlow<SignUpState> = _state.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var usernameJob: Job? = null

    fun onEmailChange(value: String) { _state.value = _state.value.copy(email = value, error = null) }
    fun onPasswordChange(value: String) { _state.value = _state.value.copy(password = value, error = null) }

    fun onUsernameChange(value: String) {
        val cleaned = value.trim().filter { it.isLetterOrDigit() || it == '_' }
        usernameJob?.cancel()
        if (cleaned.isEmpty()) {
            _state.value = _state.value.copy(username = cleaned, usernameStatus = UsernameStatus.IDLE)
            return
        }
        if (cleaned.length < 3 || cleaned.length > 20) {
            _state.value = _state.value.copy(username = cleaned, usernameStatus = UsernameStatus.INVALID)
            return
        }
        _state.value = _state.value.copy(username = cleaned, usernameStatus = UsernameStatus.CHECKING, error = null)
        usernameJob = viewModelScope.launch {
            delay(380)
            val available = authRepository.isUsernameAvailable(cleaned)
            if (_state.value.username == cleaned) {
                _state.value = _state.value.copy(
                    usernameStatus = if (available) UsernameStatus.AVAILABLE else UsernameStatus.TAKEN
                )
            }
        }
    }

    fun submit() {
        val current = _state.value
        if (current.loading) return
        val problem = when {
            current.email.isBlank() || !current.email.contains("@") -> "Enter a valid email address."
            current.password.length < 6 -> "Password must be at least 6 characters."
            current.usernameStatus == UsernameStatus.INVALID -> "Username must be 3–20 letters, numbers or underscore."
            current.usernameStatus == UsernameStatus.TAKEN -> "That username is already taken."
            current.username.isBlank() -> "Choose a username."
            else -> null
        }
        if (problem != null) {
            _state.value = current.copy(error = problem, password = current.password)
            return
        }
        _state.value = current.copy(loading = true, error = null)
        viewModelScope.launch {
            runCatching { authRepository.signUp(current.email, current.password, current.username) }
                .onSuccess {
                    _state.value = _state.value.copy(loading = false)
                    _events.send(AuthEvent.Navigate(Routes.SETUP))
                }
                .onFailure { error ->
                    val message = friendlyAuthMessage(error)
                    _state.value = _state.value.copy(
                        loading = false,
                        error = message,
                        usernameStatus = if (error is UsernameTakenException) UsernameStatus.TAKEN else _state.value.usernameStatus,
                    )
                }
        }
    }
}

data class ProfileEditState(
    val username: String = "",
    val bio: String = "",
    val photoUri: Uri? = null,
    val existingPhotoUrl: String? = null,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProfileEditViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileEditState())
    val state: StateFlow<ProfileEditState> = _state.asStateFlow()

    private val _events = Channel<AuthEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val uid = authRepository.currentUid
            val profile: UserProfile? = uid?.let { runCatching { userRepository.getProfile(it) }.getOrNull() }
            _state.value = _state.value.copy(
                username = profile?.username.orEmpty(),
                bio = profile?.bio.orEmpty(),
                existingPhotoUrl = profile?.photoUrl,
                loading = false,
            )
        }
    }

    fun onBioChange(value: String) { _state.value = _state.value.copy(bio = value.take(160), error = null) }
    fun onPhotoPicked(uri: Uri?) { _state.value = _state.value.copy(photoUri = uri) }

    fun save() {
        val current = _state.value
        val uid = authRepository.currentUid
        if (current.saving || uid == null) return
        _state.value = current.copy(saving = true, error = null)
        viewModelScope.launch {
            runCatching {
                val uploaded = current.photoUri?.let { userRepository.uploadAvatar(uid, it) }
                userRepository.updateProfile(uid, current.bio, uploaded ?: current.existingPhotoUrl)
            }.onSuccess {
                _state.value = _state.value.copy(saving = false)
                _events.send(AuthEvent.Message("Profile saved"))
            }.onFailure { error ->
                _state.value = _state.value.copy(
                    saving = false,
                    error = if (error.message?.contains("PERMISSION_DENIED") == true)
                        "Firebase permissions blocked this. Check your Storage rules."
                    else friendlyAuthMessage(error),
                )
            }
        }
    }
}
