package com.filmex.app.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.*
import androidx.compose.ui.unit.dp
import com.filmex.app.R
import com.filmex.app.Transfers
import com.filmex.app.data.model.Source

val LocalDownloads = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun DownloadOptionsDialog(
    source: Source,
    title: String,
    poster: String,
    onDismiss: () -> Unit,
    onCopyLink: () -> Unit,
    onDownloadWithBrowser: () -> Unit,
    onDownloadWithADM: () -> Unit,
    onOpenInVLC: () -> Unit,
    onOpenInMXPlayer: () -> Unit,
    onOpenInKMPlayer: () -> Unit,
    play: (() -> Unit)? = null
) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val notifications = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    val open = LocalDownloads.current
    val eligible = Transfers.supported(source.url)
    FilmexBottomSheet(stringResource(R.string.ui_download_play_options), onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                coil.compose.AsyncImage(poster, null, Modifier.size(52.dp, 70.dp).clip(Cinema.corner),
                    contentScale = ContentScale.Crop, error = painterResource(R.drawable.poster_stub))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(source.quality, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                play?.let { action ->
                    FilledIconButton(action) { Icon(Icons.Default.PlayArrow, stringResource(R.string.ui_play)) }
                }
                IconButton(onCopyLink) { Icon(Icons.Default.ContentCopy, stringResource(R.string.ui_copy_link)) }
            }
            Surface(onClick = {
                    if (android.os.Build.VERSION.SDK_INT >= 33 &&
                        c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                        notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    val added = Transfers.add(c, source.url, title, source.quality, poster)
                    android.widget.Toast.makeText(c, if (added) R.string.dl_queued else R.string.fx_duplicate,
                        android.widget.Toast.LENGTH_SHORT).show()
                    onDismiss()
                    open()
                }, enabled = eligible, modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary.copy(.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(.46f)), shape = Cinema.corner) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    coil.compose.AsyncImage(com.filmex.app.R.drawable.filmex_symbol, null, Modifier.size(34.dp))
                    Text(stringResource(R.string.fx_save), Modifier.weight(1f).padding(horizontal = 10.dp),
                        style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.Default.Download, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Text(stringResource(if (!eligible) R.string.fx_unavailable else if (source.url.startsWith("http:", true) && runCatching {
                com.filmex.app.MediaRoutes().mayUseHttp(okhttp3.Request.Builder().url(source.url).build())
            }.getOrDefault(false))
                R.string.fx_insecure else R.string.fx_permission), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple(Icons.Default.Language, R.string.ui_download_with_browser, onDownloadWithBrowser),
                    Triple(Icons.Default.Download, R.string.ui_download_with_adm, onDownloadWithADM)).forEach { (icon, label, action) ->
                    Surface(onClick = { onDismiss(); action() }, shape = Cinema.corner,
                        color = MaterialTheme.colorScheme.onSurface.copy(.07f), modifier = Modifier.weight(1f)) {
                        Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, Modifier.size(18.dp))
                            Text(stringResource(label), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            HorizontalDivider()
            Text(stringResource(R.string.fx_players), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Triple("VLC", 0xFFFF9138, onOpenInVLC), Triple("MX", 0xFF49ADFF, onOpenInMXPlayer),
                    Triple("KM", 0xFFB88CFF, onOpenInKMPlayer)).forEach { (label, hue, action) ->
                    Surface(onClick = { onDismiss(); action() }, shape = Cinema.corner,
                        color = MaterialTheme.colorScheme.onSurface.copy(.06f), modifier = Modifier.weight(1f)) {
                        Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, null, Modifier.size(21.dp), tint = androidx.compose.ui.graphics.Color(hue))
                            Text(label, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}
