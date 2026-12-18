package com.movietracker.app.ui.watchlist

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movietracker.app.data.model.WatchStatus
import com.movietracker.app.data.model.WatchlistItem
import com.movietracker.app.data.repository.WatchlistEntry
import com.movietracker.app.ui.auth.PrimaryButton
import com.movietracker.app.ui.components.EmptyState
import com.movietracker.app.ui.components.PosterImage
import com.movietracker.app.ui.components.ShimmerBox
import com.movietracker.app.ui.components.StarRatingDisplay
import com.movietracker.app.ui.components.StarRatingInput
import com.movietracker.app.ui.components.TickingCheckbox
import com.movietracker.app.ui.movie.MovieDetailSheet
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaBackground
import com.movietracker.app.ui.theme.CinemaCard
import com.movietracker.app.ui.theme.CinemaGold
import com.movietracker.app.ui.theme.CinemaOutline
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextMuted
import kotlinx.coroutines.delay

private fun tmdbPoster(path: String?, size: String = "w500"): String? =
    path?.let { "https://image.tmdb.org/t/p/$size$it" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    onAddMovie: () -> Unit,
    vm: WatchlistViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var ratingItem by remember { mutableStateOf<WatchlistItem?>(null) }
    var ratingTitle by remember { mutableStateOf("") }
    var detailMovieId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val toWatch = state.entries.filter { it.item.status == WatchStatus.TO_WATCH }
    val watched = state.entries.filter { it.item.status == WatchStatus.WATCHED }
    val shown = if (tab == 0) toWatch else watched

    Box(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground),
    ) {
        Column(Modifier.fillMaxSize()) {
            Text(
                text = "Watchlist",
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
                    label = { Text("To watch (${toWatch.size})") },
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
                    label = { Text("Watched (${watched.size})") },
                )
            }

            when {
                state.loading -> {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        repeat(4) { ShimmerRow() }
                    }
                }

                state.error != null -> {
                    EmptyState(
                        title = state.error ?: "Something went wrong",
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                shown.isEmpty() -> {
                    EmptyState(
                        title = if (tab == 0) "Nothing to watch yet" else "Nothing watched yet",
                        subtitle = if (tab == 0) "Tap + to search TMDB and add your first movie."
                        else "Tick a movie in To watch and it lands here with your rating.",
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(shown, key = { it.item.id }) { entry ->
                            WatchlistRow(
                                entry = entry,
                                onClick = { detailMovieId = entry.item.tmdbId },
                                onTick = {
                                    vm.markWatched(entry.item.tmdbId)
                                    ratingTitle = entry.movie?.title ?: "Movie"
                                    ratingItem = entry.item
                                },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddMovie,
            containerColor = CinemaAccent,
            contentColor = CinemaText,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add a movie")
        }
    }

    ratingItem?.let { item ->
        RatingSheet(
            title = ratingTitle,
            initialRating = item.rating ?: 0,
            initialNote = item.note.orEmpty(),
            onDismiss = { ratingItem = null },
            onSave = { rating, note ->
                vm.saveRating(item, rating, note)
                ratingItem = null
            },
        )
    }

    detailMovieId?.let { id ->
        MovieDetailSheet(movieId = id, onDismiss = { detailMovieId = null })
    }
}

@Composable
private fun ShimmerRow() {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CinemaCard)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShimmerBox(Modifier.size(width = 64.dp, height = 96.dp), RoundedCornerShape(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(Modifier.fillMaxWidth(0.7f).height(18.dp))
            ShimmerBox(Modifier.fillMaxWidth(0.35f).height(14.dp))
        }
    }
}

@Composable
private fun WatchlistRow(
    entry: WatchlistEntry,
    onClick: () -> Unit,
    onTick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val movie = entry.movie
    val item = entry.item
    var ticking by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(ticking) {
        if (ticking) {
            delay(260) // let the check-mark pop play before the row moves
            onTick()
        }
    }

    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CinemaCard)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(width = 64.dp, height = 96.dp)) {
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
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (movie == null) {
                ShimmerBox(Modifier.fillMaxWidth(0.7f).height(18.dp))
                ShimmerBox(Modifier.fillMaxWidth(0.3f).height(14.dp))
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
            if (item.suggestedByName != null) {
                Text(
                    text = "Suggested by @${item.suggestedByName}",
                    color = CinemaGold,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            if (item.status == WatchStatus.WATCHED) {
                StarRatingDisplay(rating = item.rating, starSize = 16.dp)
                item.note?.takeIf { it.isNotBlank() }?.let { note ->
                    Text(
                        text = note,
                        color = CinemaTextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (item.status == WatchStatus.TO_WATCH) {
            TickingCheckbox(
                checked = ticking,
                onToggle = { if (!ticking) ticking = true },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RatingSheet(
    title: String,
    initialRating: Int,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (Int?, String?) -> Unit,
) {
    var rating by remember { mutableIntStateOf(initialRating) }
    var note by remember { mutableStateOf(initialNote) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CinemaCard,
        contentColor = CinemaText,
        dragHandle = { BottomSheetDefaults.DragHandle(color = CinemaOutline) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                color = CinemaText,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text("How was it?", color = CinemaTextMuted, style = MaterialTheme.typography.bodyMedium)
            StarRatingInput(value = rating, onChange = { rating = it }, starSize = 38.dp)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(280) },
                label = { Text("Short note (optional)") },
                minLines = 2,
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
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = onDismiss) { Text("Skip", color = CinemaTextMuted) }
                PrimaryButton(
                    text = "Save rating",
                    onClick = {
                        onSave(
                            rating.takeIf { it > 0 },
                            note.trim().takeIf { it.isNotEmpty() },
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
