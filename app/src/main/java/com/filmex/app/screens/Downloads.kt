package com.filmex.app.screens

import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import com.filmex.app.components.Cinema
import android.text.format.Formatter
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
                            else -> R.string.dl_fail
                        }
                        work?.state == androidx.work.WorkInfo.State.RUNNING && work.progress.getLong("rate", 0L) > 0 -> R.string.fx_running
                        work == null -> R.string.dl_fail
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
                group to rows.filter { it.state == group || (group == R.string.dl_fail &&
                    it.state in listOf(R.string.dl_space, R.string.fx_protected, R.string.fx_unavailable, R.string.fx_unknown_size)) }
            }.filter { it.second.isNotEmpty() }
    }
    val header: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.dl_title), style = MaterialTheme.typography.headlineMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.dl_wifi), Modifier.weight(1f))
                Switch(wifi, { wifi = it; p.edit().putBoolean("wifi", it).apply() })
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
                batch.forEach { row -> key(row.id) { DownloadItem(row, group) } }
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
                    DownloadItem(row, group)
                }
            }
        }
    }
}

@Composable
private fun DownloadItem(row: TransferRow, group: Int) {
    val c = LocalContext.current
    val p = remember(c) { Transfers.prefs(c) }
    // A transfer can move to another section during a layout pass. Keep one root per
    // stable key; animate only the fill, not placement between section headers.
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            coil.compose.AsyncImage(p.getString("${row.id}.poster", null), null,
                Modifier.width(78.dp).aspectRatio(.68f).clip(Cinema.corner),
                error = androidx.compose.ui.res.painterResource(R.drawable.cover_stub), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(row.title, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            val target = if (row.percent >= 0) row.percent / 100f else
                (row.bytes.toFloat() / row.total.coerceAtLeast(1)).coerceIn(0f, 1f)
            val progress = androidx.compose.animation.core.animateFloatAsState(target, label = "download")
            val fill = MaterialTheme.colorScheme.primary
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.getString("${row.id}.quality", "").orEmpty(), style = MaterialTheme.typography.labelSmall)
                Box(Modifier.weight(1f).padding(horizontal = 8.dp).height(5.dp)
                    .clip(Cinema.corner).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width * progress.value.coerceIn(0f, 1f)
                        val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - w else 0f
                        drawRect(fill, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Size(w, size.height))
                    }
                }
                Text(com.filmex.app.utils.LanguageUtils.digits((target * 100).toInt().toString()) + "٪",
                    style = MaterialTheme.typography.labelMedium)
            }
            fun size(bytes: Long) = Formatter.formatShortFileSize(c, bytes)
            Text(if (row.total == 0L && row.percent >= 0) size(row.bytes) + " • " + stringResource(row.state) else if (row.rate > 0 && row.state == R.string.fx_running) stringResource(R.string.dl_rate, size(row.bytes), size(row.total),
                size(row.rate), ((row.total - row.bytes) / row.rate).toString())
                else if (group == R.string.dl_fail) stringResource(row.state) else if (row.total > 0) size(row.bytes) + " / " + size(row.total) else stringResource(row.state),
                style = MaterialTheme.typography.bodySmall)
            Row {
                TextButton(onClick = {
                    when (row.state) {
                        R.string.dl_done -> {
                            val manifest = Transfers.file(c, "${row.id}.m3u8")
                            val source = Source(0, "", "file", Uri.fromFile(if (manifest.exists()) manifest else Transfers.file(c, row.id)).toString())
                            VideoPlayerActivity.play(c, WatchPoint(row.id.hashCode() or Int.MIN_VALUE, row.title, ""),
                                source, listOf(source))
                        }
                        R.string.fx_running, R.string.dl_wait -> Transfers.stop(c, row.id, false)
                        else -> Transfers.start(c, row.id)
                    }
                }) {
                    Text(stringResource(when (row.state) {
                        R.string.dl_done -> R.string.ui_play
                        R.string.fx_running, R.string.dl_wait -> R.string.ui_pause
                        R.string.dl_pause -> R.string.dl_resume
                        else -> R.string.ui_retry
                    }))
                }
                TextButton(onClick = { Transfers.stop(c, row.id, true) }) {
                    Text(stringResource(R.string.dl_cancel))
                }
            }
            }
        }
        HorizontalDivider()
    }
}
