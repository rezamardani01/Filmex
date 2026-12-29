package com.filmex.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.filmex.app.components.Cinema

@Composable
fun FilmexBottomNavigation(navController: NavController) {
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    val motion = com.filmex.app.ui.theme.LocalMotion.current
    val tabs = AppScreens.screens
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, colors.onSurface.copy(alpha = .18f)),
        color = colors.surface, shadowElevation = 8.dp) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            val width = maxWidth / tabs.size
            val left = animateDpAsState(width * tabs.indexOfFirst { it.route == route }.coerceAtLeast(0),
                tween(if (motion) Cinema.tab else 0), label = "tab")
            if (tabs.any { it.route == route }) Box(Modifier.align(Alignment.BottomStart).offset { IntOffset(left.value.roundToPx(), 0) }.width(width), contentAlignment = Alignment.Center) {
                Box(Modifier.width(15.dp).height(2.dp).background(colors.primary, CircleShape))
            }
            Row(Modifier.fillMaxWidth()) {
                tabs.forEach { screen ->
                    val active = route == screen.route
                    val tint by animateColorAsState(if (active) colors.primary else colors.onSurfaceVariant,
                        tween(if (motion) Cinema.motion else 0), label = "tint")
                    val zoom = animateFloatAsState(if (active) 1.08f else .94f, tween(if (motion) Cinema.motion else 0), label = "zoom")
                    Column(Modifier.weight(1f).heightIn(min = 54.dp)
                        .selectable(active, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, role = Role.Tab) {
                            if (!active) {
                                if (view.context.getSharedPreferences("experience", 0).getBoolean("haptic", true))
                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                navController.openTab(screen.route)
                            }
                        }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                            screen.icon?.let { Icon(it, null, Modifier.size(Cinema.icon).graphicsLayer { scaleX = zoom.value; scaleY = zoom.value }, tint = tint) }
                        }
                        Text(stringResource(screen.resourceId), color = tint,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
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
