package com.filmex.app.ui.movies

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmex.app.data.model.FilterType
import com.filmex.app.data.model.Genre
import com.filmex.app.data.model.Movie
import com.filmex.app.data.repository.GenreRepository
import com.filmex.app.data.repository.MovieRepository
import com.filmex.app.utils.LanguageUtils
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive

class MoviesViewModel : ViewModel() {
    private val repository = MovieRepository()
    private val genreRepository = GenreRepository()
    
    var recent by mutableStateOf<List<Movie>>(emptyList())
        private set

    var movies by mutableStateOf<List<Movie>>(emptyList())
        private set
    
    var isLoading by mutableStateOf(false)
        private set
    
    var isLoadingMore by mutableStateOf(false)
        private set
    
    var errorMessage by mutableStateOf<String?>(null)
        private set
    
    var currentPage by mutableStateOf(0)
        private set
    
    var canLoadMore by mutableStateOf(true)
        private set
    
    var genres by mutableStateOf<List<Genre>>(emptyList())
        private set
    
    var selectedGenreId by mutableStateOf(0)
        private set
    
    var selectedFilterType by mutableStateOf(FilterType.DEFAULT)
        private set
    
    var genresLoading by mutableStateOf(false)
        private set

    init {
        loadGenres()
        loadMovies()
    }
    
    fun loadGenres() {
        if (genresLoading) return
        genresLoading = true
        viewModelScope.launch {
            try {
                genreRepository.getGenres().takeIf { it.isNotEmpty() }?.let { genres = it }
            } catch (_: Exception) {
                ensureActive() // The catalogue can still supply genres from individual titles.
            } finally {
                genresLoading = false
            }
        }
    }

    fun selectGenre(genreId: Int) {
        if (genreId == selectedGenreId) return
        movies = emptyList()
        selectedGenreId = genreId
        refresh()
    }
    
    fun selectFilterType(filterType: FilterType) {
        if (filterType == selectedFilterType) return
        movies = emptyList()
        selectedFilterType = filterType
        refresh()
    }
    
    private var pageJob: kotlinx.coroutines.Job? = null
    private var requestedPage = 0

    fun loadMovies(page: Int = 0) {
        pageJob?.cancel()
        requestedPage = page
        pageJob = viewModelScope.launch {
            isLoadingMore = false
            try {
                if (page == 0) {
                    isLoading = true
                } else {
                    isLoadingMore = true
                }
                errorMessage = null
                
                val newMovies = repository.getMovies(page, selectedGenreId, selectedFilterType)
                
                ensureActive()
                val filteredMovies = newMovies.filter { movie ->
                    LanguageUtils.shouldDisplayTitle(movie.title)
                }
                
                // If we get fewer movies than expected, we've reached the end
                canLoadMore = filteredMovies.isNotEmpty()
                
                if (page == 0) {
                    movies = filteredMovies.distinctBy { it.id }
                    if (selectedGenreId == 0 && selectedFilterType == FilterType.DEFAULT) recent = movies
                } else {
                    val previous = movies
                    val merged = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        (previous + filteredMovies).distinctBy { it.type to it.id }
                    }
                    canLoadMore = merged.size > previous.size
                    movies = merged
                }
                
                currentPage = page
            } catch (e: Exception) {
                ensureActive()
                errorMessage = e.message
            } finally {
                if (isActive) {
                    isLoading = false
                    isLoadingMore = false
                }
            }
        }
    }
    
    fun loadMoreMovies() {
        if (!isLoading && !isLoadingMore && canLoadMore) {
            loadMovies(currentPage + 1)
        }
    }
    
    fun retry() {
        loadMovies(requestedPage)
    }
    
    fun refresh() {
        loadMovies(0)
    }
}