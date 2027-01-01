package com.filmex.app.screens

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import com.filmex.app.components.Cinema
import android.text.format.DateUtils
import com.filmex.app.utils.LanguageUtils.digits
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.work.WorkManager
import com.filmex.app.*
import com.filmex.app.R
import com.filmex.app.data.model.Source
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private data class TransferRow(val id: String, val title: String, val state: Int,
    val bytes: Long, val total: Long, val rate: Long, val percent: Int)

@Composable
fun Downloads() {
    val c = LocalContext.current
    val p = remember { Transfers.prefs(c) }
    var wifi by remember { mutableStateOf(p.getBoolean("wifi", false)) }
    var removeId by rememberSaveable { mutableStateOf<String?>(null) }
    val rows by remember(p) {
        val app = c.applicationContext
        val manager = WorkManager.getInstance(app)
        val changes = callbackFlow {
            val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
            p.registerOnSharedPreferenceChangeListener(listener)
            trySend(Unit)
            awaitClose { p.unregisterOnSharedPreferenceChangeListener(listener) }
        }.conflate()
        combine(changes, manager.getWorkInfosByTagFlow(FilmWorker::class.java.name)) { _, infos ->
            val active = infos.filterNot { it.state.isFinished }
            val indexed = active.flatMap { work ->
                work.tags.filter { it.startsWith("transfer:") }.map { it.removePrefix("transfer:") to work }
            }.toMap()
            val legacy = active.any { work -> work.tags.none { it.startsWith("transfer:") } }
            p.all.keys.filter { it.length == 36 }.sorted().map { id ->
                    val total = p.getLong("$id.total", 0)
                    val file = Transfers.file(app, id)
                    val work = indexed[id] ?: if (legacy)
                        manager.getWorkInfosForUniqueWork(id).get().firstOrNull { !it.state.isFinished } else null
                    val state = when {
                        Transfers.file(app, "$id.m3u8").isFile && total > 0 -> R.string.dl_done
                        file.exists() && file.length() == total && total > 0 -> R.string.dl_done
                        p.contains("$id.state") -> when (p.getString("$id.state", "")) {
                            "pause" -> R.string.dl_pause
                            "space" -> R.string.dl_space
                            "manifest" -> R.string.fx_protected
                            "unsupported" -> R.string.fx_unavailable
                            "size" -> R.string.fx_unknown_size
                            "security" -> R.string.dl_security
                            "connection" -> R.string.dl_connection_failed
                            else -> R.string.dl_fail
                        }
                        work == null -> R.string.dl_fail
                        p.contains("$id.wait") -> when (p.getString("$id.wait", "")) {
                            "wifi" -> R.string.dl_wifi_wait
                            "network" -> R.string.dl_network_wait
                            else -> R.string.dl_retrying
                        }
                        work.state == androidx.work.WorkInfo.State.RUNNING -> when {
                            work.progress.getLong("rate", 0L) > 0 -> R.string.fx_running
                            work.progress.getBoolean("connecting", false) -> R.string.dl_connecting
                            else -> R.string.dl_wait
                        }
                        else -> R.string.dl_wait
                    }
                    TransferRow(id, p.getString(id, "").orEmpty(), state,
                        if (state == R.string.dl_done) total else p.getLong("$id.bytes", Transfers.file(app, "$id.part").length()),
                        total, work?.progress?.getLong("rate", 0L) ?: 0L, p.getInt("$id.percent", -1))
            }
        }.flowOn(Dispatchers.IO)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val sections = remember(rows) {
        listOf(R.string.fx_running, R.string.dl_wait, R.string.dl_pause, R.string.dl_done, R.string.dl_fail)
            .map { group ->
                group to rows.filter { row ->
                    group == when (row.state) {
                        R.string.dl_connecting, R.string.fx_running -> R.string.fx_running
                        R.string.dl_wait, R.string.dl_wifi_wait, R.string.dl_network_wait, R.string.dl_retrying -> R.string.dl_wait
                        R.string.dl_done, R.string.dl_pause -> row.state
                        else -> R.string.dl_fail
                    }
                }
            }.filter { it.second.isNotEmpty() }
    }
    // Keep the dialog outside list items: progress can move a transfer between sections.
    rows.firstOrNull { it.id == removeId }?.let { row ->
        val done = row.state == R.string.dl_done
        val colors = MaterialTheme.colorScheme
        AlertDialog(
            onDismissRequest = { removeId = null },
            containerColor = colors.surfaceContainerHigh,
            icon = {
                Box(Modifier.size(54.dp).background(colors.error.copy(.12f), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.DeleteOutline, null, tint = colors.error, modifier = Modifier.size(28.dp))
                }
            },
            title = { Text(stringResource(if (done) R.string.dl_delete_title else R.string.dl_remove_title),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(if (done) R.string.dl_delete_body else R.string.dl_remove_body, row.title),
                style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                Button(onClick = { removeId = null; Transfers.stop(c, row.id, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                    shape = Cinema.corner) { Text(stringResource(R.string.dl_confirm_delete)) }
            },
            dismissButton = { TextButton(onClick = { removeId = null }) { Text(stringResource(R.string.ui_cancel)) } }
        )
    }
    val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.dl_title), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, Cinema.corner)
                .padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Wifi, null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.dl_wifi), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Switch(wifi, { wifi = it; Transfers.setWifiOnly(c, it) })
            }
        }
    }
    // A small live queue frequently switches sections during measurement. Avoid
    // lazy slot reuse for that case, but keep long offline libraries virtualized.
    if (rows.size <= 12) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            header()
            if (rows.isEmpty()) Text(stringResource(R.string.dl_empty), Modifier.padding(vertical = 22.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            sections.forEach { (group, batch) ->
                Text(stringResource(group), style = MaterialTheme.typography.titleLarge)
                batch.forEach { row -> key(row.id) { DownloadItem(row, group) { removeId = row.id } } }
            }
        }
    } else {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item("header", contentType = "header") { header() }
            sections.forEach { (group, batch) ->
                item("section-$group", contentType = "section") {
                    Text(stringResource(group), style = MaterialTheme.typography.titleLarge)
                }
                items(batch, key = { "$group-${it.id}" }, contentType = { "transfer" }) { row ->
                    DownloadItem(row, group) { removeId = row.id }
                }
            }
        }
    }
}

