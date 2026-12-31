package com.filmex.app.ui.series

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmex.app.data.model.Season
import com.filmex.app.data.repository.SeasonsRepository
import kotlinx.coroutines.*

class SeasonsViewModel : ViewModel() {
    private val repository = SeasonsRepository()
    
    var seasons by mutableStateOf<List<Season>>(emptyList())
        private set
    
    var isLoading by mutableStateOf(false)
        private set
    
    var errorMessage by mutableStateOf<String?>(null)
        private set
    
    private var job: Job? = null
    private var activeId: Int? = null

    fun loadSeasons(seriesId: Int) {
        if (activeId == seriesId && (job?.isActive == true || seasons.isNotEmpty())) return
        job?.cancel()
        activeId = seriesId
        seasons = emptyList()
        job = viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null
                
                val result = repository.getSeasons(seriesId, strict = true)
                ensureActive()
                seasons = result
            } catch (e: Exception) {
                ensureActive()
                errorMessage = e.message
            } finally {
                if (isActive) isLoading = false
            }
        }
    }
}