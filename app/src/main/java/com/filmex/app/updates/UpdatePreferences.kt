package com.filmex.app.updates

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.filmex.app.R
import com.filmex.app.navigation.AppScreens

@Composable
internal fun UpdatePreferences() {
    val model = LocalUpdates.current
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val state = model.history
    Column(Modifier.fillMaxWidth().padding(vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.fillMaxWidth().clip(shape).background(colors.surface)
            .background(Brush.horizontalGradient(listOf(colors.surface, colors.primary.copy(.09f))))
            .border(1.dp, colors.primary.copy(.20f), shape).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                coil.compose.AsyncImage(R.drawable.filmex_symbol, null, Modifier.size(60.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.update_installed), color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium)
                    Text(versionText(model.installed), style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = colors.onSurface.copy(.09f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Schedule, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                Text(stringResource(R.string.update_last), style = MaterialTheme.typography.bodySmall)
                Text(if (state.checkedAt > 0) persianDate(state.checkedAt, true) else stringResource(R.string.update_never),
                    Modifier.weight(1f), color = colors.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = { model.manual(AppScreens.Settings.route) }, enabled = model.ready && !model.checking,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(15.dp)) {
                if (model.checking) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, null, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(if (model.checking) R.string.update_checking else R.string.ui_check_for_updates))
            }
            UpdateMessage()
        }
        Surface(shape = shape, color = colors.surface) {
            Column {
                Row(Modifier.fillMaxWidth().toggleable(state.automatic, enabled = model.ready, role = Role.Switch,
                    onValueChange = model::automatic).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Autorenew, null, tint = colors.primary)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.update_auto), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.update_auto_hint), color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(state.automatic, null, enabled = model.ready)
                }
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.onSurface.copy(.09f))
                Row(Modifier.fillMaxWidth().clickable { openOfficial(context, RELEASE_HISTORY) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Default.History, null, tint = colors.primary)
                    Text(stringResource(R.string.update_history), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.Default.OpenInNew, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun UpdateMessage() {
    val result = LocalUpdates.current.message
    if (result == 0) return
    Row(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val success = result == R.string.message_app_is_up_to_date
        Icon(if (success) Icons.Default.CheckCircle else Icons.Default.Info, null, Modifier.size(18.dp),
            tint = if (success) com.filmex.app.components.Cinema.success else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(result), style = MaterialTheme.typography.bodyMedium)
    }
}
