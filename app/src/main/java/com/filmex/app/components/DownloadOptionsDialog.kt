package com.filmex.app.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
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
    onOpenInKMPlayer: () -> Unit
) {
    val c = androidx.compose.ui.platform.LocalContext.current
    val notifications = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    val open = LocalDownloads.current
    FilmexBottomSheet(source.quality, onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            if (Transfers.supported(source.url)) {
                Button(onClick = {
                    if (android.os.Build.VERSION.SDK_INT >= 33 &&
                        c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                        notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    val added = Transfers.add(c, source.url, title, source.quality, poster)
                    android.widget.Toast.makeText(c, if (added) R.string.dl_queued else R.string.fx_duplicate,
                        android.widget.Toast.LENGTH_SHORT).show()
                    onDismiss()
                    open()
                }, modifier = Modifier.fillMaxWidth(), shape = Cinema.corner) {
                    Image(painterResource(R.drawable.filmex_symbol), null, Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.fx_save))
                }
                Text(stringResource(R.string.fx_permission), style = MaterialTheme.typography.bodySmall)
            } else Text(stringResource(R.string.fx_unsupported), color = MaterialTheme.colorScheme.primary)
            HorizontalDivider(Modifier.padding(vertical = 10.dp))
            listOf(R.string.ui_copy_link to onCopyLink, R.string.ui_download_with_browser to onDownloadWithBrowser,
                R.string.ui_download_with_adm to onDownloadWithADM, R.string.ui_open_in_vlc_player to onOpenInVLC,
                R.string.ui_open_in_mx_player to onOpenInMXPlayer, R.string.ui_open_in_km_player to onOpenInKMPlayer)
                .forEach { (label, action) ->
                    TextButton({ onDismiss(); action() }, Modifier.fillMaxWidth()) { Text(stringResource(label)) }
                }
        }
    }
}
