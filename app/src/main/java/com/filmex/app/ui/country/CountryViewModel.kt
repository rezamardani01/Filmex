package com.filmex.app.ui.country

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmex.app.data.model.FilterType
import com.filmex.app.data.model.Poster
import com.filmex.app.data.repository.CountryPostersRepository
import com.filmex.app.data.repository.CountryRepository
import com.filmex.app.utils.LanguageUtils
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive

class CountryViewModel : ViewModel() {
    private val postersRepository = CountryPostersRepository()
    private val countryRepository = CountryRepository()
    
    var posters by mutableStateOf<List<Poster>>(emptyList())
        private set
    
    var countryName by mutableStateOf<String>("")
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
    
    var countryId by mutableStateOf<Int?>(null)
        private set
    
    var selectedFilterType by mutableStateOf(FilterType.DEFAULT)
        private set
    
    fun setCountryId(id: Int) {
        if (countryId != id) {
            countryId = id
            posters = emptyList()
            countryName = ""
            loadCountryName()
            refresh()
        }
    }
    
    fun selectFilterType(filterType: FilterType) {
        if (selectedFilterType != filterType) {
            posters = emptyList()
            selectedFilterType = filterType
            refresh()
        }
    }
    
    private fun loadCountryName() {
        viewModelScope.launch {
            try {
                val countries = countryRepository.getAllCountries()
                val country = countries.find { it.id == countryId }
                countryName = country?.title ?: "کشور"
            } catch (e: Exception) {
                countryName = "کشور"
            }
        }
    }
    
    private var pageJob: kotlinx.coroutines.Job? = null
    private var requestedPage = 0

    fun loadPosters(page: Int = 0) {
        val currentCountryId = countryId ?: return
        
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
                
                val newPosters = postersRepository.getPostersByCountry(currentCountryId, page, selectedFilterType)
                
                ensureActive()
                val filteredPosters = newPosters.filter { poster ->
                    LanguageUtils.shouldDisplayTitle(poster.title) &&
                        (poster.country.isEmpty() || poster.country.any { it.id == currentCountryId })
                }.sortedByDescending { it.isMovie() }
                
                // If we get fewer posters than expected, we've reached the end
                canLoadMore = filteredPosters.isNotEmpty()
                
                if (page == 0) {
                    posters = filteredPosters.distinctBy { it.type to it.id }
                } else {
                    val before = posters.size
                    posters = (posters + filteredPosters).distinctBy { it.type to it.id }
                    canLoadMore = posters.size > before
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
    
    fun loadMorePosters() {
        if (!isLoading && !isLoadingMore && canLoadMore) {
            loadPosters(currentPage + 1)
        }
    }
    
    fun retry() {
        loadPosters(requestedPage)
    }
    
    fun refresh() {
        loadPosters(0)
    }
}