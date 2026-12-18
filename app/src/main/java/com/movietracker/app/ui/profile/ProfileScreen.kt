package com.movietracker.app.ui.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movietracker.app.data.model.UserProfile
import com.movietracker.app.ui.components.Avatar
import com.movietracker.app.ui.components.EmptyState
import com.movietracker.app.ui.components.PosterTile
import com.movietracker.app.ui.components.ShimmerBox
import com.movietracker.app.ui.movie.MovieDetailSheet
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaBackground
import com.movietracker.app.ui.theme.CinemaCard
import com.movietracker.app.ui.theme.CinemaOutline
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextMuted

private fun tmdbPoster(path: String?, size: String = "w342"): String? =
    path?.let { "https://image.tmdb.org/t/p/$size$it" }

@Composable
fun ProfileScreen(
    uid: String?,
    onEditProfile: () -> Unit,
    onOpenFollows: (String, String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onSignOut: () -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var detailMovieId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(uid) { vm.load(uid) }
    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(CinemaBackground),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ProfileHeader(
                state = state,
                onEditProfile = onEditProfile,
                onOpenFollows = onOpenFollows,
                onToggleFollow = vm::toggleFollow,
                onSignOut = {
                    vm.signOut()
                    onSignOut()
                },
            )
        }

        if (state.loading && state.watched.isEmpty()) {
            items(9) {
                ShimmerBox(
                    Modifier.fillMaxWidth().aspectRatio(2f / 3f),
                    RoundedCornerShape(12.dp),
                )
            }
        } else if (state.error != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(title = state.error ?: "Profile not found.", modifier = Modifier.fillMaxWidth())
            }
        } else if (state.watched.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    title = if (state.isOwn) "No watched movies yet" else "Nothing watched yet",
                    subtitle = if (state.isOwn) "Mark movies watched and they appear here as posters."
                    else "Movies they rate will show up here.",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            gridItems(state.watched, key = { it.item.id }) { entry ->
                PosterTile(
                    posterUrl = tmdbPoster(entry.movie?.posterPath),
                    title = entry.movie?.title ?: "Movie",
                    onClick = { detailMovieId = entry.item.tmdbId },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                        .animateItem(),
                )
            }
        }
    }

    detailMovieId?.let { id ->
        MovieDetailSheet(movieId = id, onDismiss = { detailMovieId = null })
    }
}

@Composable
private fun ProfileHeader(
    state: ProfileUiState,
    onEditProfile: () -> Unit,
    onOpenFollows: (String, String) -> Unit,
    onToggleFollow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val profile = state.profile
    val uid = state.uid
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (profile == null && state.loading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ShimmerBox(Modifier.size(88.dp), RoundedCornerShape(44.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(Modifier.fillMaxWidth(0.6f).size(width = 160.dp, height = 22.dp))
                    ShimmerBox(Modifier.fillMaxWidth(0.4f).size(width = 120.dp, height = 16.dp))
                }
            }
        } else if (profile != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Avatar(
                    photoUrl = profile.photoUrl,
                    username = profile.username,
                    size = 88.dp,
                    modifier = Modifier.border(2.dp, CinemaAccent, CircleShape),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "@${profile.username}",
                        color = CinemaText,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    if (profile.bio.isNotBlank()) {
                        Text(
                            text = profile.bio,
                            color = CinemaTextMuted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StatItem(count = state.watchedCount, label = "Watched")
                StatItem(
                    count = state.followersCount,
                    label = "Followers",
                    onClick = if (uid != null) ({ onOpenFollows(uid, "followers") }) else null,
                )
                StatItem(
                    count = state.followingCount,
                    label = "Following",
                    onClick = if (uid != null) ({ onOpenFollows(uid, "following") }) else null,
                )
            }

            if (state.isOwn) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onEditProfile,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAccent, contentColor = CinemaText),
                        modifier = Modifier.weight(1f),
                    ) { Text("Edit profile") }
                    TextButton(onClick = onSignOut) {
                        Text("Log out", color = CinemaTextMuted)
                    }
                }
            } else {
                if (state.followBusy) {
                    CircularProgressIndicator(color = CinemaAccent, modifier = Modifier.size(22.dp))
                } else if (state.isFollowing) {
                    OutlinedButton(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Following", color = CinemaText) }
                } else {
                    Button(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAccent, contentColor = CinemaText),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Follow") }
                }
            }
        }
    }
}

@Composable
private fun StatItem(count: Int, label: String, onClick: (() -> Unit)? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(
            text = count.toString(),
            color = CinemaText,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = label,
            color = CinemaTextMuted,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
fun FollowListScreen(
    uid: String,
    type: String,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    vm: FollowListViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(uid, type) { vm.load(uid, type) }

    Column(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = CinemaText,
                )
            }
            Text(
                text = if (type == "followers") "Followers" else "Following",
                color = CinemaText,
                style = MaterialTheme.typography.headlineMedium,
            )
        }

        when {
            state.loading -> {
                Column(
                    Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(5) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ShimmerBox(Modifier.size(46.dp), RoundedCornerShape(23.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ShimmerBox(Modifier.fillMaxWidth(0.45f).size(width = 140.dp, height = 16.dp))
                                ShimmerBox(Modifier.fillMaxWidth(0.3f).size(width = 100.dp, height = 12.dp))
                            }
                        }
                    }
                }
            }

            state.error != null -> EmptyState(title = state.error ?: "Couldn't load list", modifier = Modifier.fillMaxSize())

            state.profiles.isEmpty() -> {
                EmptyState(
                    title = if (type == "followers") "No followers yet" else "Not following anyone yet",
                    subtitle = if (type == "followers") "Share your username so friends can follow you."
                    else "Search People to follow friends.",
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.profiles, key = { it.uid }) { profile: UserProfile ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CinemaCard)
                                .clickable { onOpenProfile(profile.uid) }
                                .padding(12.dp)
                                .animateItem(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Avatar(profile.photoUrl, profile.username, size = 46.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "@${profile.username}",
                                    color = CinemaText,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (profile.bio.isNotBlank()) {
                                    Text(
                                        text = profile.bio,
                                        color = CinemaTextMuted,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
