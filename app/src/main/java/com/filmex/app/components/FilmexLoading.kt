package com.filmex.app.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.filmex.app.R

@Composable
fun FilmexLoading(size: Dp = 40.dp, message: String? = null) {
    val breath = if (com.filmex.app.ui.theme.LocalMotion.current) rememberInfiniteTransition(label = "Filmex").animateFloat(
        .90f, 1f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "breath"
    ) else null
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        coil.compose.AsyncImage(com.filmex.app.R.drawable.filmex_symbol, null, Modifier.size(size).graphicsLayer {
            val amount = breath?.value ?: 1f
            scaleX = amount
            scaleY = amount
            alpha = (amount - .65f) / .35f
        })
        if (message != null) Text(message, Modifier.padding(top = 8.dp))
    }
}
