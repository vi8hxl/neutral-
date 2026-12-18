package com.movietracker.app.ui.suggestions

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.movietracker.app.data.model.SuggestionStatus
import com.movietracker.app.ui.components.EmptyState
import com.movietracker.app.ui.components.PosterImage
import com.movietracker.app.ui.components.ShimmerBox
import com.movietracker.app.ui.movie.MovieDetailSheet
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaBackground
import com.movietracker.app.ui.theme.CinemaCard
import com.movietracker.app.ui.theme.CinemaGold
import com.movietracker.app.ui.theme.CinemaOutline
import com.movietracker.app.ui.theme.CinemaSuccess
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextMuted
import com.movietracker.app.ui.theme.CinemaWarning

private fun tmdbPoster(path: String?, size: String = "w342"): String? =
    path?.let { "https://image.tmdb.org/t/p/$size$it" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestionsScreen(
    vm: SuggestionsViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detailMovieId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val shown = if (tab == 0) state.received else state.sent

    Column(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground),
    ) {
        Text(
            text = "Suggestions",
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
                label = { Text("Received") },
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
                label = { Text("Sent") },
            )
        }

        when {
            state.loading -> {
                Column(
                    Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(3) { SuggestionShimmerRow() }
                }
            }

            state.error != null -> EmptyState(title = state.error ?: "Something went wrong", modifier = Modifier.fillMaxSize())

            shown.isEmpty() -> {
                EmptyState(
                    title = if (tab == 0) "No suggestions yet" else "You haven't suggested anything",
                    subtitle = if (tab == 0) "When a friend suggests a movie, accept it to add it to your watchlist."
                    else "Open a movie on your watchlist and tap a friend to suggest it.",
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(shown, key = { it.suggestion.id }) { entry ->
                        SuggestionCard(
                            entry = entry,
                            isIncoming = tab == 0,
                            busy = entry.suggestion.id in state.busyIds,
                            onAccept = { vm.accept(entry.suggestion) },
                            onIgnore = { vm.ignore(entry.suggestion) },
                            onClick = { detailMovieId = entry.suggestion.tmdbId },
                            modifier = Modifier.animateItem(),
                        )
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
private fun SuggestionShimmerRow() {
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
            ShimmerBox(Modifier.fillMaxWidth(0.45f).height(14.dp))
            ShimmerBox(Modifier.fillMaxWidth().height(32.dp))
        }
    }
}

@Composable
private fun SuggestionCard(
    entry: SuggestionEntry,
    isIncoming: Boolean,
    busy: Boolean,
    onAccept: () -> Unit,
    onIgnore: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val suggestion = entry.suggestion
    val movie = entry.movie
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CinemaCard)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(width = 56.dp, height = 84.dp)) {
                if (movie == null) {
                    ShimmerBox(Modifier.fillMaxSize(), RoundedCornerShape(10.dp))
                } else {
                    PosterImage(
                        url = tmdbPoster(movie.posterPath),
                        contentDescription = movie.title,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 10.dp,
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (movie == null) {
                    ShimmerBox(Modifier.fillMaxWidth(0.7f).height(18.dp))
                    ShimmerBox(Modifier.fillMaxWidth(0.35f).height(14.dp))
                } else {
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
                }
                val who = if (isIncoming) "From @${suggestion.fromUsername}" else "To @${suggestion.toUsername}"
                Text(who, color = CinemaGold, style = MaterialTheme.typography.labelMedium)
            }
        }

        if (suggestion.status == SuggestionStatus.PENDING && isIncoming) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onAccept,
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaAccent, contentColor = CinemaText),
                    modifier = Modifier.weight(1f).height(42.dp),
                ) {
                    Text("Accept")
                }
                OutlinedButton(
                    onClick = onIgnore,
                    enabled = !busy,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(42.dp),
                ) {
                    Text("Ignore", color = CinemaTextMuted)
                }
            }
        } else {
            val (label, color) = when (suggestion.status) {
                SuggestionStatus.PENDING -> "Pending" to CinemaWarning
                SuggestionStatus.ACCEPTED -> "Accepted" to CinemaSuccess
                SuggestionStatus.IGNORED -> "Ignored" to CinemaTextMuted
            }
            Text(label, color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}
