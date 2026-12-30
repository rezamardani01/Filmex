package com.filmex.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    val selected = tabs.indexOfFirst { it.route == route }
    Surface(modifier = Modifier.navigationBarsPadding().padding(horizontal = 10.dp, vertical = 7.dp),
        shape = RoundedCornerShape(25.dp), border = BorderStroke(1.dp, colors.onSurface.copy(alpha = .10f)),
        color = colors.surface, shadowElevation = 6.dp) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 7.dp, horizontal = 4.dp)) {
            val width = maxWidth / tabs.size
            val left = animateDpAsState(width * selected.coerceAtLeast(0),
                tween(if (motion) Cinema.tab else 0), label = "tab")
            if (selected >= 0) Box(Modifier.align(Alignment.TopStart)
                .offset { IntOffset(left.value.roundToPx(), 0) }.width(width).height(32.dp),
                contentAlignment = Alignment.Center) {
                Box(Modifier.width(44.dp).height(30.dp).background(colors.primary, CircleShape))
            }
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                tabs.forEach { screen ->
                    val active = route == screen.route
                    val tint by animateColorAsState(if (active) colors.primary else colors.onSurfaceVariant,
                        tween(if (motion) Cinema.motion else 0), label = "tint")
                    val zoom = animateFloatAsState(if (active) 1f else .94f, tween(if (motion) Cinema.motion else 0), label = "zoom")
                    Column(Modifier.weight(1f).heightIn(min = 52.dp)
                        .selectable(active, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, role = Role.Tab) {
                            if (!active) {
                                if (view.context.getSharedPreferences("experience", 0).getBoolean("haptic", true))
                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                navController.openTab(screen.route)
                            }
                        }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                            screen.icon?.let { Icon(it, null, Modifier.size(Cinema.icon).graphicsLayer { scaleX = zoom.value; scaleY = zoom.value }, tint = if (active) colors.onPrimary else colors.onSurfaceVariant) }
                        }
                        Text(stringResource(screen.resourceId), color = tint,
                            style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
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
