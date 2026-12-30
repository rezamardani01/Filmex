package com.filmex.app.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.filmex.app.R
import com.filmex.app.navigation.AppScreens
import com.filmex.app.ui.theme.LocalMotion
import com.filmex.app.utils.DeviceUtils
import com.filmex.app.utils.LanguageUtils.digits
import kotlinx.coroutines.launch

private val Red = Color(0xFFEB364B)
private val Muted = Color(0xFFBFBEC9)
private val Edge = Color.White.copy(.12f)
private val Inner = RoundedCornerShape(16.dp)

internal fun openOfficial(context: Context, url: String): Boolean {
    require(url == DOWNLOAD_URL || url == RELEASE_HISTORY)
    return runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
    }.onFailure { Toast.makeText(context, R.string.cannot_open, Toast.LENGTH_SHORT).show() }.isSuccess
}

@Composable
private fun activityUpdates(): UpdateModel {
    val app = LocalContext.current.applicationContext
    return viewModel { UpdateModel(UpdateStore(app)) }
}

/** Activity scope keeps one check and one modal across the entire navigation graph. */
@Composable
internal fun UpdateHost(
    route: String?,
    model: UpdateModel = activityUpdates(),
    content: @Composable (Modifier) -> Unit
) {
    LifecycleEventEffect(Lifecycle.Event.ON_START) { model.onEntry() }
    LaunchedEffect(route) { model.routeChanged(route) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val offer = model.offer?.takeIf {
        lifecycle == Lifecycle.State.RESUMED && route == (it.origin ?: AppScreens.Home.route)
    }
    val transition = remember { MutableTransitionState(false) }
    var visible by remember { mutableStateOf<FilmexRelease?>(null) }
    LaunchedEffect(offer) {
        if (offer != null) visible = offer.release
        transition.targetState = offer != null
    }
    val active = transition.targetState || transition.currentState || !transition.isIdle
    CompositionLocalProvider(LocalUpdates provides model) {
        content(if (active) frostedBackdrop() else Modifier)
    }
    if (!active) return
    val release = visible ?: return
    val motion = LocalMotion.current
    Dialog(onDismissRequest = model::later, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AnimatedVisibility(visibleState = transition,
                enter = if (motion) fadeIn(tween(190)) + scaleIn(tween(240), initialScale = .94f) else EnterTransition.None,
                exit = if (motion) fadeOut(tween(135)) + scaleOut(tween(150), targetScale = .97f) else ExitTransition.None) {
                UpdateCard(model, release)
            }
        }
    }
}

@Composable
private fun frostedBackdrop(): Modifier {
    if (android.os.Build.VERSION.SDK_INT >= 31) return Modifier.blur(14.dp)
    // On older devices downsample the live layer on the GPU. Keep the same
    // input bounds and never copy the activity into a full-size bitmap.
    val layer = rememberGraphicsLayer()
    return Modifier.drawWithContent {
        if (size.width < 1f || size.height < 1f) return@drawWithContent
        val factor = 7.dp.toPx()
        val small = IntSize((size.width / factor).toInt().coerceAtLeast(1),
            (size.height / factor).toInt().coerceAtLeast(1))
        val sx = small.width / size.width
        val sy = small.height / size.height
        layer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
        layer.record(size = small) {
            scale(sx, sy, Offset.Zero) { this@drawWithContent.drawContent() }
        }
        scale(1f / sx, 1f / sy, Offset.Zero) { drawLayer(layer) }
    }
}

@Composable
private fun UpdateCard(model: UpdateModel, release: FilmexRelease) {
    val shape = RoundedCornerShape(28.dp)
    BoxWithConstraints(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        val wide = maxWidth >= 640.dp && maxHeight < 640.dp
        val compact = maxHeight < 520.dp
        val narrow = maxWidth < 350.dp
        val scroll = rememberScrollState()
        val scope = rememberCoroutineScope()
        // Keep the actions fixed. A fading edge indicates additional notes without
        // leaving a clipped line immediately above the download button.
        val notes = Modifier.drawWithCache {
            val bottom = Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF181820)),
                startY = (size.height - 26.dp.toPx()).coerceAtLeast(0f), endY = size.height)
            onDrawWithContent {
                drawContent()
                if (scroll.canScrollForward) drawRect(bottom)
            }
        }.verticalScroll(scroll).onPreviewKeyEvent {
            if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val delta = when {
                it.key == Key.DirectionDown && scroll.canScrollForward -> 1
                it.key == Key.DirectionUp && scroll.canScrollBackward -> -1
                else -> return@onPreviewKeyEvent false
            }
            scope.launch { scroll.scrollTo(scroll.value + delta * 120) }
            true
        }.focusable()
        Surface(modifier = Modifier.widthIn(max = if (wide) 790.dp else 450.dp).fillMaxWidth()
            .heightIn(max = 690.dp), shape = shape, color = Color(0xF315151E), contentColor = Color.White,
            border = BorderStroke(1.dp, Brush.linearGradient(listOf(Color.White.copy(.25f), Edge, Red.copy(.25f))))) {
            val glass = Modifier.background(Brush.verticalGradient(
                listOf(Color(0x3C962437), Color.Transparent, Color.White.copy(.025f))))
                .padding(if (compact) 16.dp else 22.dp)
            if (wide) {
                Row(glass.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        ReleaseHeader(model.installed, release, true)
                    }
                    Column(Modifier.weight(1.1f)) {
                        Column(Modifier.weight(1f, fill = false).then(notes)) { ReleaseNotes(release.notes) }
                        ReleaseActions(model)
                    }
                }
            } else {
                Column(glass, horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.weight(1f, fill = false).then(notes),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        ReleaseHeader(model.installed, release, compact, narrow)
                        HorizontalDivider(Modifier.padding(vertical = 16.dp), color = Edge)
                        ReleaseNotes(release.notes)
                    }
                    ReleaseActions(model)
                }
            }
        }
    }
}