@Composable
private fun DownloadItem(row: TransferRow, group: Int, onRemove: () -> Unit) {
    val c = LocalContext.current
    val p = remember(c) { Transfers.prefs(c) }
    val colors = MaterialTheme.colorScheme
    val done = group == R.string.dl_done
    val active = group == R.string.fx_running || group == R.string.dl_wait
    val accent = if (done) Cinema.success else colors.primary
    val target = when {
        done -> 1f
        row.percent >= 0 -> row.percent / 100f
        row.total > 0 -> row.bytes.toFloat() / row.total
        else -> 0f
    }.coerceIn(0f, 1f)
    val progress = androidx.compose.animation.core.animateFloatAsState(target, label = "download")
    val format = remember {
        java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("fa-IR")).apply {
            maximumFractionDigits = 1
        }
    }
    val units = androidx.compose.ui.res.stringArrayResource(R.array.transfer_units)
    fun size(bytes: Long): String {
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1000 && unit < units.lastIndex) { value /= 1000; unit++ }
        return format.format(value) + " " + units[unit]
    }
    val label = when {
        done -> R.string.ui_play
        active -> R.string.dl_stop
        group == R.string.dl_pause -> R.string.dl_resume
        else -> R.string.ui_retry
    }
    Surface(Modifier.fillMaxWidth(), shape = Cinema.corner, color = colors.surfaceContainer, contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.onSurface.copy(.08f))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                coil.compose.AsyncImage(p.getString("${row.id}.poster", null), null,
                    Modifier.width(72.dp).aspectRatio(2f / 3).clip(Cinema.corner).background(colors.surface),
                    error = androidx.compose.ui.res.painterResource(R.drawable.cover_stub), contentScale = ContentScale.Fit)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(row.title, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                        fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(com.filmex.app.data.model.qualityLabelOf(p.getString("${row.id}.quality", "").orEmpty()), Modifier.weight(1f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant)
                        if (row.total > 0 || row.percent >= 0) Text(
                            digits((target * 100).toInt().toString()) + "٪",
                            style = MaterialTheme.typography.labelLarge, color = accent)
                    }
                    if (row.state == R.string.dl_connecting) LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = accent)
                    else LinearProgressIndicator(progress = { progress.value },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = accent,
                        trackColor = colors.onSurface.copy(.12f))
                    val message = when {
                        row.state == R.string.fx_running && row.total > 0 && row.rate > 0 ->
                            stringResource(R.string.dl_rate, size(row.bytes), size(row.total), size(row.rate),
                                digits(DateUtils.formatElapsedTime((row.total - row.bytes).coerceAtLeast(0) / row.rate)))
                        done -> size(row.total)
                        row.bytes > 0 && group != R.string.dl_fail -> stringResource(row.state) + "  •  " + size(row.bytes)
                        else -> stringResource(row.state)
                    }
                    Text(message, style = MaterialTheme.typography.bodySmall,
                        color = if (group == R.string.dl_fail) colors.error else colors.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = {
                    when {
                        done -> {
                            val manifest = Transfers.file(c, "${row.id}.m3u8")
                            val source = Source(0, "", "file", Uri.fromFile(if (manifest.exists()) manifest else Transfers.file(c, row.id)).toString())
                            VideoPlayerActivity.play(c, WatchPoint(row.id.hashCode() or Int.MIN_VALUE, row.title, ""),
                                source, listOf(source))
                        }
                        active -> Transfers.stop(c, row.id, false)
                        else -> Transfers.start(c, row.id)
                    }
                }, modifier = Modifier.weight(1f), shape = Cinema.corner, contentPadding = PaddingValues(8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = colors.primary.copy(.12f),
                        contentColor = colors.primary)) {
                    Icon(when {
                        active -> Icons.Default.Pause
                        group == R.string.dl_fail -> Icons.Default.Refresh
                        else -> Icons.Default.PlayArrow
                    }, null, Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(label))
                }
                OutlinedButton(onClick = onRemove, modifier = Modifier.weight(1f), shape = Cinema.corner,
                    border = BorderStroke(1.dp, colors.onSurface.copy(.15f)), contentPadding = PaddingValues(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface)) {
                    Icon(Icons.Default.DeleteOutline, null, Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (done) R.string.dl_delete_file else R.string.dl_cancel))
                }
            }
        }
    }
}
