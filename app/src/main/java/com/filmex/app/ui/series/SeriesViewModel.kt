package com.filmex.app.ui.series

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmex.app.data.model.FilterType
import com.filmex.app.data.model.Genre
import com.filmex.app.data.model.Series
import com.filmex.app.data.repository.GenreRepository
import com.filmex.app.data.repository.SeriesRepository
import com.filmex.app.utils.LanguageUtils
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive

class SeriesViewModel : ViewModel() {
    private val repository = SeriesRepository()
    private val genreRepository = GenreRepository()
    
    var series by mutableStateOf<List<Series>>(emptyList())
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
        loadSeries()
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
        series = emptyList()
        selectedGenreId = genreId
        refresh()
    }
    
    fun selectFilterType(filterType: FilterType) {
        if (filterType == selectedFilterType) return
        series = emptyList()
        selectedFilterType = filterType
        refresh()
    }
    
    private var pageJob: kotlinx.coroutines.Job? = null
    private var requestedPage = 0

    fun loadSeries(page: Int = 0) {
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
                
                val newSeries = repository.getSeries(page, selectedGenreId, selectedFilterType)
                
                ensureActive()
                val filteredSeries = newSeries.filter { seriesItem ->
                    LanguageUtils.shouldDisplayTitle(seriesItem.title)
                }
                
                // If we get fewer series than expected, we've reached the end
                canLoadMore = filteredSeries.isNotEmpty()
                
                if (page == 0) {
                    series = filteredSeries.distinctBy { it.id }
                } else {
                    val previous = series
                    val merged = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        (previous + filteredSeries).distinctBy { it.type to it.id }
                    }
                    canLoadMore = merged.size > previous.size
                    series = merged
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
    
    fun loadMoreSeries() {
        if (!isLoading && !isLoadingMore && canLoadMore) {
            loadSeries(currentPage + 1)
        }
    }
    
    fun retry() {
        loadSeries(requestedPage)
    }
    
    fun refresh() {
        loadSeries(0)
    }
}