@Composable
private fun ReleaseHeader(installed: String, release: FilmexRelease, compact: Boolean, narrow: Boolean = false) {
    val pulse = if (LocalMotion.current) rememberInfiniteTransition(label = "update").animateFloat(0f, 1f,
        infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "update-ring") else null
    Box(Modifier.size(if (compact) 50.dp else 68.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            val value = pulse?.value ?: .55f
            scaleX = .88f + .12f * value
            scaleY = scaleX
            alpha = .5f + .5f * value
        }.background(Red.copy(.14f), CircleShape).border(1.dp, Red.copy(.4f), CircleShape))
        Icon(Icons.Default.SystemUpdate, null, Modifier.fillMaxSize(.72f)
            .background(Red, CircleShape).padding(if (compact) 7.dp else 10.dp).graphicsLayer {
                translationY = (pulse?.value ?: 0f) * 2.dp.toPx()
            }, tint = Color.White)
    }
    Text(stringResource(R.string.update_title), Modifier.padding(top = 12.dp, bottom = 16.dp),
        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
        fontSize = if (narrow) 18.sp else 20.sp, textAlign = TextAlign.Center)
    Row(Modifier.fillMaxWidth().clip(Inner).background(Color.White.copy(.055f)).border(1.dp, Edge, Inner)
        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        VersionLabel(R.string.update_installed, installed, Color.White)
        Icon(Icons.Default.ArrowBack, null, Modifier.size(20.dp), tint = Red)
        VersionLabel(R.string.update_new, release.version, Color(0xFFFF7886))
    }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        InfoLabel(R.string.update_published, release.published?.let { persianDate(it) }
            ?: stringResource(R.string.update_unknown))
        Box(Modifier.size(1.dp, 28.dp).background(Edge))
        InfoLabel(R.string.update_size, release.bytes?.let { amount ->
            val number = remember(amount) {
                java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("fa-IR"))
                    .apply { maximumFractionDigits = 2 }.format(amount / 1_000_000.0)
            }
            number + " " + androidx.compose.ui.res.stringArrayResource(R.array.transfer_units)[2]
        } ?: stringResource(R.string.update_unknown))
    }
}

@Composable
private fun RowScope.VersionLabel(title: Int, version: String, tint: Color) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(title), style = MaterialTheme.typography.labelMedium, color = Muted)
        Text(versionText(version), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, color = tint)
    }
}

@Composable
private fun RowScope.InfoLabel(title: Int, value: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(title), style = MaterialTheme.typography.labelSmall, color = Muted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Color.White, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ReleaseNotes(notes: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(3.dp, 16.dp).background(Red, CircleShape))
        Text(stringResource(R.string.update_notes), Modifier.padding(start = 9.dp),
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    Text(notes.ifBlank { stringResource(R.string.update_notes_empty) },
        Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 4.dp), color = Color(0xFFDFDFE6),
        style = MaterialTheme.typography.bodyMedium, lineHeight = 23.sp, textAlign = TextAlign.Right)
}

@Composable
private fun ReleaseActions(model: UpdateModel) {
    val context = LocalContext.current
    val focus = remember { FocusRequester() }
    Button(onClick = { if (openOfficial(context, DOWNLOAD_URL)) model.openedDownload() },
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp).focusRequester(focus).heightIn(min = 50.dp),
        shape = Inner, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC233A), contentColor = Color.White)) {
        Icon(Icons.Default.Download, null, Modifier.size(21.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.update_get), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold)
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = model::later, modifier = Modifier.weight(1f), shape = Inner,
            contentPadding = PaddingValues(6.dp), colors = ButtonDefaults.textButtonColors(
                contentColor = Color.White, containerColor = Color.White.copy(.075f))) {
            Text(stringResource(R.string.update_remind), textAlign = TextAlign.Center)
        }
        TextButton(onClick = model::ignore, modifier = Modifier.weight(1.12f),
            colors = ButtonDefaults.textButtonColors(contentColor = Muted), contentPadding = PaddingValues(4.dp)) {
            Text(stringResource(R.string.update_ignore), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
    LaunchedEffect(Unit) { if (DeviceUtils.isTv(context)) focus.requestFocus() }
}

internal fun versionText(raw: String) = "\u2066" + digits(raw) + "\u2069"

@Composable
internal fun persianDate(millis: Long, includeTime: Boolean = false): String = remember(millis, includeTime) {
    android.icu.text.SimpleDateFormat(if (includeTime) "d MMMM y  •  HH:mm" else "d MMMM y",
        android.icu.util.ULocale("fa_IR@calendar=persian")).format(java.util.Date(millis))
}
