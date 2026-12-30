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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.navigation.NavController
import com.filmex.app.BuildConfig
import kotlinx.coroutines.*

private const val profile = "https://github.com/rezamardani01"
private const val repository = "$profile/Filmex"

internal suspend fun checkRelease(): Int = withContext(Dispatchers.IO) {
    val endpoint = "https://api.github.com/repos/rezamardani01/Filmex/releases/latest"
    val request = java.net.URL(endpoint).openConnection() as java.net.HttpURLConnection
    try {
        request.connectTimeout = 10000
        request.readTimeout = 10000
        request.setRequestProperty("User-Agent", "Filmex-Android")
        when (request.responseCode) {
            404 -> R.string.no_release
            200 -> {
                val json = request.inputStream.bufferedReader().use { org.json.JSONObject(it.readText()) }
                fun parts(version: String) = version.removePrefix("v").split('.').mapNotNull { it.toIntOrNull() }
                val theirs = parts(json.getString("tag_name"))
                val ours = parts(BuildConfig.VERSION_NAME)
                val different = (0 until maxOf(theirs.size, ours.size)).firstOrNull {
                    theirs.getOrElse(it) { 0 } != ours.getOrElse(it) { 0 }
                }
                when {
                    theirs.isEmpty() -> R.string.release_unknown
                    different != null && theirs.getOrElse(different) { 0 } > ours.getOrElse(different) { 0 } ->
                        R.string.release_open
                    else -> R.string.message_app_is_up_to_date
                }
            }
            else -> R.string.message_error_checking_for_updates
        }
    } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        R.string.message_error_checking_for_updates
    } finally { request.disconnect() }
}

@Composable
private fun AboutLink(icon: ImageVector, label: Int, url: String, external: Boolean = false) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().cinemaTap {
        val action = Intent.ACTION_VIEW
        runCatching { context.startActivity(Intent(action, Uri.parse(url))) }.onFailure {
            Toast.makeText(context, R.string.cannot_open, Toast.LENGTH_SHORT).show()
        }
    }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        if (external) Icon(Icons.Default.OpenInNew, null, Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun AboutScreen(navController: NavController?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(166.dp).clip(Cinema.corner)) {
                Image(painterResource(R.drawable.theater), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.padding(6.dp)) {
                    FilmexIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ui_back)) {
                        navController?.popBackStack()
                    }
                }
                Column(Modifier.align(Alignment.Center), verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    coil.compose.AsyncImage(R.drawable.filmex_symbol, null, Modifier.size(60.dp))
                    Text(stringResource(R.string.wordmark), color = Color.White, style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(R.string.slogan), color = Color.White.copy(.88f),
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(stringResource(R.string.about_intro), Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = TextAlign.Start)
            Text(stringResource(R.string.version_info, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toString(),
                android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()), style = MaterialTheme.typography.labelMedium)
        }
        items(2) { index ->
            val owner = index == 1
            val colors = MaterialTheme.colorScheme
            val accent = if (owner) colors.primary else colors.onSurfaceVariant
            val shape = RoundedCornerShape(22.dp)
            Surface(Modifier.fillMaxWidth(), shape = shape, color = colors.surface,
                border = BorderStroke(1.dp, accent.copy(.18f))) {
                Column(Modifier.background(Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(.08f))))) {
                    Row(Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(accent.copy(.22f), accent.copy(.065f)))),
                            contentAlignment = Alignment.Center) {
                            if (owner) coil.compose.AsyncImage(R.drawable.filmex_symbol, null, Modifier.size(35.dp))
                            else Icon(Icons.Default.Code, null, Modifier.size(31.dp), tint = accent)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(if (owner) R.string.official_dev else R.string.original_name),
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(stringResource(if (owner) R.string.official_latin else R.string.original_latin),
                                style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                            Text(stringResource(if (owner) R.string.official_owner else R.string.original_role),
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.onSurface.copy(.09f))
                    AboutLink(Icons.Default.Link, if (owner) R.string.ui_github_repository else R.string.original_link,
                        if (owner) repository else "https://github.com/code3-dev/CCloud", external = true)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.ui_check_for_updates, R.string.open_licenses).forEachIndexed { index, text ->
                    Surface(onClick = {
                        if (index == 1) expanded = !expanded
                        else if (!checking) {
                            checking = true
                            scope.launch { result = checkRelease(); checking = false }
                        }
                    }, modifier = Modifier.weight(1f).fillMaxHeight(), shape = Cinema.corner,
                        color = MaterialTheme.colorScheme.primary.copy(.12f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (index == 0 && checking) FilmexLoading(size = 22.dp)
                            else Icon(if (index == 0) Icons.Default.SystemUpdate else Icons.Default.Description,
                                null, tint = MaterialTheme.colorScheme.primary)
                            Text(stringResource(text), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            if (result == R.string.release_open || result == R.string.release_unknown) {
                AboutLink(Icons.Default.Download, result, "$repository/releases/latest")
            } else if (result != 0) Text(stringResource(result))
            Row {
                Box(Modifier.weight(1f)) { AboutLink(Icons.Default.BugReport, R.string.report_bug, "$repository/issues/new?title=${Uri.encode("گزارش مشکل: ")}&labels=bug") }
                Box(Modifier.weight(1f)) { AboutLink(Icons.Default.Lightbulb, R.string.suggest, "$repository/issues/new?title=${Uri.encode("پیشنهاد قابلیت: ")}&labels=enhancement") }
            }
            AboutLink(Icons.Default.History, R.string.fx_changes, "$repository/blob/development/CHANGELOG.md")
            AnimatedVisibility(visible = expanded) {
                val license = remember { context.assets.open("LICENSE.txt").bufferedReader().use { it.readText() } }
                Text(license, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Left)
            }
        }
    }
}
