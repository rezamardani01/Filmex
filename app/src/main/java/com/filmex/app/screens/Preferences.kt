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

import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.filmex.app.data.model.*
import com.filmex.app.utils.LanguageUtils.digits
import coil.imageLoader
import kotlinx.coroutines.*

@Composable
fun Preferences(reset: Int, page: Int) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("experience", 0) }
    var selected by rememberSaveable { mutableIntStateOf(if (page <= 2) R.string.profile_display else R.string.storage_management) }
    var revision by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var bytes by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(revision) {
        bytes = withContext(Dispatchers.IO) {
            (context.imageLoader.memoryCache?.size?.toLong() ?: 0L) + (context.imageLoader.diskCache?.size ?: 0L)
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        listOf(if (page <= 2) R.string.profile_display else R.string.storage_management).forEach { section ->
            TextButton(onClick = { selected = if (selected == section) 0 else section },
                modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(section), Modifier.weight(1f), textAlign = TextAlign.Start)
                Text(if (selected == section) "−" else "+", fontSize = 18.sp)
            }
            AnimatedVisibility(visible = selected == section) {
                Column(Modifier.padding(horizontal = 8.dp)) {
                    if (section == R.string.profile_display) {
                        listOf("motion" to R.string.motion_pref, "reuse_quality" to R.string.reuse_quality,
                            "gestures" to R.string.gestures, "autoplay" to R.string.autoplay,
                            "continue" to R.string.continue_enabled, "haptic" to R.string.haptic,
                        "pip_auto" to R.string.pip_auto).filter { (key, _) ->
                            (key != "pip_auto" || com.filmex.app.supportsFloating(context)) && ((key in listOf("motion", "haptic")) == (page == 1)) }.forEach { (key, title) ->
                            var enabled by remember(reset, key) { mutableStateOf(prefs.getBoolean(key, key !in listOf("autoplay", "pip_auto"))) }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = enabled, onCheckedChange = {
                                    enabled = it
                                    prefs.edit().putBoolean(key, it).apply()
                                })
                            }
                        }
                        if (page == 1) {
                        var size by remember(reset) { mutableFloatStateOf(prefs.getFloat("font_scale", 1f)) }
                        Text(stringResource(R.string.interface_size) + " • " + digits("${(size * 100).toInt()}٪"))
                        Slider(size, { size = it }, valueRange = .9f..1.3f, steps = 3,
                            onValueChangeFinished = { prefs.edit().putFloat("font_scale", size).apply() })
                        } else {
                        var speed by remember(reset) { mutableFloatStateOf(prefs.getFloat("speed", 1f)) }
                        Text(stringResource(R.string.default_speed) + " • " +
                            stringResource(R.string.speed_value, digits(speed.toString())))
                        Slider(speed, { speed = it }, valueRange = .5f..2f, steps = 5,
                            onValueChangeFinished = { prefs.edit().putFloat("speed", speed).apply() })
                        }
                    } else {
                        if (page == 4 && bytes >= 0) Text(stringResource(R.string.cache_label,
                            android.text.format.Formatter.formatShortFileSize(context, bytes)))
                        listOf(R.string.clear_images, R.string.clear_queries, R.string.clear_positions).filter { (it == R.string.clear_positions) == (page == 5) }.forEach { title ->
                            var confirm by remember { mutableStateOf(false) }
                            TextButton(onClick = { confirm = true }) { Text(stringResource(title)) }
                            if (confirm) FilmexDialog(stringResource(title), stringResource(R.string.confirm_clear),
                                dismiss = { confirm = false }) {
                                confirm = false
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        when (title) {
                                            R.string.clear_images -> {
                                                context.imageLoader.memoryCache?.clear()
                                                context.imageLoader.diskCache?.clear()
                                            }
                                            R.string.clear_queries -> context.getSharedPreferences("search_history", 0).edit().clear().apply()
                                            else -> com.filmex.app.History.clear(context)
                                        }
                                    }
                                    revision++
                                    android.widget.Toast.makeText(context, R.string.done_clear, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
