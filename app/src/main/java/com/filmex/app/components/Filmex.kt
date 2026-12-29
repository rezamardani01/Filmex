package com.filmex.app.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.filmex.app.R

object Cinema {
    val gutter = 14.dp
    val poster = 130.dp
    val tvPoster = 176.dp
    val icon = 22.dp
    val gap = 9.dp
    val corner = RoundedCornerShape(16.dp)
    const val press = 110
    const val motion = 150
    const val tab = 190
    const val enter = 230
    const val exit = 200
    const val intro = 620
    val gold = Color(0xFFF59E0B)
    val success = Color(0xFF22C55E)
}

@Composable
fun FilmexButton(label: String, action: () -> Unit) {
    Button(onClick = action, shape = Cinema.corner) { Text(label) }
}

@Composable
fun FilmexSectionHeader(title: String) {
    Row(Modifier.padding(horizontal = Cinema.gutter, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(Modifier.width(3.dp).height(18.dp), color = MaterialTheme.colorScheme.primary, shape = Cinema.corner) {}
        Text(title, Modifier.padding(start = 9.dp), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun FilmexRatingBadge(score: Double) {
    if (score > 0 && score <= 10) Surface(color = Color.Black.copy(alpha = .84f), shape = Cinema.corner) {
        Row(Modifier.padding(horizontal = 7.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, null, Modifier.size(13.dp), tint = Cinema.gold)
            Spacer(Modifier.width(3.dp))
            Text(stringResource(R.string.imdb_badge, score.toString()), color = Color.White,
                style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun FilmexEmptyState(label: String = stringResource(R.string.nothing_here), error: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(Cinema.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(if (error) R.drawable.offline else R.drawable.empty_reel), null, Modifier.size(88.dp))
        Text(label, Modifier.padding(8.dp), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(if (error) R.string.error_hint else R.string.empty_hint),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FilmexErrorState(retry: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val network = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val connected = network.getNetworkCapabilities(network.activeNetwork)
            ?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        FilmexEmptyState(stringResource(if (connected) R.string.network_issue else R.string.no_internet), true)
        FilmexButton(stringResource(R.string.retry_action), retry)
    }
}

@Composable
fun FilmexIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick) { Icon(icon, label) }
}

@Composable
fun FilmexTopBar(onSearch: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Cinema.gutter), verticalAlignment = Alignment.CenterVertically) {
        coil.compose.AsyncImage(com.filmex.app.R.drawable.filmex_symbol, null, Modifier.size(52.dp))
        Text(stringResource(R.string.app_name), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        FilmexIconButton(Icons.Default.Search, stringResource(R.string.search), onSearch)
    }
}

@Composable
fun FilmexFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val tint = androidx.compose.animation.animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, label = "filter")
    Surface(onClick = onClick, color = tint.value, shape = Cinema.corner) {
        Text(label, Modifier.padding(horizontal = 13.dp, vertical = 9.dp), style = MaterialTheme.typography.labelLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilmexBottomSheet(title: String, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = dismiss, shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), containerColor = MaterialTheme.colorScheme.surface) {
        FilmexSectionHeader(title)
        Column(Modifier.fillMaxWidth().padding(horizontal = Cinema.gutter).navigationBarsPadding(), content = content)
    }
}

@Composable
fun FilmexDialog(title: String, body: String, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(
        shape = Cinema.corner, containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = dismiss, title = { Text(title) }, text = { Text(body) },
        confirmButton = { FilmexButton(stringResource(R.string.ui_remove), confirm) },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.ui_cancel)) } }
    )
}
