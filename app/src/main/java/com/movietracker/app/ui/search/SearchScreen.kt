package com.movietracker.app.ui.search

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movietracker.app.data.remote.TmdbMovie
import com.movietracker.app.ui.components.Avatar
import com.movietracker.app.ui.components.EmptyState
import com.movietracker.app.ui.components.PosterImage
import com.movietracker.app.ui.components.ShimmerBox
import com.movietracker.app.ui.movie.MovieDetailSheet
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaBackground
import com.movietracker.app.ui.theme.CinemaCard
import com.movietracker.app.ui.theme.CinemaOutline
import com.movietracker.app.ui.theme.CinemaSurfaceVariant
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextMuted
import com.movietracker.app.ui.theme.CinemaWarning

private fun tmdbPoster(path: String?, size: String = "w342"): String? =
    path?.let { "https://image.tmdb.org/t/p/$size$it" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenProfile: (String) -> Unit,
    vm: SearchViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detailMovieId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground),
    ) {
        Text(
            text = "Search",
            color = CinemaText,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
        )
        SingleChoiceSegmentedButtonRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            SegmentedButton(
                selected = tab == 0,
                onClick = { tab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = CinemaAccent,
                    activeContentColor = CinemaText,
                    inactiveContainerColor = CinemaCard,
                    inactiveContentColor = CinemaTextMuted,
                ),
                label = { Text("Movies") },
            )
            SegmentedButton(
                selected = tab == 1,
                onClick = { tab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = CinemaAccent,
                    activeContentColor = CinemaText,
                    inactiveContainerColor = CinemaCard,
                    inactiveContentColor = CinemaTextMuted,
                ),
                label = { Text("People") },
            )
        }

        if (tab == 0) {
            OutlinedTextField(
                value = state.movieQuery,
                onValueChange = vm::onMovieQueryChange,
                placeholder = { Text("Search movies on TMDB", color = CinemaTextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CinemaTextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CinemaText,
                    unfocusedTextColor = CinemaText,
                    focusedBorderColor = CinemaAccent,
                    unfocusedBorderColor = CinemaOutline,
                    cursorColor = CinemaAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )

            when {
                state.movieLoading -> {
                    Column(
                        Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        repeat(4) { SearchShimmerRow() }
                    }
                }

                state.movieError != null -> {
                    EmptyState(title = state.movieError ?: "Search failed", modifier = Modifier.fillMaxSize())
                }

                state.movieQuery.isBlank() -> {
                    EmptyState(
                        title = "Find a movie",
                        subtitle = "Type a title, pick the right match and add it to your watchlist.",
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                state.movieResults.isEmpty() -> {
                    EmptyState(
                        title = "No movies found",
                        subtitle = "Try a different title.",
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.movieResults, key = { it.id }) { movie ->
                            MovieResultRow(
                                movie = movie,
                                inWatchlist = movie.id in state.myWatchlistIds,
                                onClick = { detailMovieId = movie.id },
                                onAdd = { vm.addMovie(movie) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = state.peopleQuery,
                onValueChange = vm::onPeopleQueryChange,
                placeholder = { Text("Search by username", color = CinemaTextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CinemaTextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CinemaText,
                    unfocusedTextColor = CinemaText,
                    focusedBorderColor = CinemaAccent,
                    unfocusedBorderColor = CinemaOutline,
                    cursorColor = CinemaAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )

            when {
                state.peopleLoading -> {
                    Column(
                        Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        repeat(3) { SearchShimmerRow() }
                    }
                }

                state.peopleError != null -> EmptyState(title = state.peopleError ?: "Search failed", modifier = Modifier.fillMaxSize())

                state.peopleQuery.isBlank() -> {
                    EmptyState(
                        title = "Find people",
                        subtitle = "Search usernames to follow friends and see what they've watched.",
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                state.peopleResults.isEmpty() -> {
                    EmptyState(title = "No users found", subtitle = "Try another username.", modifier = Modifier.fillMaxSize())
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.peopleResults, key = { it.uid }) { user ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CinemaCard)
                                    .clickable { onOpenProfile(user.uid) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Avatar(user.photoUrl, user.username, size = 46.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "@${user.username}",
                                        color = CinemaText,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    if (user.bio.isNotBlank()) {
                                        Text(
                                            text = user.bio,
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

    detailMovieId?.let { id ->
        MovieDetailSheet(movieId = id, onDismiss = { detailMovieId = null })
    }
}

@Composable
private fun SearchShimmerRow() {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CinemaCard)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShimmerBox(Modifier.size(width = 56.dp, height = 84.dp), RoundedCornerShape(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.padding(top = 6.dp)) { ShimmerBox(Modifier.fillMaxWidth(0.7f).height(18.dp)) }
            ShimmerBox(Modifier.fillMaxWidth(0.25f).height(14.dp))
            ShimmerBox(Modifier.fillMaxWidth().height(28.dp))
        }
    }
}

@Composable
private fun MovieResultRow(
    movie: TmdbMovie,
    inWatchlist: Boolean,
    onClick: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CinemaCard)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PosterImage(
            url = tmdbPoster(movie.posterPath),
            contentDescription = movie.title,
            modifier = Modifier.size(width = 56.dp, height = 84.dp),
            cornerRadius = 10.dp,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = movie.title ?: "Untitled",
                color = CinemaText,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (movie.year.isNotBlank()) {
                Text(movie.year, color = CinemaTextMuted, style = MaterialTheme.typography.bodySmall)
            }
            val overview = movie.overview?.trim().orEmpty()
            if (overview.isNotEmpty()) {
                Text(
                    text = overview,
                    color = CinemaTextMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onAdd) {
            Icon(
                imageVector = if (inWatchlist) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                contentDescription = if (inWatchlist) "In your watchlist" else "Add to watchlist",
                tint = if (inWatchlist) CinemaAccent else CinemaText,
            )
        }
    }
}
