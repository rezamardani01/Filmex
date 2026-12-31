package com.filmex.app.ui.series

import androidx.lifecycle.SavedStateHandle
import com.filmex.app.data.model.Series
import com.filmex.app.data.repository.SeriesRepository
import com.filmex.app.ui.ArchiveViewModel

class SeriesViewModel(saved: SavedStateHandle) : ArchiveViewModel<Series>(
    saved, SeriesRepository()::getSeries,
    { if (it.isSeries()) it.toSeries() else null }, Series::id, Series::title
) {
    val series get() = entries
}
