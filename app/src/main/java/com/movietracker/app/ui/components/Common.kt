package com.movietracker.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaCard
import com.movietracker.app.ui.theme.CinemaGold
import com.movietracker.app.ui.theme.CinemaSurfaceVariant
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextFaint
import com.movietracker.app.ui.theme.CinemaTextMuted
import kotlinx.coroutines.delay

/** Animated shimmer placeholder used while posters / lists load. */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier, shape: RoundedCornerShape? = null) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerX",
    )
    val brush = Brush.linearGradient(
        colors = listOf(CinemaSurfaceVariant, CinemaCard, CinemaSurfaceVariant),
        start = Offset(x, 0f),
        end = Offset(x + 350f, 350f),
    )
    val base = if (shape != null) modifier.clip(shape) else modifier
    Box(base.background(brush))
}

@Composable
fun PosterImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier
            .clip(shape)
            .background(CinemaSurfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = CinemaTextFaint,
                modifier = Modifier.size(40.dp),
            )
        } else {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                loading = { ShimmerBox(Modifier.fillMaxSize()) },
                error = {
                    Box(Modifier.fillMaxSize().background(CinemaSurfaceVariant), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, tint = CinemaTextFaint, modifier = Modifier.size(32.dp))
                    }
                },
            )
        }
    }
}

@Composable
fun Avatar(photoUrl: String?, username: String, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(CinemaSurfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = username.take(1).uppercase().ifBlank { "?" },
                color = CinemaAccent,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** Read-only star row (e.g. watched list rows). */
@Composable
fun StarRatingDisplay(rating: Int?, starSize: Dp = 16.dp, modifier: Modifier = Modifier) {
    if (rating == null || rating <= 0) return
    Row(modifier) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= rating) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                contentDescription = null,
                tint = if (i <= rating) CinemaGold else CinemaTextFaint,
                modifier = Modifier.size(starSize),
            )
        }
    }
}

/** Interactive 1–5 star input; stars fill one after another when the value changes. */
@Composable
fun StarRatingInput(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    starSize: Dp = 34.dp,
) {
    var displayed by remember { mutableIntStateOf(value) }
    LaunchedEffect(value) {
        if (value > displayed) {
            while (displayed < value) {
                delay(70)
                displayed += 1
            }
        } else {
            displayed = value
        }
    }
    Row(modifier) {
        for (i in 1..5) {
            val filled = i <= displayed
            val scale by animateFloatAsState(if (filled) 1f else 0.86f, tween(220), label = "starScale")
            IconButton(onClick = { onChange(i) }, modifier = Modifier.size(starSize + 10.dp)) {
                Icon(
                    imageVector = if (filled) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Rate $i stars",
                    tint = if (filled) CinemaGold else CinemaTextFaint,
                    modifier = Modifier
                        .size(starSize)
                        .graphicsLayer { scaleX = scale; scaleY = scale },
                )
            }
        }
    }
}

/** Checkbox that pops a check mark when ticked. */
@Composable
fun TickingCheckbox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(checked) {
        if (checked) {
            scale.snapTo(0.7f)
            scale.animateTo(1.2f, tween(140))
            scale.animateTo(1f, tween(120))
        } else {
            scale.snapTo(1f)
        }
    }
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .clip(CircleShape)
                .background(if (checked) CinemaAccent else Color.Transparent)
                .border(1.5.dp, if (checked) CinemaAccent else CinemaTextMuted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = checked,
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.4f, animationSpec = tween(200)),
                exit = fadeOut(tween(100)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Watched",
                    tint = CinemaText,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** Poster / card wrapper with a soft press scale + accent glow. */
@Composable
fun PressableCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(200), label = "pressScale")
    val elevation by animateDpAsState(if (pressed) 14.dp else 2.dp, tween(200), label = "pressElevation")
    val glow by animateFloatAsState(if (pressed) 0.9f else 0f, tween(200), label = "pressGlow")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(elevation, shape, clip = false)
            .clip(shape)
            .border(1.dp, CinemaAccent.copy(alpha = glow), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        content = content,
    )
}

/** Small centered empty / status message with a movie icon. */
@Composable
fun EmptyState(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.Movie,
            contentDescription = null,
            tint = CinemaTextFaint,
            modifier = Modifier.size(52.dp),
        )
        Text(
            text = title,
            color = CinemaText,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = CinemaTextMuted,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Poster tile used in profile grids. */
@Composable
fun PosterTile(
    posterUrl: String?,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PressableCard(modifier = modifier, onClick = onClick) {
        PosterImage(
            url = posterUrl,
            contentDescription = title,
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 12.dp,
        )
    }
}
