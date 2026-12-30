package com.filmex.app.ui.movies

import androidx.lifecycle.SavedStateHandle
import com.filmex.app.data.model.Movie
import com.filmex.app.data.repository.MovieRepository
import com.filmex.app.ui.ArchiveViewModel

class MoviesViewModel(saved: SavedStateHandle) : ArchiveViewModel<Movie>(
    saved, MovieRepository()::getMovies,
    { if (it.isMovie()) it.toMovie() else null }, Movie::id, Movie::title
) {
    val movies get() = entries
}
