package com.filmex.app.screens

import android.net.Uri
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

private data class TransferRow(val id: String, val title: String, val state: Int,
    val bytes: Long, val total: Long, val rate: Long)

@Composable
fun Downloads() {
    val c = LocalContext.current
    val p = remember { Transfers.prefs(c) }
    var wifi by remember { mutableStateOf(p.getBoolean("wifi", false)) }
    val rows by produceState(emptyList<TransferRow>(), c) {
        while (isActive) {
            value = withContext(Dispatchers.IO) {
                val manager = WorkManager.getInstance(c)
                p.all.keys.filter { it.length == 36 }.sorted().map { id ->
                    val total = p.getLong("$id.total", 0)
                    val file = Transfers.file(c, id)
                    val work = manager.getWorkInfosForUniqueWork(id).get().firstOrNull { !it.state.isFinished }
                    val state = when {
                        file.exists() && file.length() == total && total > 0 -> R.string.dl_done
                        p.contains("$id.state") -> when (p.getString("$id.state", "")) {
                            "pause" -> R.string.dl_pause
                            "space" -> R.string.dl_space
                            else -> R.string.dl_fail
                        }
                        work == null -> R.string.dl_fail
                        else -> R.string.dl_wait
                    }
                    TransferRow(id, p.getString(id, "").orEmpty(), state,
                        if (state == R.string.dl_done) total else Transfers.file(c, "$id.part").length(),
                        total, work?.progress?.getLong("rate", 0L) ?: 0L)
                }
            }
            delay(1000)
        }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(stringResource(R.string.dl_title), style = MaterialTheme.typography.headlineMedium)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(stringResource(R.string.dl_wifi), Modifier.weight(1f))
                Switch(wifi, { wifi = it; p.edit().putBoolean("wifi", it).apply() })
            }
        }
        if (rows.isEmpty()) item { Text(stringResource(R.string.dl_empty)) }
        items(rows, key = { it.id }) { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(row.title, style = MaterialTheme.typography.titleMedium)
                    val progress = (row.bytes.toFloat() / row.total.coerceAtLeast(1)).coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    fun size(bytes: Long) = Formatter.formatShortFileSize(c, bytes)
                    Text(if (row.rate > 0) stringResource(R.string.dl_rate, size(row.bytes), size(row.total),
                        size(row.rate), ((row.total - row.bytes) / row.rate).toString())
                        else stringResource(row.state) + " • " + size(row.bytes) + " / " + size(row.total))
                    Row {
                        TextButton(onClick = {
                            when (row.state) {
                                R.string.dl_done -> {
                                    val source = Source(0, "", "file", Uri.fromFile(Transfers.file(c, row.id)).toString())
                                    VideoPlayerActivity.play(c, WatchPoint(row.id.hashCode() or Int.MIN_VALUE, row.title, ""),
                                        source, listOf(source))
                                }
                                R.string.dl_wait -> Transfers.stop(c, row.id, false)
                                else -> Transfers.start(c, row.id)
                            }
                        }) {
                            Text(stringResource(when (row.state) {
                                R.string.dl_done -> R.string.ui_play
                                R.string.dl_wait -> R.string.ui_pause
                                R.string.dl_pause -> R.string.dl_resume
                                else -> R.string.ui_retry
                            }))
                        }
                        TextButton(onClick = { Transfers.stop(c, row.id, true) }) {
                            Text(stringResource(R.string.dl_cancel))
                        }
                        Text(com.filmex.app.utils.LanguageUtils.digits((progress * 100).toInt().toString()) + "٪")
                    }
                }
            }
        }
    }
}
