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

@Composable
fun SplashScreen(onTimeout: () -> Unit, backgroundColor: Color) {
    val context = LocalContext.current
    val returning = remember { StorageUtils.isWelcomeCompleted(context) }
    if (returning) {
        LaunchedEffect(Unit) { onTimeout() }
        return
    }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val captions = listOf(R.string.slogan, R.string.discover, R.string.save_watch)
    val finish = {
        StorageUtils.saveWelcomeCompleted(context)
        onTimeout()
    }
    Column(Modifier.fillMaxSize().background(backgroundColor).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().heightIn(max = 300.dp).aspectRatio(2f)) {
            Image(painterResource(R.drawable.theater), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, backgroundColor))))
            Image(painterResource(R.drawable.splash_logo), null, Modifier.size(112.dp).align(Alignment.Center))
        }
        Text(stringResource(R.string.wordmark), style = MaterialTheme.typography.headlineMedium)
        Crossfade(page, label = "welcome") {
            Text(stringResource(captions[it]), Modifier.padding(24.dp))
        }
        FilmexButton(stringResource(if (page == captions.lastIndex) R.string.browse else R.string.next_slide)) {
            if (page == captions.lastIndex) finish() else page++
        }
        TextButton(onClick = finish) { Text(stringResource(R.string.skip_slide)) }
    }
}
