package com.filmex.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.*
import com.filmex.app.data.model.Source
import com.filmex.app.utils.LanguageUtils.digits

@Composable
internal fun PlaybackNotice(
    error: PlaybackFailure, pending: Boolean, current: Source?, choices: List<Source>,
    retry: () -> Unit, switch: (Source) -> Unit, back: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var details by remember(error) { mutableStateOf(false) }
    var sources by remember(error) { mutableStateOf(false) }
    val alternatives = choices.distinctBy { it.url }.filter { it.url.isNotBlank() && it.url != current?.url }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        androidx.compose.ui.window.Dialog(onDismissRequest = back) {
            Surface(shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(.35f))) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ReportProblem, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(error.kind.message, style = MaterialTheme.typography.titleMedium)
                    }
                    if (pending) Text("تلاش دوباره برای اتصال…", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = retry, enabled = !pending) { Text("تلاش مجدد") }
                        if (alternatives.isNotEmpty()) TextButton(onClick = { sources = !sources }) {
                            Text(if (alternatives.any { it.quality != current?.quality }) "کیفیت یا منبع دیگر" else "انتخاب منبع دیگر")
                        }
                    }
                    if (sources) alternatives.forEachIndexed { index, source ->
                        OutlinedButton({ switch(source) }, Modifier.fillMaxWidth()) {
                            Text("منبع " + digits((index+1).toString()) + "  •  " + source.quality.take(40))
                        }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { details = !details }) { Text("جزئیات خطا") }
                        TextButton(onClick = back) { Text("بازگشت") }
                    }
                    if (details) {
                        Text(error.report(), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { clipboard.setText(AnnotatedString(error.report())) }) {
                            Icon(Icons.Default.ContentCopy, null, Modifier.size(18.dp))
                            Text("  کپی گزارش")
                        }
                    }
                }
            }
        }
    }
}
