package com.filmex.app.screens
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*

import android.content.Intent
import android.net.Uri
import android.util.Log
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Brightness1
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filmex.app.BuildConfig
import com.filmex.app.R
import com.filmex.app.data.model.SubtitleSettings
import com.filmex.app.data.model.VideoPlayerSettings
import com.filmex.app.data.model.FontSettings
import com.filmex.app.data.model.FontType
import com.filmex.app.data.model.WatchedEpisode
import com.filmex.app.ui.theme.ThemeMode
import com.filmex.app.ui.theme.ThemeSettings
import com.filmex.app.ui.theme.ThemeManager
import com.filmex.app.ui.theme.colorOptions
import com.filmex.app.utils.StorageUtils
import androidx.compose.foundation.layout.Arrangement.SpaceBetween
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.ui.graphics.toArgb
import androidx.navigation.NavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.net.URL

@Composable
fun SettingsScreen(
    onThemeSettingsChanged: (ThemeSettings) -> Unit = {},
    onFontSettingsChanged: (FontSettings) -> Unit = {}, // Add this parameter
    navController: NavController? = null
) {
    val themeManager = com.filmex.app.ui.theme.rememberThemeManager()
    var themeSettings by remember { mutableStateOf(themeManager.loadThemeSettings()) }
    val context = LocalContext.current
    var subtitleSettings by remember { mutableStateOf(StorageUtils.loadSubtitleSettings(context)) }
    var videoPlayerSettings by remember { mutableStateOf(StorageUtils.loadVideoPlayerSettings(context)) }
    var fontSettings by remember { mutableStateOf(StorageUtils.loadFontSettings(context)) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showClearWatchedEpisodesDialog by remember { mutableStateOf(false) }
    var latestVersionUrl by remember { mutableStateOf("") }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var watchedEpisodesCacheSize by remember { mutableStateOf(0L) }


    val videoCardFocusRequester = remember { FocusRequester() }


    // Load watched episodes cache size when screen is shown
    androidx.compose.runtime.LaunchedEffect(Unit) {
        watchedEpisodesCacheSize = try {
            val file = java.io.File(context.filesDir, "watched_episodes.json")
            if (file.exists()) {
                file.length()
            } else {
                0L
            }
        } catch (e: Exception) {
            Log.e("SettingsScreen", "Error calculating cache size", e)
            0L
        }
    }

    // Update parent when settings change
    fun updateThemeSettings(newSettings: ThemeSettings) {
        themeSettings = newSettings
        onThemeSettingsChanged(newSettings)
        themeManager.saveThemeSettings(newSettings)
    }

    // Update subtitle settings
    fun updateSubtitleSettings(newSettings: SubtitleSettings) {
        subtitleSettings = newSettings
        StorageUtils.saveSubtitleSettings(context, newSettings)
    }

    // Update video player settings
    fun updateVideoPlayerSettings(newSettings: VideoPlayerSettings) {
        videoPlayerSettings = newSettings
        StorageUtils.saveVideoPlayerSettings(context, newSettings)
    }

    // Update font settings
    fun updateFontSettings(newSettings: FontSettings) {
        fontSettings = newSettings
        StorageUtils.saveFontSettings(context, newSettings)
        onFontSettingsChanged(newSettings) // Add this line to notify parent
    }

    // Reset all settings to defaults
    var resetRevision by remember { mutableStateOf(0) }
    fun resetToDefaults() {
        context.getSharedPreferences("experience", 0).edit().clear().apply()
        resetRevision++
        val defaultSettings = ThemeSettings()
        updateThemeSettings(defaultSettings)
        // Reset subtitle settings to default as well
        val defaultSubtitleSettings = SubtitleSettings.getDefaultSettings(context)
        updateSubtitleSettings(defaultSubtitleSettings)
        // Reset video player settings to default as well
        val defaultVideoPlayerSettings = VideoPlayerSettings.DEFAULT
        updateVideoPlayerSettings(defaultVideoPlayerSettings)
        // Reset font settings to default as well
        val defaultFontSettings = FontSettings.DEFAULT
        updateFontSettings(defaultFontSettings)
    }

    // Calculate watched episodes cache size
    fun calculateWatchedEpisodesCacheSize(): Long {
        return try {
            val file = java.io.File(context.filesDir, "watched_episodes.json")
            if (file.exists()) {
                file.length()
            } else {
                0L
            }
        } catch (e: Exception) {
            Log.e("SettingsScreen", "Error calculating cache size", e)
            0L
        }
    }

    // Clear all watched episodes
    fun clearWatchedEpisodes() {
        try {
            StorageUtils.clearAllWatchedEpisodes(context)
            watchedEpisodesCacheSize = 0L
            Toast.makeText(context, context.getString(com.filmex.app.R.string.message_watched_episodes_cache_cleared), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("SettingsScreen", "Error clearing watched episodes", e)
            Toast.makeText(context, context.getString(com.filmex.app.R.string.message_error_clearing_cache), Toast.LENGTH_SHORT).show()
        }
    }

    val updateScope = androidx.compose.runtime.rememberCoroutineScope()
    fun checkForUpdates() {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        updateScope.launch {
            val result = checkRelease()
            isCheckingUpdate = false
            if (result == R.string.release_open || result == R.string.release_unknown) {
                latestVersionUrl = "https://github.com/rezamardani01/Filmex/releases/latest"
                showUpdateDialog = true
            } else Toast.makeText(context, result, Toast.LENGTH_LONG).show()
        }
    }

    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    androidx.activity.compose.BackHandler(enabled = page != 0) { page = 0 }
    val sections = listOf(
        Triple(Icons.Default.Tv, R.string.fx_screen, R.string.fx_display_desc),
        Triple(Icons.Default.PlayArrow, R.string.fx_playback, R.string.fx_play_desc),
        Triple(Icons.Default.Download, R.string.dl_title, R.string.fx_download_desc),
        Triple(Icons.Default.Storage, R.string.fx_space, R.string.fx_cache_desc),
        Triple(Icons.Default.History, R.string.fx_history, R.string.fx_history_desc),
        Triple(Icons.Default.Info, R.string.ui_about, R.string.fx_about_desc)
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        if (page == 0) {
            item("settings-header") {
                Box(Modifier.fillMaxWidth().height(122.dp).clip(RoundedCornerShape(22.dp))) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.theater), null,
                        Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        listOf(Color.Black.copy(.14f), Color.Black.copy(.45f)))))
                    coil.compose.AsyncImage(R.drawable.filmex_symbol, stringResource(R.string.app_name),
                        Modifier.size(78.dp).align(Alignment.Center))
                    Text(stringResource(R.string.settings), Modifier.padding(16.dp), color = Color.White,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { navController?.navigate("favorites") { launchSingleTop = true } },
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                        Icon(Icons.Default.Favorite, stringResource(R.string.favorites),
                            Modifier.size(36.dp).background(Color.Black.copy(.36f), RoundedCornerShape(13.dp))
                                .padding(8.dp), tint = Color.White)
                    }
                }
            }
            items(sections.size) { i ->
                val (symbol, title, note) = sections[i]
                val colors = MaterialTheme.colorScheme
                val first = i % 3 == 0
                val last = i % 3 == 2 || i == sections.lastIndex
                val top = if (first) 20.dp else 0.dp
                val bottom = if (last) 20.dp else 0.dp
                Surface(onClick = {
                    when (i) {
                        2 -> navController?.navigate("downloads") { launchSingleTop = true }
                        5 -> navController?.navigate("about") { launchSingleTop = true }
                        else -> page = i + 1
                    }
                }, modifier = Modifier.fillMaxWidth().padding(top = if (first) 12.dp else 0.dp),
                    shape = RoundedCornerShape(top, top, bottom, bottom), color = colors.surface) {
                    Column {
                        Row(Modifier.fillMaxWidth().heightIn(min = 66.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(symbol, null, Modifier.size(40.dp)
                                .background(colors.primary.copy(.115f), RoundedCornerShape(14.dp)).padding(9.dp),
                                tint = colors.primary)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(note), style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant)
                            }
                            Icon(Icons.Default.KeyboardArrowLeft, null, Modifier.size(19.dp), tint = colors.onSurfaceVariant)
                        }
                        if (!last) androidx.compose.material3.HorizontalDivider(
                            Modifier.padding(start = 66.dp, end = 16.dp), color = colors.onSurface.copy(.08f))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp).height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsAction(Icons.Default.SystemUpdate, R.string.ui_check_for_updates, isCheckingUpdate) {
                        checkForUpdates()
                    }
                    SettingsAction(Icons.Default.Restore, R.string.ui_reset_to_defaults) { showResetDialog = true }
                }
            }
        } else {
            item {
                TextButton(onClick = { page = 0 }) {
                    Text(stringResource(R.string.ui_back))
                }
                Text(stringResource(sections[page - 1].second), style = MaterialTheme.typography.headlineSmall)
            }
            if (page == 1) {
                item {
                    DisplayPanel(R.string.ui_theme_mode, Icons.Default.Brightness6) {
                        listOf(ThemeMode.LIGHT to R.string.ui_light, ThemeMode.DARK to R.string.ui_dark,
                            ThemeMode.SYSTEM to R.string.ui_system_default).forEach { (mode, label) ->
                            DisplayChoice(label, themeSettings.themeMode == mode) {
                                updateThemeSettings(themeSettings.copy(themeMode = mode))
                            }
                        }
                    }
                }
                item {
                    DisplayPanel(R.string.ui_primary_color, Icons.Default.Palette) {
                        val names = stringArrayResource(R.array.accent_names)
                        colorOptions.chunked(4).forEachIndexed { index, colors ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                colors.forEachIndexed { i, color ->
                                    val selected = themeSettings.primaryColor == color
                                    val label = names[index * 4 + i]
                                    Box(Modifier.size(50.dp).clip(CircleShape)
                                        .selectable(selected, role = Role.RadioButton) {
                                            updateThemeSettings(themeSettings.copy(primaryColor = color))
                                        }.semantics { contentDescription = label }
                                        .padding(4.dp).border(if (selected) 2.dp else 0.dp,
                                            if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                        .padding(4.dp).background(color, CircleShape),
                                        contentAlignment = Alignment.Center) {
                                        if (selected) Icon(Icons.Default.Check, null, Modifier.size(20.dp),
                                            tint = if (color.luminance() > .45f) Color.Black else Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    DisplayPanel(R.string.ui_font_settings, Icons.Default.TextFields) {
                        listOf(FontType.DEFAULT to R.string.ui_system_default, FontType.VAZIRMATN to R.string.ui_vazirmatn)
                            .forEach { (font, label) ->
                                DisplayChoice(label, fontSettings.fontType == font) {
                                    updateFontSettings(fontSettings.copy(fontType = font))
                                }
                            }
                    }
                }
            }
            if (page == 2) {
        item {
            var isExpanded by androidx.compose.runtime.saveable.rememberSaveable(page) { mutableStateOf(true) }
            val focusRequester = remember { FocusRequester() }

            AnimatedVisibility(
                visible = true,
                enter = fadeIn(animationSpec = tween(200)) + slideInVertically(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(200)) + slideOutVertically(animationSpec = tween(200))
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .heightIn(min = 60.dp)
                        .fillMaxWidth()
                        .clickable { isExpanded = !isExpanded }
                        .focusable()
                        .focusRequester(videoCardFocusRequester)

                        .onKeyEvent { keyEvent ->
                            when (keyEvent.key) {
                                Key.Enter, Key.Spacebar -> {
                                    isExpanded = !isExpanded
                                    true // Handled
                                }
                                else -> false // Let default handling occur
                            }
                        },
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.TextFields,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_video_player_settings),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .weight(1f)
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                contentDescription = if (isExpanded) androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_collapse) else androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_expand),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.seek_length, com.filmex.app.utils.LanguageUtils.digits(videoPlayerSettings.seekTimeSeconds.toString())),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                Slider(
                                    value = videoPlayerSettings.seekTimeSeconds.toFloat(),
                                    onValueChange = { seconds ->
                                        updateVideoPlayerSettings(videoPlayerSettings.copy(seekTimeSeconds = seconds.toInt()))
                                    },
                                    valueRange = 5f..30f,
                                    steps = 24, // Allow values from 5 to 30 in 1-second increments,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusable()
                                        .onKeyEvent { keyEvent ->
                                            when (keyEvent.key) {
                                                Key.DirectionLeft -> {
                                                    val newValue = (videoPlayerSettings.seekTimeSeconds - 1).coerceIn(5, 30).toFloat()
                                                    updateVideoPlayerSettings(videoPlayerSettings.copy(seekTimeSeconds = newValue.toInt()))
                                                    true // Handled
                                                }
                                                Key.DirectionRight -> {
                                                    val newValue = (videoPlayerSettings.seekTimeSeconds + 1).coerceIn(5, 30).toFloat()
                                                    updateVideoPlayerSettings(videoPlayerSettings.copy(seekTimeSeconds = newValue.toInt()))
                                                    true // Handled
                                                }
                                                else -> false // Let default handling occur
                                            }
                                        }
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // Subtitle Settings Section
                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_subtitle_settings),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )

                                // Text color setting
                                SubtitleColorSetting(
                                    title = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_text_color),
                                    currentColor = Color(subtitleSettings.textColor),
                                    onColorSelected = { color ->
                                        updateSubtitleSettings(subtitleSettings.copy(textColor = color.toArgb()))
                                    },
                                    defaultColor = Color.Yellow
                                )

                                Spacer(modifier = Modifier.height(7.dp))

                                // Border color setting (Background)
                                SubtitleColorSetting(
                                    title = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_background_color),
                                    currentColor = Color(subtitleSettings.borderColor),
                                    onColorSelected = { color ->
                                        updateSubtitleSettings(subtitleSettings.copy(borderColor = color.toArgb()))
                                    },
                                    noColorOption = true,
                                    glassBackgroundOption = true
                                )

                                Spacer(modifier = Modifier.height(7.dp))

                                // Text size setting
                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.text_scale, com.filmex.app.utils.LanguageUtils.digits(subtitleSettings.textSize.toInt().toString())),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                Slider(
                                    value = subtitleSettings.textSize,
                                    onValueChange = { size ->
                                        updateSubtitleSettings(subtitleSettings.copy(textSize = size))
                                    },
                                    valueRange = 10f..50f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusable()
                                        .onKeyEvent { keyEvent ->
                                            when (keyEvent.key) {
                                                Key.DirectionLeft -> {
                                                    val newValue = (subtitleSettings.textSize - 1).coerceIn(10f, 50f)
                                                    updateSubtitleSettings(subtitleSettings.copy(textSize = newValue))
                                                    true // Handled
                                                }
                                                Key.DirectionRight -> {
                                                    val newValue = (subtitleSettings.textSize + 1).coerceIn(10f, 50f)
                                                    updateSubtitleSettings(subtitleSettings.copy(textSize = newValue))
                                                    true // Handled
                                                }
                                                else -> false // Let default handling occur
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }


            }
            if (page == 5) {
        item {
            val focusRequester = remember { FocusRequester() }

            AnimatedVisibility(
                visible = true,
                enter = fadeIn(animationSpec = tween(200)) + slideInVertically(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(200)) + slideOutVertically(animationSpec = tween(200))
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .heightIn(min = 60.dp)
                        .fillMaxWidth()
                        .clickable { showClearWatchedEpisodesDialog = true }
                        .focusable()
                        .focusRequester(remember { FocusRequester() })
                        .onKeyEvent { keyEvent ->
                            when (keyEvent.key) {
                                Key.Enter, Key.Spacebar -> {
                                    showClearWatchedEpisodesDialog = true
                                    true // Handled
                                }
                                else -> false // Let default handling occur
                            }
                        },
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_series_episodes_cache),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .weight(1f)
                            )
                        }

                        Text(
                            text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.cache_bytes, com.filmex.app.utils.LanguageUtils.digits(watchedEpisodesCacheSize.toString())),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_tap_to_clear_all_watched_episode_marks),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }


            }
            item { androidx.compose.runtime.key(page) { Preferences(resetRevision, page) } }
        }
    }

    // Reset confirmation dialog
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_reset_settings))
            },
            text = {
                Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_are_you_sure_you_want_to_reset_all_settings_to_their_default_values))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        resetToDefaults()
                        showResetDialog = false
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_reset))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                }
            }
        )
    }

    // Clear watched episodes confirmation dialog
    if (showClearWatchedEpisodesDialog) {
        AlertDialog(
            onDismissRequest = { showClearWatchedEpisodesDialog = false },
            title = {
                Text(text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_clear_watched_episodes))
            },
            text = {
                Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_are_you_sure_you_want_to_clear_all_watched_episode_marks_this_action_cannot_be_undone))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clearWatchedEpisodes()
                        showClearWatchedEpisodesDialog = false
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_clear_all))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearWatchedEpisodesDialog = false }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_cancel))
                }
            }
        )
    }

    // Update available dialog
    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = {
                Text(text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_update_available))
            },
            text = {
                Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_a_new_version_of_the_app_is_available_would_you_like_to_download_it_now))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(latestVersionUrl))
                        context.startActivity(intent)
                        showUpdateDialog = false
                    }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_download))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUpdateDialog = false }
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_later))
                }
            }
        )
    }
}

