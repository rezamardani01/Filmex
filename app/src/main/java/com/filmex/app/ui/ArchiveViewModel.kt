package com.filmex.app.ui

import androidx.compose.runtime.*
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmex.app.catalogMatch
import com.filmex.app.data.model.*
import com.filmex.app.data.repository.CountryPostersRepository
import com.filmex.app.data.repository.GenreRepository
import com.filmex.app.utils.LanguageUtils
import kotlinx.coroutines.*

/** Both archives use the same request lifecycle. Each navigation entry owns its own query. */
abstract class ArchiveViewModel<T>(
    private val saved: SavedStateHandle,
    private val fetch: suspend (Int, Int, FilterType) -> List<T>,
    private val convert: (Poster) -> T?,
    private val id: (T) -> Int,
    private val title: (T) -> String
) : ViewModel() {
    private val genreRepository = GenreRepository()
    private val regions by lazy { CountryPostersRepository() }
    private var pageJob: Job? = null
    private var requestedPage = 0
    var query by mutableStateOf(saved.get<ArchiveQuery>("query") ?: ArchiveQuery())
        private set
    val selectedGenreId get() = query.genreId
    val selectedFilterType get() = query.server

    protected var entries by mutableStateOf<List<T>>(emptyList())
        private set
    var recent by mutableStateOf<List<T>>(emptyList())
        private set
    var genres by mutableStateOf<List<Genre>>(emptyList())
        private set
    var currentPage by mutableIntStateOf(0)
        private set
    var canLoadMore by mutableStateOf(true)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var isLoadingMore by mutableStateOf(false)
        private set
    var genresLoading by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        loadGenres()
        refresh()
    }

    fun loadGenres() {
        if (genresLoading) return
        genresLoading = true
        viewModelScope.launch {
            try {
                genreRepository.getGenres().takeIf { it.isNotEmpty() }?.let { genres = it }
            } catch (_: Exception) {
                ensureActive() // Catalog also has cached and per-title tags.
            } finally {
                genresLoading = false
            }
        }
    }

    fun selectGenre(id: Int) = select(ArchiveQuery(genreId = id))

    fun select(next: ArchiveQuery) {
        val reload = !query.samePageSet(next)
        query = next
        saved["query"] = next
        if (!reload) return
        entries = emptyList()
        currentPage = 0
        canLoadMore = true
        refresh()
    }

    fun retry() = load(requestedPage)
    fun refresh() = load(0)
    fun nextPage() {
        if (canLoadMore && !isLoading && !isLoadingMore && errorMessage == null) load(currentPage + 1)
    }

    private fun load(page: Int) {
        pageJob?.cancel()
        requestedPage = page
        val request = query
        pageJob = viewModelScope.launch {
            isLoading = page == 0
            isLoadingMore = !isLoading
            errorMessage = null
            try {
                val previous = if (page == 0) emptyList() else entries
                val (merged, more) = withContext(Dispatchers.Default) {
                    // Country pages mix movies and series. An empty intersection isn't the end.
                    val mixed = if (request.countryId == 0) null
                        else regions.getPostersByCountry(request.countryId, page, request.server)
                    val rows = mixed?.filter { p ->
                        p.country.any { it.id == request.countryId } &&
                            catalogMatch(p.id, p.type, p.title, request.genreId, p.genres)
                    }?.mapNotNull(convert) ?: fetch(page, request.genreId, request.server)
                    val result = (previous + rows.filter { LanguageUtils.shouldDisplayTitle(title(it)) }).distinctBy(id)
                    result to (mixed?.isNotEmpty() ?: (result.size > previous.size))
                }
                ensureActive()
                entries = merged
                if (page == 0 && request.samePageSet(ArchiveQuery())) recent = merged
                canLoadMore = more
                currentPage = page
            } catch (e: Exception) {
                ensureActive()
                errorMessage = e.message.orEmpty()
            } finally {
                if (isActive) {
                    isLoading = false
                    isLoadingMore = false
                }
            }
        }
    }
}
