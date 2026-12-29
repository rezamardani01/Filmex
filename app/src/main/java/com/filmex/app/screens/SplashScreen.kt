package com.filmex.app.screens
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.filmex.app.R
import com.filmex.app.components.FilmexLoading

@Composable
fun SplashScreen(onTimeout: () -> Unit) {
    val intro = remember { androidx.compose.animation.core.Animatable(0f) }
    val finish by rememberUpdatedState(onTimeout)
    val motion = com.filmex.app.ui.theme.LocalMotion.current
    LaunchedEffect(motion) {
        if (motion) intro.animateTo(1f, androidx.compose.animation.core.tween(com.filmex.app.components.Cinema.intro))
        finish()
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.radialGradient(
        listOf(Color(0xFF39151C), Color(0xFF100D13), Color(0xFF0B0B0F))
    ))) {
        Scene(21, Modifier.matchParentSize().background(Color.Black).then(Modifier.alpha(.16f)))
        val compact = maxHeight < 420.dp
        val edge = if (compact) 62.dp else 98.dp
        Box(Modifier.align(Alignment.Center)) { coil.compose.AsyncImage(com.filmex.app.R.drawable.filmex_symbol, null, Modifier.size(edge).graphicsLayer { scaleX = .85f + intro.value * .15f; scaleY = scaleX }) }
        Column(Modifier.fillMaxWidth().padding(top = maxHeight / 2 + edge / 2 + 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.wordmark), color = Color.White,
                style = MaterialTheme.typography.headlineMedium, fontSize = if (compact) 21.sp else 28.sp)
            Text(stringResource(R.string.launch_slogan), color = Color(0xFFE2DDE0),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
