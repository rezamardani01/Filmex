package com.filmex.app

import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.flow.first

import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.filmex.app.navigation.AppNavigation
import com.filmex.app.navigation.AppScreens
import com.filmex.app.navigation.FilmexBottomNavigation
import com.filmex.app.navigation.LocalFooter
import com.filmex.app.navigation.recordForFooter
import com.filmex.app.navigation.navigationGlass
import com.filmex.app.navigation.SidebarNavigation
import com.filmex.app.ui.theme.FilmexTheme
import com.filmex.app.ui.theme.ThemeManager
import com.filmex.app.ui.theme.ThemeSettings
import com.filmex.app.utils.StorageUtils
import com.filmex.app.data.model.FontSettings
import com.filmex.app.utils.DeviceUtils

class MainActivity : ComponentActivity() {
    internal var notificationSeries by androidx.compose.runtime.mutableStateOf<Int?>(null)
        private set

    private fun acceptSeries(value: android.content.Intent?) {
        val key = com.filmex.app.following.SERIES_TARGET
        notificationSeries = value?.getIntExtra(key,0)?.takeIf { it > 0 }
        value?.removeExtra(key)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        acceptSeries(intent)
    }

    internal fun consumedSeries() { notificationSeries = null }

    override fun onStart() {
        super.onStart()
        com.filmex.app.following.SeriesFeed.enter(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val launch = installSplashScreen()
        super.onCreate(savedInstanceState)
        acceptSeries(intent)
        launch.setOnExitAnimationListener { splash ->
            splash.view.animate().alpha(0f).setDuration(180L).withEndAction { splash.remove() }.start()
        }
        // Only use edge-to-edge on supported versions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            enableEdgeToEdge()
        }
        
        setContent {
            MainApp()
        }
    }
}

@Composable
fun MainApp() {
    val themeManager = com.filmex.app.ui.theme.rememberThemeManager()
    var themeSettings by remember { mutableStateOf(themeManager.loadThemeSettings()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var fontSettings by remember { mutableStateOf(StorageUtils.loadFontSettings(context)) }
    
    FilmexTheme(themeSettings, fontSettings) {
        MainScreen(
            onThemeSettingsChanged = { themeSettings = it },
            onFontSettingsChanged = { fontSettings = it }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onThemeSettingsChanged: (ThemeSettings) -> Unit = {},
    onFontSettingsChanged: (FontSettings) -> Unit = {}
) {
    val navController = rememberNavController()
    val configuration = LocalConfiguration.current
    val isTv = configuration.screenWidthDp >= 840 || DeviceUtils.isTv(androidx.compose.ui.platform.LocalContext.current)
    
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val host = androidx.activity.compose.LocalActivity.current as? MainActivity
    val target = host?.notificationSeries
    LaunchedEffect(target, currentBackStackEntry) {
        val entry = currentBackStackEntry ?: return@LaunchedEffect
        if (host == null || target == null || currentRoute == AppScreens.Splash.route) return@LaunchedEffect
        // An alert can arrive over the notification shade or during a NavHost transition.
        // Wait for this destination to be active before pushing a new back stack entry.
        val show = com.filmex.app.following.SeriesFeed.read(host.applicationContext).shows[target]
        val active = entry.lifecycle.currentStateFlow.first {
            it == Lifecycle.State.RESUMED || it == Lifecycle.State.DESTROYED
        }
        if (active != Lifecycle.State.RESUMED || navController.currentBackStackEntry !== entry ||
            host.notificationSeries != target) return@LaunchedEffect
        host.consumedSeries()
        if (show != null && entry.arguments?.getString("seriesId")?.toIntOrNull() != target) {
            navController.navigate("single_series/$target") { launchSingleTop = true }
        }
    }

    // Find the current screen, including the SingleMovie and SingleSeries screens
    val currentScreen = when {
        currentRoute?.startsWith("single_movie") == true -> AppScreens.SingleMovie
        currentRoute?.startsWith("single_series") == true -> AppScreens.SingleSeries
        currentRoute?.startsWith("country") == true -> AppScreens.Country
        currentRoute == "collection" -> AppScreens.Country
        currentRoute == "favorites" -> AppScreens.Favorites
        currentRoute == "about" -> AppScreens.About
        else -> AppScreens.screens.find { it.route == currentRoute } ?: AppScreens.Movies
    }
    
    // System UI controller for edge-to-edge support
    val systemUiController = rememberSystemUiController()
    val useDarkIcons = androidx.compose.material3.MaterialTheme.colorScheme.background.luminance() > .5f
    
    LaunchedEffect(useDarkIcons) {
        systemUiController.setStatusBarColor(
            color = androidx.compose.ui.graphics.Color.Transparent,
            darkIcons = useDarkIcons
        )
        systemUiController.setNavigationBarColor(
            color = androidx.compose.ui.graphics.Color.Transparent,
            darkIcons = useDarkIcons
        )
    }
    
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val saved by androidx.compose.runtime.produceState(emptySet<Pair<String, Int>>(), currentRoute) {
        if (currentScreen.showBottomBar && currentRoute != "splash") {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                StorageUtils.loadAllFavorites(app).map { it.type to it.id }.toSet()
            }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(com.filmex.app.screens.LocalSaved provides saved) {
    val glass = navigationGlass(!isTv && currentRoute in listOf("home","movies","series","genres","settings"))
    // Without backdrop sampling there is no need to compose, load or draw posters behind
    // the footer. Keep this decision independent of the transient scroll state.
    val behindNav = glass != null
    com.filmex.app.updates.UpdateHost(currentRoute) { backdrop ->
    Scaffold(
        modifier = Modifier.fillMaxSize().then(backdrop),
        bottomBar = {
            // Only show bottom bar if the current screen requires it and we're not on splash
            // and we're not on TV (TV uses sidebar instead)
            if (currentRoute != null && !isTv && currentScreen.showBottomBar && currentRoute != AppScreens.Splash.route) {
                FilmexBottomNavigation(navController, glass)
            }
        }
    ) { innerPadding ->
        val launch = currentRoute == null || currentRoute == AppScreens.Splash.route
        val frame = when {
            launch -> Modifier.fillMaxSize()
            behindNav -> Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()).recordForFooter(glass)
            else -> Modifier.fillMaxSize().padding(innerPadding)
        }
        Row(frame) {
            if (!launch && isTv && currentScreen.showSidebar) SidebarNavigation(navController)
            Box(Modifier.weight(1f).then(if (!launch && isTv) Modifier.padding(16.dp) else Modifier)) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalFooter provides if (behindNav) innerPadding.calculateBottomPadding() else 0.dp,
                    com.filmex.app.components.LocalDownloads provides { navController.navigate("downloads") { launchSingleTop = true } }
                ) { AppNavigation(navController, onThemeSettingsChanged, onFontSettingsChanged) }
            }
        }
    }
    }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    val themeManager = com.filmex.app.ui.theme.rememberThemeManager()
    val themeSettings = themeManager.loadThemeSettings()
    
    FilmexTheme(themeSettings) {
        MainScreen()
    }
}