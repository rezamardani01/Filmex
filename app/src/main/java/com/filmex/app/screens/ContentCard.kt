package com.filmex.app.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.filmex.app.R
import com.filmex.app.components.*
import com.filmex.app.utils.StorageUtils

import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.filmex.app.data.model.*
import com.filmex.app.utils.LanguageUtils.digits
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import coil.request.ImageRequest

val LocalSaved = staticCompositionLocalOf<Set<Pair<String, Int>>> { emptySet() }

@Composable
fun FilmexContentCard(movie: Movie, compact: Boolean = false, onClick: () -> Unit) {
    val series = movie.type == "serie" || movie.type == "series"
    val saved = ((if (series) "series" else "movie") to movie.id) in LocalSaved.current
    val context = LocalContext.current
    val poster = remember(movie.image, compact, context) {
        ImageRequest.Builder(context).data(movie.image).crossfade(if (compact) 0 else Cinema.motion).build()
    }
    Column(Modifier.fillMaxWidth().cinemaTap(onClick)) {
        Box(Modifier.clip(Cinema.corner)) {
            AsyncImage(poster, null, Modifier.fillMaxWidth().aspectRatio(2f / 3),
                error = painterResource(R.drawable.poster_stub), contentScale = ContentScale.Crop)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .85f)))))
            Box(Modifier.padding(6.dp)) { FilmexRatingBadge(movie.imdb) }
            if (saved) Icon(Icons.Default.Favorite, stringResource(R.string.ui_favorite),
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp), tint = Color(0xFFFF5656))
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(if (series) R.string.kind_series else R.string.kind_movie),
                    style = MaterialTheme.typography.labelSmall, color = Color.White)
                if (movie.year > 0) Text(digits(movie.year.toString()), color = Color.White,
                    style = MaterialTheme.typography.labelSmall)
            }
        }
        Column(Modifier.padding(vertical = 6.dp)) {
            Text(movie.title, maxLines = 2, minLines = if (compact) 2 else 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            val info = remember(movie, compact) {
                (movie.genres.take(if (compact) 1 else 2).map { it.title } +
                    listOfNotNull(movie.sources.firstOrNull()?.quality)).filter { it.isNotBlank() }.joinToString(" • ")
            }
            Text(info, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
