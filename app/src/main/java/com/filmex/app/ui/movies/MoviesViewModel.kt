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
    
    init {
        loadGenres()
        loadMovies()
    }
    
    fun loadGenres() {
        viewModelScope.launch {
            try {
                genres = genreRepository.getGenres()
            } catch (e: Exception) {
                errorMessage = e.message
            }
        }
    }
    
    fun selectGenre(genreId: Int) {
        if (genreId == selectedGenreId) return
        selectedGenreId = genreId
        refresh()
    }
    
    fun selectFilterType(filterType: FilterType) {
        if (filterType == selectedFilterType) return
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
                } else {
                    movies = (movies + filteredMovies).distinctBy { it.type to it.id }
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