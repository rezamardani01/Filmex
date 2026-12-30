package com.filmex.app.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import com.filmex.app.components.Cinema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.filmex.app.screens.AboutScreen
import com.filmex.app.screens.MoviesScreen
import com.filmex.app.screens.SearchScreen
import com.filmex.app.screens.SeriesScreen
import com.filmex.app.screens.SettingsScreen
import com.filmex.app.screens.SingleMovieScreen
import com.filmex.app.screens.SingleSeriesScreen
import com.filmex.app.screens.SplashScreen
import com.filmex.app.screens.FavoritesScreen
import com.filmex.app.screens.CountryScreen
import com.filmex.app.ui.movies.MoviesViewModel
import com.filmex.app.ui.search.SearchViewModel
import com.filmex.app.ui.series.SeriesViewModel
import com.filmex.app.ui.country.CountryViewModel
import com.filmex.app.ui.theme.ThemeSettings
import com.filmex.app.ui.theme.ThemeManager
import com.filmex.app.data.model.FontSettings // Add this import
import androidx.compose.ui.platform.LocalContext

@Composable
fun AppNavigation(
    navController: NavHostController,
    onThemeSettingsChanged: (ThemeSettings) -> Unit = {},
    onFontSettingsChanged: (FontSettings) -> Unit = {} // Add this parameter
) {
    // Create ViewModels here to preserve their state across navigation
    val book = viewModel<com.filmex.app.screens.ShelfBook>()
    val moviesViewModel = viewModel<MoviesViewModel>()
    val seriesViewModel = viewModel<SeriesViewModel>()
    val searchViewModel = viewModel<SearchViewModel>()
    val countryViewModel = viewModel<CountryViewModel>()
    
    com.filmex.app.screens.SyncCatalog(book, moviesViewModel, seriesViewModel, searchViewModel)
    val motion = com.filmex.app.ui.theme.LocalMotion.current
    val tabs = androidx.compose.runtime.remember { AppScreens.screens.map { it.route } }
    NavHost(
        navController = navController,
        enterTransition = {
            val from = tabs.indexOf(initialState.destination.route.orEmpty())
            val to = tabs.indexOf(targetState.destination.route.orEmpty())
            val tab = from >= 0 && to >= 0
            val ms = if (!motion) 0 else if (tab) Cinema.tab else Cinema.enter
            fadeIn(tween(ms)) + slideInHorizontally(tween(ms)) {
                if (!tab) -it / 12 else if (to > from) -it / 24 else it / 24
            }
        },
        exitTransition = {
            val tab = initialState.destination.route.orEmpty() in tabs && targetState.destination.route.orEmpty() in tabs
            val ms = if (!motion) 0 else if (tab) Cinema.tab else Cinema.exit
            if (tab) fadeOut(tween(ms)) else fadeOut(tween(ms)) + slideOutHorizontally(tween(ms)) { it / 18 }
        },
        popEnterTransition = { fadeIn(tween(if (motion) Cinema.enter else 0)) +
            slideInHorizontally(tween(if (motion) Cinema.enter else 0)) { it / 18 } },
        popExitTransition = { fadeOut(tween(if (motion) Cinema.exit else 0)) +
            slideOutHorizontally(tween(if (motion) Cinema.exit else 0)) { -it / 12 } },
        startDestination = AppScreens.Splash.route
    ) {
        composable(route = AppScreens.Splash.route) {
            SplashScreen(
                onTimeout = {
                    navController.navigate(AppScreens.Home.route) {
                        popUpTo(AppScreens.Splash.route) { inclusive = true }
                        // Prevent re-adding splash to back stack
                        launchSingleTop = true
                    }
                }
            )
        }
        
        composable(route = AppScreens.Home.route) {
            com.filmex.app.screens.HomeScreen(moviesViewModel, seriesViewModel, navController, searchViewModel, book)
        }
        composable("collection") { entry ->
            val key = androidx.compose.runtime.remember(entry) {
                entry.savedStateHandle.get<com.filmex.app.screens.Shelf>("shelf")
                    ?: navController.previousBackStackEntry?.savedStateHandle?.get<com.filmex.app.screens.Shelf>("shelf")
            }
            if (key != null) {
                entry.savedStateHandle["shelf"] = key
                com.filmex.app.screens.CollectionScreen(key, book, navController)
            }
        }
        composable(route = AppScreens.Movies.route) {
            MoviesScreen(viewModel = moviesViewModel, navController = navController, knownGenres = book.catalog.genres, countries = book.catalog.countries)
        }
        composable(route = com.filmex.app.following.SERIES_ROUTE) {
            com.filmex.app.following.SeriesLibrary(navController)
        }
        composable(route = AppScreens.Series.route) {
            SeriesScreen(viewModel = seriesViewModel, navController = navController, knownGenres = book.catalog.genres, countries = book.catalog.countries)
        }
        composable(route = AppScreens.Genres.route) {
            com.filmex.app.screens.GenreBrowser(moviesViewModel, seriesViewModel, navController, book)
        }
        composable(route = AppScreens.Search.route) {
            SearchScreen(viewModel = searchViewModel, navController = navController)
        }
        composable("downloads") { com.filmex.app.screens.Downloads() }
        composable(route = AppScreens.Settings.route) {
            SettingsScreen(onThemeSettingsChanged, onFontSettingsChanged, navController) // Pass font settings callback
        }
        composable(route = AppScreens.Favorites.route) {
            FavoritesScreen(navController)
        }
        composable(route = AppScreens.About.route) {
            AboutScreen(navController)
        }
        composable(
            route = AppScreens.SingleMovie.route,
            arguments = listOf(navArgument("movieId") { defaultValue = "0" })
        ) { backStackEntry ->            
            val movieId = backStackEntry.arguments?.getString("movieId")?.toIntOrNull() ?: 0
            SingleMovieScreen(movieId = movieId, navController = navController, candidates = moviesViewModel.movies)
        }
        composable(
            route = AppScreens.SingleSeries.route,
            arguments = listOf(navArgument("seriesId") { defaultValue = "0" })
        ) { backStackEntry ->
            val seriesId = backStackEntry.arguments?.getString("seriesId")?.toIntOrNull() ?: 0
            SingleSeriesScreen(seriesId = seriesId, navController = navController)
        }
        composable(
            route = AppScreens.Country.route,
            arguments = listOf(navArgument("countryId") { defaultValue = "0" })
        ) { backStackEntry ->
            val countryId = backStackEntry.arguments?.getString("countryId")?.toIntOrNull() ?: 0
            CountryScreen(countryId = countryId, viewModel = countryViewModel, navController = navController)
        }
    }
}