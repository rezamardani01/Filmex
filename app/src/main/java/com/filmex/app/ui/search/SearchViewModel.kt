package com.filmex.app.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmex.app.data.model.Country
import com.filmex.app.data.model.Poster
import com.filmex.app.data.repository.CountryRepository
import com.filmex.app.data.repository.SearchRepository
import com.filmex.app.utils.LanguageUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {
    private val repository = SearchRepository()
    private val countryRepository = CountryRepository()

    var searchResults by mutableStateOf<List<Poster>>(emptyList())
        private set

    var countries by mutableStateOf<List<Country>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var isCountriesLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var searchQuery by mutableStateOf("")
        private set

    // New state to track if a search has been performed
    var hasSearched by mutableStateOf(false)
        private set

    private var searchJob: Job? = null

    init {
        loadCountries()
    }

    private var submitted: String? = null
    var completedQuery by mutableStateOf<String?>(null)
        private set

    fun updateSearchQuery(query: String) {
        if (query.trim() == searchQuery.trim()) {
            searchQuery = query
            return
        }
        searchQuery = query
        submitted = null
        completedQuery = null
        searchJob?.cancel()
        searchResults = emptyList()
        errorMessage = null
        isLoading = false
        hasSearched = false
        if (query.isBlank()) return
        searchJob = viewModelScope.launch {
            delay(400)
            submit(query.trim())
        }
    }

    fun triggerSearch() {
        val query = searchQuery.trim()
        if (query.isEmpty() || query == submitted) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch { submit(query) }
    }

    private suspend fun submit(query: String) {
        submitted = query
        isLoading = true
        hasSearched = true
        errorMessage = null
        try {
            val result = repository.search(query)
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            searchResults = result.posters.filter { LanguageUtils.shouldDisplayTitle(it.title) }
            completedQuery = query
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            submitted = null
            errorMessage = "search"
        } finally {
            if (kotlinx.coroutines.currentCoroutineContext().isActive) isLoading = false
        }
    }

    fun loadCountries() {
        if (isCountriesLoading) return
        viewModelScope.launch {
            try {
                isCountriesLoading = true
                countryRepository.getAllCountries().takeIf { it.isNotEmpty() }?.let { countries = it }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            } finally {
                isCountriesLoading = false
            }
        }
    }

    fun clearSearch() = updateSearchQuery("")
}
