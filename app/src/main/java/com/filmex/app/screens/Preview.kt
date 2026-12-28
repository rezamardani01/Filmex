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

@Composable
fun Story(text: String) {
    if (text.isBlank() || text == "null") return
    Surface(Modifier.fillMaxWidth().padding(12.dp), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.ui_description), color = MaterialTheme.colorScheme.primary)
            ExpandableText(text = text, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun InlinePreview(url: String?) {
    if (url == null) return
    var started by remember(url) { mutableStateOf(false) }
    if (!started) {
        OutlinedButton({ started = true }, Modifier.padding(horizontal = 12.dp)) {
            Text(stringResource(R.string.preview_play))
        }
        return
    }
    val context = LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val player = remember(url) { ExoPlayer.Builder(context).build() }
    var full by remember { mutableStateOf(false) }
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
                factory = { PlayerView(it) }, update = { it.player = player },
                onRelease = { it.player = null },
                modifier = if (full) Modifier.fillMaxWidth().weight(1f)
                    else Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            Row {
                TextButton({ muted = !muted; player.volume = if (muted) 0f else 1f }) {
                    Text(stringResource(if (muted) R.string.preview_sound else R.string.preview_mute))
                }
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
