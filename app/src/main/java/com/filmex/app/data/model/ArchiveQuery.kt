package com.filmex.app.data.model

data class ArchiveQuery(
    val genreId: Int = 0,
    val server: FilterType = FilterType.DEFAULT,
    val filters: Refinement = Refinement()
) : java.io.Serializable {
    val countryId get() = filters.countryId
    val manualPaging get() = filters != Refinement()
    fun samePageSet(other: ArchiveQuery) =
        genreId == other.genreId && server == other.server && countryId == other.countryId
}
