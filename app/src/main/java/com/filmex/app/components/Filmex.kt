package com.filmex.app.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.filmex.app.R

object Cinema {
    val gutter = 16.dp
    val gap = 10.dp
    val corner = RoundedCornerShape(16.dp)
    const val motion = 180
    val gold = Color(0xFFF59E0B)
    val success = Color(0xFF22C55E)
}

@Composable
fun FilmexButton(label: String, action: () -> Unit) {
    Button(onClick = action, shape = Cinema.corner) { Text(label) }
}

@Composable
fun FilmexSectionHeader(title: String) {
    Text(title, Modifier.padding(Cinema.gutter), style = MaterialTheme.typography.titleLarge)
}

@Composable
fun FilmexRatingBadge(score: Double) {
    if (score > 0 && score <= 10) Surface(color = Color.Black.copy(alpha = .84f), shape = Cinema.corner) {
        Text("IMDb $score", Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = Cinema.gold, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun FilmexEmptyState(label: String = stringResource(R.string.nothing_here), error: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(Cinema.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(if (error) R.drawable.offline else R.drawable.empty_reel), null, Modifier.size(88.dp))
        Text(label, Modifier.padding(Cinema.gutter))
    }
}

@Composable
fun FilmexErrorState(retry: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        FilmexEmptyState(stringResource(R.string.network_issue), true)
        FilmexButton(stringResource(R.string.retry_action), retry)
    }
}
