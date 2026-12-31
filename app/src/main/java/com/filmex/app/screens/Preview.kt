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

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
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
    val player = remember(url) { ExoPlayer.Builder(context).setMediaSourceFactory(com.filmex.app.filmexMediaSource(context)).build() }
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
    if (error) Text(stringResource(R.string.preview_error), Modifier.padding(14.dp)) else AndroidView(
        factory = { PlayerView(it).apply { setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS) } },
        update = { it.player = player }, onRelease = { it.player = null },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.large))
}
