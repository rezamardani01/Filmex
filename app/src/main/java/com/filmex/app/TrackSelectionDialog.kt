package com.filmex.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import java.util.Locale

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun TrackSelectionDialog(tracks: Tracks, trackSelector: DefaultTrackSelector?, onDismiss: () -> Unit) {
    var audio by remember { mutableStateOf(true) }
    val type = if (audio) C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
    val choices = remember(tracks, type) {
        tracks.groups.filter { it.type == type }.flatMap { group ->
            (0 until group.length).map { group to it }
        }
    }
    fun select(group: Tracks.Group?, index: Int = 0) {
        val selector = trackSelector ?: return
        val params = selector.buildUponParameters().setTrackTypeDisabled(type, group == null)
        if (group != null) params.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, index))
        selector.setParameters(params)
        onDismiss()
    }

    val maxHeight = LocalConfiguration.current.screenHeightDp.dp * .80f
    Dialog(onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(Modifier.padding(horizontal = 16.dp).widthIn(max = 420.dp).fillMaxWidth()
                .heightIn(max = maxHeight), shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.ui_track_selection), Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium)
                        IconButton(onDismiss) { Icon(Icons.Default.Close, stringResource(R.string.ui_close)) }
                    }
                    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(R.string.ui_audio_tracks, R.string.ui_subtitles).forEachIndexed { i, label ->
                            val active = audio == (i == 0)
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
                                Box(Modifier.selectable(active, role = Role.Tab) { audio = i == 0 }.heightIn(min = 48.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                    key(type) {
                        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).selectableGroup(),
                            contentPadding = PaddingValues(vertical = 6.dp)) {
                            if (choices.isEmpty()) item {
                                Text(stringResource(if (audio) R.string.fx_no_audio else R.string.fx_no_sub),
                                    Modifier.padding(vertical = 16.dp), style = MaterialTheme.typography.bodyMedium)
                            } else {
                                item {
                                    TrackChoice(stringResource(if (audio) R.string.fx_mute else R.string.fx_sub_off),
                                        choices.none { (g, i) -> g.isTrackSelected(i) }, trackSelector != null) { select(null) }
                                }
                                items(choices.size) { position ->
                                    val (group, index) = choices[position]
                                    val format = group.getTrackFormat(index)
                                    val language = format.language?.takeUnless { it.isBlank() || it == "und" }
                                        ?.let { Locale.forLanguageTag(it).getDisplayLanguage(Locale("fa")) }
                                    val label = listOfNotNull(language, format.label?.takeIf { it.isNotBlank() },
                                        if (audio && format.channelCount > 0) stringResource(R.string.fx_channels, format.channelCount) else null)
                                        .filter { it.isNotBlank() }.distinct().joinToString(" • ")
                                    val fallback = stringResource(if (audio) R.string.audio_number else R.string.subtitle_number, position + 1)
                                    TrackChoice(label.ifBlank { fallback }, group.isTrackSelected(index),
                                        trackSelector != null && group.isTrackSupported(index)) { select(group, index) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackChoice(label: String, selected: Boolean, enabled: Boolean, select: () -> Unit) {
    Row(Modifier.fillMaxWidth().selectable(selected, enabled, Role.RadioButton, select)
        .heightIn(min = 50.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadioButton(selected, onClick = null, enabled = enabled)
        Text(if (enabled) label else label + " • " + stringResource(R.string.fx_unplayable),
            style = MaterialTheme.typography.bodyMedium)
    }
}
