package com.filmex.app.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.*
import androidx.lifecycle.*
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.filmex.app.R
import com.filmex.app.components.ExpandableText

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.clickable

@Composable
fun InlinePreview(url: String?, art: String) {
    if (url == null) return
    var started by remember(url) { mutableStateOf(false) }
    Text(stringResource(R.string.fx_trailer), Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        style = MaterialTheme.typography.titleLarge)
    if (!started) {
        Box(Modifier.padding(horizontal = 14.dp).fillMaxWidth().aspectRatio(16f/9)
            .clip(MaterialTheme.shapes.large).background(Color.Black).clickable { started = true },
            contentAlignment = Alignment.Center) {
            coil.compose.AsyncImage(art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.size(58.dp).background(Color.Black.copy(.62f), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, stringResource(R.string.preview_play), Modifier.size(38.dp), tint = Color.White)
            }
        }
        return
    }
    val context = LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val player = remember(url) { ExoPlayer.Builder(context).build() }
    var full by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(1f) }
    var muted by remember { mutableStateOf(false) }
    var error by remember(url) { mutableStateOf(false) }
    DisposableEffect(player) {
        player.addListener(object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) { error = true }
        })
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.play()
        onDispose { player.release() }
    }
    DisposableEffect(owner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) player.pause()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val content: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            if (error) Text(stringResource(R.string.preview_error)) else AndroidView(
                factory = { PlayerView(it).apply { setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS) } }, update = { it.player = player },
                onRelease = { it.player = null },
                modifier = if (full) Modifier.fillMaxWidth().weight(1f)
                    else Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            Row {
                TextButton({ muted = !muted; player.volume = if (muted) 0f else volume }) {
                    Text(stringResource(if (muted) R.string.preview_sound else R.string.preview_mute))
                }
                Slider(volume, { volume = it; muted = false; player.volume = it }, Modifier.weight(1f))
                TextButton({ full = !full }) {
                    Text(stringResource(if (full) R.string.preview_exit else R.string.preview_full))
                }
            }
        }
    }
    if (full) Dialog({ full = false }, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) { content() }
    } else content()
}
