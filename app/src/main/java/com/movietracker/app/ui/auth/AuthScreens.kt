package com.movietracker.app.ui.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.movietracker.app.R
import com.movietracker.app.ui.components.Avatar
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaBackground
import com.movietracker.app.ui.theme.CinemaOutline
import com.movietracker.app.ui.theme.CinemaSurface
import com.movietracker.app.ui.theme.CinemaSurfaceVariant
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextFaint
import com.movietracker.app.ui.theme.CinemaTextMuted
import com.movietracker.app.ui.theme.CinemaWarning
import kotlinx.coroutines.launch

@Composable
fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = CinemaText,
            unfocusedTextColor = CinemaText,
            focusedBorderColor = CinemaAccent,
            unfocusedBorderColor = CinemaOutline,
            focusedLabelColor = CinemaAccent,
            unfocusedLabelColor = CinemaTextMuted,
            cursorColor = CinemaAccent,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CinemaAccent,
            contentColor = CinemaText,
            disabledContainerColor = CinemaAccent.copy(alpha = 0.4f),
        ),
        modifier = modifier.fillMaxWidth().height(52.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(color = CinemaText, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun SplashScreen(
    onNavigate: (String) -> Unit,
    vm: SplashViewModel = hiltViewModel(),
) {
    val target by vm.target.collectAsStateWithLifecycle()
    val scale = remember { Animatable(0.8f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(400, easing = FastOutSlowInEasing)) }
        alpha.animateTo(1f, tween(400))
    }
    LaunchedEffect(target) { target?.let(onNavigate) }

    Box(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "Movie Tracker logo",
                modifier = Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        this.alpha = alpha.value
                    },
            )
            Text(
                text = "Movie Tracker",
                color = CinemaText,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.graphicsLayer { this.alpha = alpha.value },
            )
            Text(
                text = "Your watchlist, watched together",
                color = CinemaTextMuted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.graphicsLayer { this.alpha = alpha.value },
            )
        }
    }
}

@Composable
fun LoginScreen(
    onLoginSuccess: (String) -> Unit,
    onSignUpClick: () -> Unit,
    vm: LoginViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            if (event is AuthEvent.Navigate) onLoginSuccess(event.route)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(72.dp),
        )
        Text("Welcome back", color = CinemaText, style = MaterialTheme.typography.headlineLarge)
        Text(
            "Sign in to see your watchlist.",
            color = CinemaTextMuted,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        AuthField(state.email, vm::onEmailChange, "Email", keyboardType = KeyboardType.Email, enabled = !state.loading)
        AuthField(state.password, vm::onPasswordChange, "Password", isPassword = true, enabled = !state.loading)

        state.error?.let { message ->
            Text(message, color = CinemaWarning, style = MaterialTheme.typography.bodyMedium)
        }

        PrimaryButton("Log in", onClick = { scope.launch { vm.submit() } }, loading = state.loading)

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("New here?", color = CinemaTextMuted, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onSignUpClick) {
                Text("Create an account", color = CinemaAccent)
            }
        }
    }
}

@Composable
fun SignUpScreen(
    onSignedUp: () -> Unit,
    onBackToLogin: () -> Unit,
    vm: SignUpViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            if (event is AuthEvent.Navigate) onSignedUp()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onBackToLogin, modifier = Modifier.padding(top = 8.dp)) {
            Text("← Log in", color = CinemaTextMuted)
        }
        Text("Create account", color = CinemaText, style = MaterialTheme.typography.headlineLarge)
        Text(
            "Pick a username people will see on your profile.",
            color = CinemaTextMuted,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 6.dp),
        )

        AuthField(state.email, vm::onEmailChange, "Email", keyboardType = KeyboardType.Email, enabled = !state.loading)
        AuthField(state.password, vm::onPasswordChange, "Password (6+ characters)", isPassword = true, enabled = !state.loading)
        AuthField(state.username, vm::onUsernameChange, "Username", enabled = !state.loading)

        val hint = when (state.usernameStatus) {
            UsernameStatus.INVALID -> "3–20 letters, numbers or underscore." to CinemaWarning
            UsernameStatus.CHECKING -> "Checking availability…" to CinemaTextMuted
            UsernameStatus.AVAILABLE -> "@${state.username} is available" to CinemaAccent
            UsernameStatus.TAKEN -> "That username is taken." to CinemaWarning
            UsernameStatus.IDLE -> null
        }
        if (hint != null) {
            Text(hint.first, color = hint.second, style = MaterialTheme.typography.bodySmall)
        }

        state.error?.let { message ->
            Text(message, color = CinemaWarning, style = MaterialTheme.typography.bodyMedium)
        }

        PrimaryButton(
            "Create account",
            onClick = { scope.launch { vm.submit() } },
            loading = state.loading,
        )
    }
}

@Composable
fun ProfileEditScreen(
    isSetup: Boolean,
    onDone: () -> Unit,
    onSkip: (() -> Unit)? = null,
    vm: ProfileEditViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        vm.onPhotoPicked(uri)
    }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            if (event is AuthEvent.Message) onDone()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (isSetup) "Set up your profile" else "Edit profile",
            color = CinemaText,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            if (isSetup) "Add a photo and a short bio — or skip for now." else "Update your photo and bio.",
            color = CinemaTextMuted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth(),
        )

        Box(contentAlignment = Alignment.Center) {
            if (state.photoUri != null) {
                AsyncImage(
                    model = state.photoUri,
                    contentDescription = "Selected photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(104.dp).clip(CircleShape),
                )
            } else {
                Avatar(photoUrl = state.existingPhotoUrl, username = state.username, size = 104.dp)
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(CinemaAccent)
                    .clickable {
                        picker.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Choose photo", tint = CinemaText, modifier = Modifier.size(18.dp))
            }
        }

        OutlinedTextField(
            value = state.bio,
            onValueChange = vm::onBioChange,
            label = { Text("Short bio (optional)") },
            enabled = !state.saving,
            minLines = 3,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = CinemaText,
                unfocusedTextColor = CinemaText,
                focusedBorderColor = CinemaAccent,
                unfocusedBorderColor = CinemaOutline,
                focusedLabelColor = CinemaAccent,
                unfocusedLabelColor = CinemaTextMuted,
                cursorColor = CinemaAccent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        state.error?.let { message ->
            Text(message, color = CinemaWarning, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth())
        }

        PrimaryButton(
            if (isSetup) "Save profile" else "Save changes",
            onClick = { scope.launch { vm.save() } },
            loading = state.saving,
        )

        if (isSetup && onSkip != null) {
            OutlinedButton(
                onClick = onSkip,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Skip for now", color = CinemaTextMuted)
            }
        }
        if (state.loading) {
            CircularProgressIndicator(color = CinemaAccent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(12.dp))
    }
}
