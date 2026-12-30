package com.filmex.app.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.filmex.app.components.Cinema
import com.filmex.app.ui.theme.LocalMotion
import com.filmex.app.utils.DeviceUtils

// One clock for the visible placeholders. Read it only in the draw phase.
@Composable
internal fun loadingSweep(): State<Float>? {
    if (!LocalMotion.current) return null
    return rememberInfiniteTransition(label = "posters").animateFloat(1.1f, -.8f,
        infiniteRepeatable(tween(1450, easing = LinearEasing)), label = "sweep")
}

@Composable
internal fun PosterLoadingGrid(message: Int) {
    val label = stringResource(message)
    val phase = loadingSweep()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (DeviceUtils.isTv(LocalContext.current)) 170.dp else 136.dp),
        modifier = Modifier.fillMaxSize().semantics { contentDescription = label },
        contentPadding = PaddingValues(16.dp), userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(12) { PosterPlaceholder(phase, Modifier.fillMaxWidth()) }
    }
}

@Composable
internal fun PosterPlaceholder(phase: State<Float>?, modifier: Modifier) {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val glint = MaterialTheme.colorScheme.onSurface.copy(alpha = .085f)
    val fill = Modifier.drawWithCache {
        val width = size.width * .7f
        val brush = Brush.linearGradient(listOf(Color.Transparent, glint, Color.Transparent),
            Offset.Zero, Offset(width, size.height * .12f))
        onDrawBehind {
            drawRect(base)
            if (phase != null) translate(left = phase.value * size.width) {
                drawRect(brush, size = Size(width, size.height))
            }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3).clip(Cinema.corner).then(fill))
        Box(Modifier.fillMaxWidth(.82f).height(13.dp).clip(CircleShape).then(fill))
        Box(Modifier.fillMaxWidth(.45f).height(9.dp).clip(CircleShape).then(fill))
        Spacer(Modifier.height(16.dp))
    }
}
