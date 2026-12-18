package com.movietracker.app.ui.movie

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movietracker.app.data.model.WatchStatus
import com.movietracker.app.ui.auth.PrimaryButton
import com.movietracker.app.ui.components.Avatar
import com.movietracker.app.ui.components.PosterImage
import com.movietracker.app.ui.components.ShimmerBox
import com.movietracker.app.ui.components.StarRatingInput
import com.movietracker.app.ui.components.TickingCheckbox
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaCard
import com.movietracker.app.ui.theme.CinemaGold
import com.movietracker.app.ui.theme.CinemaOutline
import com.movietracker.app.ui.theme.CinemaSurfaceVariant
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextMuted
import com.movietracker.app.ui.theme.CinemaWarning
import kotlin.math.roundToInt

private fun posterUrl(path: String?, size: String = "w500"): String? =
    path?.let { "https://image.tmdb.org/t/p/$size$it" }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailSheet(
    movieId: Int,
    onDismiss: () -> Unit,
    vm: MovieDetailViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(movieId) { vm.load(movieId) }
    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CinemaCard,
        contentColor = CinemaText,
        dragHandle = { BottomSheetDefaults.DragHandle(color = CinemaOutline) },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.loading) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ShimmerBox(Modifier.size(width = 112.dp, height = 168.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ShimmerBox(Modifier.fillMaxWidth().height(22.dp))
                        ShimmerBox(Modifier.fillMaxWidth(0.5f).height(16.dp))
                        ShimmerBox(Modifier.fillMaxWidth().height(64.dp))
                    }
                }
            } else {
                val detail = state.detail
                if (detail == null) {
                    Text(
                        state.error ?: "Couldn't load movie details.",
                        color = CinemaWarning,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        PosterImage(
                            url = posterUrl(detail.posterPath),
                            contentDescription = detail.title,
                            modifier = Modifier.size(width = 112.dp, height = 168.dp),
                        )
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = detail.title ?: "Untitled",
                                color = CinemaText,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            val meta = buildString {
                                if (detail.year.isNotBlank()) append(detail.year)
                                val runtime = detail.runtime ?: 0
                                if (runtime > 0) {
                                    if (isNotEmpty()) append(" · ")
                                    val h = runtime / 60
                                    val m = runtime % 60
                                    append(if (h > 0) "${h}h ${m}m" else "${m}m")
                                }
                            }
                            if (meta.isNotBlank()) {
                                Text(meta, color = CinemaTextMuted, style = MaterialTheme.typography.bodyMedium)
                            }
                            state.myItem?.suggestedByName?.let { name ->
                                Text(
                                    "Suggested by @$name",
                                    color = CinemaGold,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }

                    val overview = detail.overview?.trim().orEmpty()
                    if (overview.isNotEmpty()) {
                        Text(
                            text = overview,
                            color = CinemaTextMuted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    val cast = detail.credits?.cast?.take(6).orEmpty()
                    if (cast.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Cast", color = CinemaText, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = cast.joinToString(" · ") { it.name },
                                color = CinemaTextMuted,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val item = state.myItem
                    when {
                        item == null -> {
                            PrimaryButton(
                                text = "Add to watchlist",
                                onClick = { vm.addToWatchlist(movieId) },
                                loading = state.busy,
                            )
                        }

                        item.status == WatchStatus.TO_WATCH -> {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TickingCheckbox(checked = false, onToggle = { vm.markWatched(movieId) })
                                Text("Mark as watched", color = CinemaText, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { vm.remove(movieId) }) {
                                    Text("Remove", color = CinemaWarning)
                                }
                            }
                        }

                        else -> {
                            var rating by remember(item.rating) { mutableIntStateOf(item.rating ?: 0) }
                            var note by remember(item.note) { mutableStateOf(item.note.orEmpty()) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Your rating", color = CinemaText, style = MaterialTheme.typography.labelLarge)
                                StarRatingInput(value = rating, onChange = { rating = it })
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
                                    PrimaryButton(
                                        text = "Save rating",
                                        onClick = {
                                            vm.updateRating(
                                                tmdbId = movieId,
                                                rating = rating.takeIf { it > 0 },
                                                note = note.trim().takeIf { it.isNotEmpty() },
                                            )
                                        },
                                        loading = state.busy,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { vm.remove(movieId) }) {
                                        Text("Remove", color = CinemaWarning)
                                    }
                                }
                            }
                        }
                    }

                    // Suggest to a friend
                    Text("Suggest to a friend", color = CinemaText, style = MaterialTheme.typography.labelLarge)
                    LaunchedEffect(Unit) { vm.loadFriends() }
                    when {
                        state.friendsLoading -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ShimmerBox(Modifier.size(56.dp))
                                ShimmerBox(Modifier.size(56.dp))
                                ShimmerBox(Modifier.size(56.dp))
                            }
                        }

                        state.friends.isEmpty() -> {
                            Text(
                                "Follow people first — their profiles show up here to suggest movies to.",
                                color = CinemaTextMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }

                        else -> {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                state.friends.forEach { friend ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(64.dp)
                                            .clickable { vm.suggestTo(friend, movieId) },
                                    ) {
                                        Avatar(friend.photoUrl, friend.username, size = 48.dp)
                                        Text(
                                            text = "@${friend.username}",
                                            color = CinemaTextMuted,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 4.dp),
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
}
