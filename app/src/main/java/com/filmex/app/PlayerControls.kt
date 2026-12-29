package com.filmex.app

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
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import kotlinx.coroutines.*
import android.app.Activity
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.roundToInt

@Composable
fun GestureSurface(enabled: Boolean, gestures: Boolean, controls: Boolean, tap: () -> Unit,
                   seekRange: () -> Pair<Long, Long>?, seek: (Long) -> Unit, doubleTap: (Boolean) -> Unit) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(android.content.Context.AUDIO_SERVICE) as AudioManager }
    val window = (context as Activity).window
    var value by remember { mutableFloatStateOf(0f) }
    var volume by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    val onTap by rememberUpdatedState(tap)
    val onDouble by rememberUpdatedState(doubleTap)
    val showing by rememberUpdatedState(controls)
    val range by rememberUpdatedState(seekRange)
    val commit by rememberUpdatedState(seek)
    var preview by remember(enabled, gestures) { mutableStateOf<Long?>(null) }
    LaunchedEffect(dragging, visible) {
        if (!dragging && visible) { delay(950); visible = false }
    }
    if (!enabled) return
    Box(Modifier.fillMaxSize()
        .pointerInput(Unit) {
            detectTapGestures(onTap = { onTap() }, onDoubleTap = { onDouble(it.x > size.width / 2f) })
        }
        .pointerInput(gestures) {
            if (!gestures) return@pointerInput
            var start = 0L
            var duration = 0L
            var dx = 0f
            detectHorizontalDragGestures(
                onDragStart = { point ->
                    if (!showing || point.y in 68.dp.toPx()..(size.height - 114.dp.toPx())) {
                        range()?.let { (position, length) ->
                            start = position
                            duration = length
                            dx = 0f
                            preview = start
                        }
                    }
                },
                onDragEnd = {
                    val target = preview
                    preview = null
                    if (target != null && target != start) commit(target)
                },
                onDragCancel = { preview = null }
            ) { change, distance ->
                if (preview != null) {
                    change.consume()
                    dx += distance
                    preview = swipePosition(start, duration, dx / size.width.coerceAtLeast(1))
                }
            }
        }
        .pointerInput(gestures) {
            val stream = AudioManager.STREAM_MUSIC
            var accept = false
            var raw = 0f
            val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
            detectVerticalDragGestures(
                onDragStart = { point ->
                    volume = point.x > size.width / 2f
                    accept = gestures && (!showing || point.y in 68.dp.toPx()..(size.height - 114.dp.toPx())) &&
                        (!volume || !audio.isVolumeFixed)
                    if (accept) {
                        raw = if (volume) audio.getStreamVolume(stream).toFloat() / max
                        else window.attributes.screenBrightness.takeIf { it >= 0f }
                            ?: (Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f)
                        value = raw
                        dragging = true
                        visible = true
                    }
                },
                onDragEnd = { dragging = false },
                onDragCancel = { dragging = false }
            ) { change, distance ->
                if (accept) {
                    change.consume()
                    raw = (raw - distance / (size.height * .55f)).coerceIn(0f, 1f)
                    if (volume) {
                        val target = (raw * max).roundToInt()
                        if (audio.getStreamVolume(stream) != target) {
                            try { audio.setStreamVolume(stream, target, 0) } catch (_: SecurityException) { accept = false }
                        }
                        value = audio.getStreamVolume(stream).toFloat() / max
                    } else {
                        value = raw.coerceAtLeast(.02f)
                        window.attributes = window.attributes.apply { screenBrightness = value }
                    }
                }
            }
        }) {
        preview?.let { target ->
            Text(digits(formatTime(target)), Modifier.align(Alignment.Center)
                .background(Color.Black.copy(.82f), Cinema.corner).padding(16.dp),
                color = Color.White, style = MaterialTheme.typography.titleLarge)
        }
        AnimatedVisibility(visible, Modifier.align(if (volume) androidx.compose.ui.AbsoluteAlignment.CenterRight else androidx.compose.ui.AbsoluteAlignment.CenterLeft)
            .padding(horizontal = 38.dp), enter = fadeIn(), exit = fadeOut()) {
            val fill by animateFloatAsState(value, tween(120), label = "level")
            Column(Modifier.background(Color.Black.copy(.82f), Cinema.corner).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(if (volume) Icons.Default.VolumeUp else Icons.Default.Brightness6,
                    stringResource(if (volume) R.string.volume else R.string.brightness), tint = Color.White)
                Box(Modifier.padding(vertical = 8.dp).size(5.dp, 92.dp).clip(Cinema.corner).background(Color.DarkGray)) {
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(fill)
                        .background(MaterialTheme.colorScheme.primary))
                }
                Text(stringResource(R.string.gesture_value, digits((value * 100).roundToInt().toString())),
                    color = Color.White, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Timeline(position: Long, duration: Long, buffered: Long, seeking: Boolean,
    preview: (Long) -> Unit, commit: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val total = duration.coerceAtLeast(1L)
        val fraction = (position.toFloat() / total).coerceIn(0f, 1f)
        val buffer = (buffered.toFloat() / total).coerceIn(0f, 1f)
        val tint = MaterialTheme.colorScheme.primary
        Box(Modifier.fillMaxWidth()) {
            val latestPreview by rememberUpdatedState(preview)
            val latestCommit by rememberUpdatedState(commit)
            Slider(value = fraction, enabled = duration > 0,
                onValueChange = { preview((it * total).toLong()) }, onValueChangeFinished = commit,
                thumb = { Box(Modifier.size(16.dp).background(tint, Cinema.corner)) },
                track = {
                    Canvas(Modifier.fillMaxWidth().height(6.dp)) {
                        fun line(end: Float, color: Color) {
                            drawLine(color, Offset(0f, center.y), Offset(end * size.width, center.y), size.height, StrokeCap.Round)
                        }
                        line(1f, Color.White.copy(.22f))
                        line(buffer, Color.LightGray)
                        line(fraction, tint)
                    }
                })
            if (duration > 0) Box(Modifier.matchParentSize().pointerInput(duration) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val inset = 8.dp.toPx()
                    fun update(x: Float) {
                        latestPreview(seekPosition(x, size.width, inset, duration))
                    }
                    down.consume()
                    update(down.position.x)
                    try {
                        do {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            update(change.position.x)
                            change.consume()
                        } while (change.pressed)
                    } finally {
                        latestCommit()
                    }
                }
            })
            if (duration > 0) Text(if (seeking) formatTime(position)
                else stringResource(R.string.remaining, formatTime((duration - position).coerceAtLeast(0))),
                Modifier.align(Alignment.TopCenter), style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

internal fun swipePosition(start: Long, duration: Long, fraction: Float): Long {
    val span = duration.coerceAtMost(120_000L)
    return (start + (span * fraction).toLong()).coerceIn(0L, duration)
}
