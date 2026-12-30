package com.filmex.app.utils

import android.content.Context
import android.util.Log
import com.filmex.app.data.model.FavoriteGroup
import com.filmex.app.data.model.FavoriteItem
import com.filmex.app.data.model.Movie
import com.filmex.app.data.model.Series
import com.filmex.app.data.model.SubtitleSettings
import com.filmex.app.data.model.VideoPlayerSettings
import com.filmex.app.data.model.FontSettings
import com.filmex.app.data.model.WatchedEpisode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Date

object StorageUtils {
    private val writes = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val movies = android.util.LruCache<Int, Movie>(12)
    private val shows = android.util.LruCache<Int, Series>(12)
    private const val TAG = "StorageUtils"
    
    // A single writer owns each on-disk snapshot. Reads see edits immediately.
    private val favorites = jsonSnapshot<List<FavoriteItem>>("favorites.json", writes) { emptyList() }
    private val subtitles = jsonSnapshot<SubtitleSettings>("subtitle_settings.json", writes) {
        SubtitleSettings.getDefaultSettings(it)
    }
    private val player = jsonSnapshot<VideoPlayerSettings>("video_player_settings.json", writes) { VideoPlayerSettings.DEFAULT }
    private val font = jsonSnapshot<FontSettings>("font_settings.json", writes) { FontSettings.DEFAULT }
    private val groupsFile = jsonSnapshot<List<FavoriteGroup>>("favorite_groups.json", writes) {
        listOf(FavoriteGroup("default", it.getString(com.filmex.app.R.string.ui_favorites), isDefault = true))
    }

    private fun List<FavoriteGroup>.detached() = map {
        FavoriteGroup(it.id, it.name, it.isDefault, it.movieIds.toMutableList(), it.seriesIds.toMutableList())
    }

    fun saveFavorite(context: Context, favorite: FavoriteItem) = favorites.update(context) { entries ->
        listOf(favorite) + entries.filterNot { it.id == favorite.id && it.type == favorite.type }
    }

    fun removeFavorite(context: Context, id: Int, type: String) = favorites.update(context) { entries ->
        entries.filterNot { it.id == id && it.type == type }
    }

    fun clearAllFavorites(context: Context) = favorites.update(context) { emptyList() }

    fun isFavorite(context: Context, id: Int, type: String) =
        loadAllFavorites(context).any { it.id == id && it.type == type }

    @Volatile private var titlesChecked = false

    fun loadAllFavorites(context: Context): List<FavoriteItem> {
        if (!titlesChecked) {
            favorites.update(context) { list ->
                list.map { item ->
                    if (item.facts.originalTitle != null) item else {
                        val names = titlePair(item.title, item.description)
                        item.copy(title = names.display, facts = item.facts.copy(originalTitle = names.english))
                    }
                }
            }
            titlesChecked = true
        }
        return favorites.read(context)
    }