@Composable
fun SubtitleColorSetting(
    title: String,
    currentColor: Color,
    onColorSelected: (Color) -> Unit,
    noColorOption: Boolean = false,
    glassBackgroundOption: Boolean = false,
    defaultColor: Color? = null
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Color options
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // No color option (transparent)
                if (noColorOption) {
                    ColorOptionButton(
                        color = Color.Transparent,
                        isSelected = currentColor == Color.Transparent,
                        onClick = { onColorSelected(Color.Transparent) },
                        showBorder = true,
                        label = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_empty)
                    )
                }

                // Glass background option (semi-transparent)
                if (glassBackgroundOption) {
                    ColorOptionButton(
                        color = Color.Black.copy(alpha = 0.5f),
                        isSelected = currentColor == Color.Black.copy(alpha = 0.5f),
                        onClick = { onColorSelected(Color.Black.copy(alpha = 0.5f)) },
                        label = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_glass)
                    )
                }

                // Default color option
                if (defaultColor != null) {
                    ColorOptionButton(
                        color = defaultColor,
                        isSelected = currentColor == defaultColor,
                        onClick = { onColorSelected(defaultColor) }
                    )
                }

                // Standard color options
                listOf(Color.White, Color.Black, Color.Red, Color.Blue, Color.Green).forEach { color ->
                    ColorOptionButton(
                        color = color,
                        isSelected = currentColor == color,
                        onClick = { onColorSelected(color) }
                    )
                }
            }

            // Current color preview
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(currentColor)
                    .then(
                        if (currentColor == Color.Transparent) {
                            Modifier.background(Color.Gray.copy(alpha = 0.3f))
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}

@Composable
fun ColorOptionButton(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    showBorder: Boolean = false,
    label: String? = null
) {
    val focusRequester = remember { FocusRequester() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    if (color == Color.Transparent && showBorder) {
                        color
                    } else {
                        color
                    }
                )
                .then(
                    if (isSelected) {
                        Modifier.background(
                            color = color,
                            shape = RoundedCornerShape(4.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onClick)
                .focusable()
                .focusRequester(focusRequester)
                .onKeyEvent { keyEvent ->
                    when (keyEvent.key) {
                        Key.Enter, Key.Spacebar -> {
                            onClick()
                            true // Handled
                        }
                        else -> false // Let default handling occur
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_selected),
                    tint = if (color == Color.White || color == Color.Yellow) Color.Black else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            } else if (color == Color.Transparent && showBorder) {
                Icon(
                    imageVector = Icons.Default.Brightness1,
                    contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_no_color),
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun RowScope.SettingsAction(icon: ImageVector, label: Int, busy: Boolean = false, action: () -> Unit) {
    Surface(onClick = action, enabled = !busy, modifier = Modifier.weight(1f).fillMaxHeight(),
        shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primary.copy(.075f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(.17f))) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
            if (busy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            else Icon(icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(label), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun DisplayPanel(label: Int, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(top = 14.dp), shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            }
            androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
        }
    }
}

@Composable
private fun DisplayChoice(label: Int, selected: Boolean, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = .10f) else Color.Transparent)
        .selectable(selected, role = Role.RadioButton, onClick = action)
        .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        RadioButton(selected, onClick = null)
    }
}
