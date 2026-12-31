package com.filmex.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.filmex.app.components.Cinema

import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.*
import android.app.ActivityManager
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.layer.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp

internal val LocalFooter = compositionLocalOf { 0.dp }

internal class FooterGlass(val content: GraphicsLayer) : NestedScrollConnection {
    var moving by mutableStateOf(false)
        private set
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val finish = Runnable { moving = false }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available != Offset.Zero) {
            moving = true
            handler.removeCallbacks(finish)
            handler.postDelayed(finish, 200L)
        }
        return Offset.Zero
    }

    fun dispose() = handler.removeCallbacks(finish)
}

@Composable
internal fun navigationGlass(enabled: Boolean): FooterGlass? {
    if (!enabled || android.os.Build.VERSION.SDK_INT < 31) return null
    val context = androidx.compose.ui.platform.LocalContext.current
    val limited = remember(context) {
        val manager = context.getSystemService(ActivityManager::class.java)
        val info = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        manager.isLowRamDevice || info.totalMem < 3500L * 1024 * 1024 || Runtime.getRuntime().availableProcessors() < 4
    }
    if (limited) return null
    // Respect the platform's GPU capability, developer switch and power-saving policy.
    val windows = remember(context) { context.getSystemService(android.view.WindowManager::class.java) }
    var available by remember(windows) { mutableStateOf(windows.isCrossWindowBlurEnabled) }
    DisposableEffect(windows) {
        val listener = java.util.function.Consumer<Boolean> { available = it }
        windows.addCrossWindowBlurEnabledListener(listener)
        onDispose { windows.removeCrossWindowBlurEnabledListener(listener) }
    }
    if (!available) return null
    val content = rememberGraphicsLayer()
    val glass = remember(content) { FooterGlass(content) }
    DisposableEffect(glass) { onDispose { glass.dispose() } }
    return glass
}

internal fun Modifier.recordForFooter(glass: FooterGlass?): Modifier {
    if (glass == null) return this
    return nestedScroll(glass).drawWithContent {
        if (glass.moving) drawContent() else {
            glass.content.record { this@drawWithContent.drawContent() }
            drawLayer(glass.content)
        }
    }
}

@Composable
internal fun FilmexBottomNavigation(navController: NavController, glass: FooterGlass? = null) {
    val layer = glass?.takeUnless { it.moving }?.content
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    val motion = com.filmex.app.ui.theme.LocalMotion.current
    val tabs = AppScreens.screens
    val view = LocalView.current
    val density = LocalDensity.current
    val bottom = WindowInsets.navigationBars.getBottom(density)
    val shape = RoundedCornerShape(24.dp)
    val names = tabs.map { stringResource(it.resourceId) }
    val measure = rememberTextMeasurer()
    val base = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
    BoxWithConstraints(Modifier.navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp)
        .fillMaxWidth().clip(shape).border(1.dp,Color.White.copy(.15f),shape)) {
        val width = maxWidth / tabs.size
        val font = remember(width,density,names,base) {
            val size = if (width >= 60.dp) 12.sp else 11.sp
            val longest = names.maxOf { measure.measure(it,base.copy(fontSize = size),maxLines = 1).size.width }
            size * with(density) { ((width - 3.dp).toPx() / longest.coerceAtLeast(1)).coerceAtMost(1f) }
        }
        // Only the footer-sized layer is blurred. The normal scene is recorded once.
        if (layer != null) Box(Modifier.matchParentSize().blur(14.dp).drawWithContent {
            translate(-8.dp.toPx(), size.height + bottom + 6.dp.toPx() - layer.size.height) { drawLayer(layer) }
        })
        Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(
            Color(0xFF252530).copy(if (layer == null) .97f else .84f), Color(0xF5111119))))
            .padding(vertical = 7.dp).selectableGroup()) {
            tabs.forEachIndexed { index, screen ->
                val active = route == screen.route || (route == com.filmex.app.following.SERIES_ROUTE && screen == AppScreens.Series)
                val tint by animateColorAsState(if (active) Color(0xFFFF4358) else Color(0xFFD4D4DF),
                    tween(if (motion) Cinema.tab else 0), label = "tab")
                Column(Modifier.weight(1f).heightIn(min = 52.dp)
                    .selectable(active, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null, role = Role.Tab) {
                        if (!active) {
                            if (view.context.getSharedPreferences("experience", 0).getBoolean("haptic", true))
                                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                            navController.openTab(screen.route)
                        }
                    }, horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp,Alignment.CenterVertically)) {
                    screen.icon?.let { Icon(it, null, Modifier.size(if (width >= 60.dp) 28.dp else 26.dp), tint = tint) }
                    Text(names[index],color = tint,style = base.copy(fontSize = font,lineHeight = font*1.52f),
                        maxLines = 1,softWrap = false,overflow = TextOverflow.Visible)
                }
            }
        }
    }
}

internal fun NavController.openTab(target: String) {
    if (currentDestination?.route == target) return
    val home = AppScreens.Home.route
    val save = previousBackStackEntry?.destination?.route == home &&
        AppScreens.screens.any { it.route == currentDestination?.route }
    if (target == home && popBackStack(home, inclusive = false, saveState = save)) return
    navigate(target) {
        popUpTo(home) { saveState = save }
        launchSingleTop = true
        restoreState = target != home
    }
}