    fun saveFavoriteToDatabase(context: Context, favorite: FavoriteItem) {
        try {
            when (favorite.type) {
                "movie" -> {
                    // Convert FavoriteItem to Movie
                    val movie = Movie(
                        id = favorite.id,
                        type = favorite.type,
                        title = favorite.title,
                        description = favorite.description,
                        year = favorite.year,
                        imdb = favorite.imdb,
                        rating = favorite.rating,
                        duration = favorite.duration,
                        image = favorite.image,
                        cover = favorite.cover,
                        genres = favorite.genres,
                        sources = favorite.sources, // Include sources from favorites
                        country = favorite.country, trailer = favorite.trailer, facts = favorite.facts
                    )
                    saveMovieToFile(context, movie)
                }
                "series" -> {
                    // Convert FavoriteItem to Series
                    val series = Series(
                        id = favorite.id,
                        type = favorite.type,
                        title = favorite.title,
                        description = favorite.description,
                        year = favorite.year,
                        imdb = favorite.imdb,
                        rating = favorite.rating,
                        duration = favorite.duration,
                        image = favorite.image,
                        cover = favorite.cover,
                        genres = favorite.genres,
                        country = favorite.country, trailer = favorite.trailer, facts = favorite.facts
                    )
                    saveSeriesToFile(context, series)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving favorite to database")
        }
    }
    
    fun saveMovieToFile(context: Context, movie: Movie) {
        movies.put(movie.id, movie)
        val app = context.applicationContext
        writes.execute {
            clearAllMovies(app)
            try {
                val jsonString = Json.encodeToString(movie)
                val fileName = "movie_${movie.id}.json"
                val file = File(app.filesDir, fileName)
                file.writeText(jsonString)
            } catch (e: Exception) {
                Log.e(TAG, "Error saving movie to file")
            }
        }
    }

    fun loadMovieFromFile(context: Context, movieId: Int): Movie? {
        movies.get(movieId)?.let { return it }
        return try {
            val fileName = "movie_$movieId.json"
            val file = File(context.filesDir, fileName)
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<Movie>(jsonString).let { item ->
                    if (item.facts.originalTitle != null) item else {
                        val names = titlePair(item.title, item.description)
                        item.copy(title = names.display, facts = item.facts.copy(originalTitle = names.english))
                    }
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading movie from file")
            null
        }
    }
    
    /**
     * Delete all movie files from storage
     */
    fun clearAllMovies(context: Context) {
        try {
            val filesDir = context.filesDir
            val movieFiles = filesDir.listFiles { file ->
                file.name.startsWith("movie_") && file.name.endsWith(".json")
            }
            
            movieFiles?.forEach { file ->
                file.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing all movies")
        }
    }
    
    // Series functions
    fun saveSeriesToFile(context: Context, series: Series) {
        shows.put(series.id, series)
        val app = context.applicationContext
        writes.execute {
            clearAllSeries(app)
            try {
                val jsonString = Json.encodeToString(series)
                val fileName = "series_${series.id}.json"
                val file = File(app.filesDir, fileName)
                file.writeText(jsonString)
            } catch (e: Exception) {
                Log.e(TAG, "Error saving series to file")
            }
        }
    }

    fun loadSeriesFromFile(context: Context, seriesId: Int): Series? {
        shows.get(seriesId)?.let { return it }
        return try {
            val fileName = "series_$seriesId.json"
            val file = File(context.filesDir, fileName)
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<Series>(jsonString).let { item ->
                    if (item.facts.originalTitle != null) item else {
                        val names = titlePair(item.title, item.description)
                        item.copy(title = names.display, facts = item.facts.copy(originalTitle = names.english))
                    }
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading series from file")
            null
        }
    }
    
    /**
     * Delete all series files from storage
     */
    fun clearAllSeries(context: Context) {
        try {
            val filesDir = context.filesDir
            val seriesFiles = filesDir.listFiles { file ->
                file.name.startsWith("series_") && file.name.endsWith(".json")
            }
            
            seriesFiles?.forEach { file ->
                file.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing all series")
        }
    }
    
    // Group functions
    fun saveFavoriteGroup(context: Context, group: FavoriteGroup) = groupsFile.update(context) { groups ->
        (groups.filterNot { it.id == group.id } + group).detached()
    }

    fun removeFavoriteGroup(context: Context, groupId: String) = groupsFile.update(context) { groups ->
        groups.filterNot { it.id == groupId && !it.isDefault }
    }

    fun loadAllFavoriteGroups(context: Context) = groupsFile.read(context).detached()

    fun getDefaultGroup(context: Context): FavoriteGroup {
        val groups = loadAllFavoriteGroups(context)
        return groups.find { it.isDefault } ?: FavoriteGroup(id = "default", name = context.getString(com.filmex.app.R.string.ui_favorites), isDefault = true)
    }
    
    fun addFavoriteToGroup(context: Context, groupId: String, favoriteId: Int, type: String) =
        groupsFile.update(context) { groups ->
            groups.detached().also { copy ->
                copy.find { it.id == groupId }?.let {
                    if (type == "movie") it.addMovie(favoriteId) else if (type == "series") it.addSeries(favoriteId)
                }
            }
        }

    fun removeFavoriteFromGroup(context: Context, groupId: String, favoriteId: Int, type: String) =
        groupsFile.update(context) { groups ->
            groups.detached().also { copy ->
                copy.find { it.id == groupId }?.let {
                    if (type == "movie") it.removeMovie(favoriteId) else if (type == "series") it.removeSeries(favoriteId)
                }
            }
        }

    // New function to get all groups for a specific favorite
    fun getGroupsForFavorite(context: Context, favoriteId: Int, type: String): List<FavoriteGroup> {
        return try {
            val groups = loadAllFavoriteGroups(context)
            groups.filter { group ->
                if (type == "movie") {
                    group.containsMovie(favoriteId)
                } else if (type == "series") {
                    group.containsSeries(favoriteId)
                } else {
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting groups for favorite")
            emptyList()
        }
    }
    
    // New function to check if a favorite is in a specific group
    fun isFavoriteInGroup(context: Context, groupId: String, favoriteId: Int, type: String): Boolean {
        return try {
            val groups = loadAllFavoriteGroups(context)
            val group = groups.find { it.id == groupId }
            if (group != null) {
                if (type == "movie") {
                    group.containsMovie(favoriteId)
                } else if (type == "series") {
                    group.containsSeries(favoriteId)
                } else {
                    false
                }
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if favorite is in group")
            false
        }
    }
    
    fun getFavoritesInGroup(context: Context, groupId: String): List<FavoriteItem> {
        return try {
            val allFavorites = loadAllFavorites(context)
            val groups = loadAllFavoriteGroups(context)
            val group = groups.find { it.id == groupId }
            
            if (group != null) {
                val movieFavorites = allFavorites.filter { favorite ->
                    favorite.type == "movie" && group.movieIds.contains(favorite.id)
                }
                
                val seriesFavorites = allFavorites.filter { favorite ->
                    favorite.type == "series" && group.seriesIds.contains(favorite.id)
                }
                
                // Combine and sort by insertion order (newest first)
                (movieFavorites + seriesFavorites).sortedByDescending { favorite ->
                    // We don't have timestamps, so we'll just return them as is
                    favorite.id
                }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting favorites in group")
            emptyList()
        }
    }
    
    fun saveSubtitleSettings(context: Context, settings: SubtitleSettings) = subtitles.update(context) { settings }
    fun loadSubtitleSettings(context: Context) = subtitles.read(context)
    fun saveVideoPlayerSettings(context: Context, settings: VideoPlayerSettings) = player.update(context) { settings }
    fun loadVideoPlayerSettings(context: Context) = player.read(context)
    fun saveFontSettings(context: Context, settings: FontSettings) = font.update(context) { settings }
    fun loadFontSettings(context: Context) = font.read(context)

    // Welcome screen state functions
    fun saveWelcomeCompleted(context: Context) {
        try {
            val file = File(context.filesDir, "welcome_completed.flag")
            file.writeText("completed")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving welcome completed state")
        }
    }
    
    fun isWelcomeCompleted(context: Context): Boolean {
        return try {
            val file = File(context.filesDir, "welcome_completed.flag")
            file.exists()
        } catch (e: Exception) {
            Log.e(TAG, "Error checking welcome completed state")
            false
        }
    }
    
    // Watched episodes functions
    @Synchronized
    fun saveWatchedEpisode(context: Context, watchedEpisode: WatchedEpisode) {
        try {
            val watchedEpisodes = loadAllWatchedEpisodes(context).toMutableList()
            
            // Remove existing entry for the same episode if it exists
            watchedEpisodes.removeAll { 
                it.seriesId == watchedEpisode.seriesId && 
                it.seasonId == watchedEpisode.seasonId && 
                it.episodeId == watchedEpisode.episodeId 
            }
            
            // Add the new watched episode
            watchedEpisodes.add(watchedEpisode)
            
            // Save all watched episodes to a single file
            val jsonString = Json.encodeToString(watchedEpisodes)
            val file = File(context.filesDir, "watched_episodes.json")
            file.writeText(jsonString)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving watched episode")
        }
    }
    
    @Synchronized
    fun removeWatchedEpisode(context: Context, seriesId: Int, seasonId: Int, episodeId: Int) {
        try {
            val watchedEpisodes = loadAllWatchedEpisodes(context).toMutableList()
            
            // Remove the watched episode with matching ids
            watchedEpisodes.removeAll { 
                it.seriesId == seriesId && 
                it.seasonId == seasonId && 
                it.episodeId == episodeId 
            }
            
            // Save updated watched episodes list
            val jsonString = Json.encodeToString(watchedEpisodes)
            val file = File(context.filesDir, "watched_episodes.json")
            file.writeText(jsonString)
        } catch (e: Exception) {
            Log.e(TAG, "Error removing watched episode")
        }
    }
    
    fun isEpisodeWatched(context: Context, seriesId: Int, seasonId: Int, episodeId: Int): Boolean {
        return try {
            val watchedEpisodes = loadAllWatchedEpisodes(context)
            watchedEpisodes.any { 
                it.seriesId == seriesId && 
                it.seasonId == seasonId && 
                it.episodeId == episodeId 
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if episode is watched")
            false
        }
    }
    
    @Synchronized
    fun loadAllWatchedEpisodes(context: Context): List<WatchedEpisode> {
        return try {
            val file = File(context.filesDir, "watched_episodes.json")
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<List<WatchedEpisode>>(jsonString)
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading all watched episodes")
            emptyList()
        }
    }
    
    @Synchronized
    fun clearAllWatchedEpisodes(context: Context) {
        try {
            val file = File(context.filesDir, "watched_episodes.json")
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing all watched episodes")
        }
    }
}