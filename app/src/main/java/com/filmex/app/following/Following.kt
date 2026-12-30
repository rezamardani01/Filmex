package com.filmex.app.following

import com.filmex.app.WatchPoint
import com.filmex.app.data.model.*
import kotlinx.serialization.Serializable

@Serializable
internal data class Chapter(val season: Int, val episode: Int, val seasonNumber: Int, val number: Int) {
    val key get() = season to episode
}

// Titles can be edited. Only IDs establish identity, numbers are presentation metadata.
private fun ordinal(title: String, fallback: Int): Int {
    val value = Regex("""(?:فصل|قسمت|season|episode|^)\s*([۰-۹٠-٩0-9]{1,5})(?:\D|$)""", RegexOption.IGNORE_CASE)
        .find(title.trim())?.groupValues?.get(1) ?: return fallback
    return value.map { it.digitToInt() }.joinToString("").toIntOrNull()?.takeIf { it > 0 } ?: fallback
}

internal fun chapters(seasons: List<Season>): List<Chapter>? {
    if (seasons.isEmpty() || seasons.distinctBy { it.id }.size != seasons.size) return null
    val result = mutableListOf<Chapter>()
    seasons.forEachIndexed { index, season ->
        if (season.id <= 0 || season.episodes.isEmpty()) return null
        val number = ordinal(season.title, index+1)
        season.episodes.forEachIndexed { i, episode ->
            if (episode.id <= 0) return null
            result.add(Chapter(season.id, episode.id, number, ordinal(episode.title, i+1)))
        }
    }
    if (result.distinctBy { it.key }.size != result.size) return null
    return result.sortedWith(compareBy(Chapter::seasonNumber, Chapter::number))
}

@Serializable
internal data class Subscription(
    val series: Series, val archive: List<Chapter>, val checked: Long,
    val alerts: Boolean = true, val unseen: List<Chapter> = emptyList(),
    val followed: Long = System.currentTimeMillis()
) {
    fun refresh(fresh: List<Chapter>, time: Long): Pair<Subscription, List<Chapter>>? {
        val known = archive.mapTo(hashSetOf()) { it.key }
        val present = fresh.mapTo(hashSetOf()) { it.key }
        if (fresh.isEmpty() || !present.containsAll(known) || fresh.size != present.size) return null
        val added = if (known.isEmpty()) emptyList() else fresh.filterNot { it.key in known }
        return copy(archive = fresh, checked = time, unseen = unseen + added) to added
    }
}

internal data class SeriesProgress(
    val show: Subscription, val count: Int, val last: Chapter?, val next: Chapter?
) {
    val total get() = show.archive.size
    val complete get() = total > 0 && count == total
    val fraction get() = count.toFloat() / total.coerceAtLeast(1)
}

internal fun Subscription.progress(watched: List<WatchedEpisode>, partial: List<WatchPoint>): SeriesProgress {
    val chapters = archive.associateBy { it.key }
    val done = watched.filter { it.seriesId == series.id && chapters.containsKey(it.seasonId to it.episodeId) }
    val seen = done.mapTo(hashSetOf()) { it.seasonId to it.episodeId }
    val recent = done.maxByOrNull { it.watchedAt }
    val resume = partial.filter { it.id == series.id && it.resumable &&
        (it.season to it.episode) !in seen && chapters.containsKey(it.season to it.episode) }.maxByOrNull { it.updated }
    val current = resume?.let { chapters[it.season to it.episode] }
    val last = if (resume != null && (recent == null || resume.updated > recent.watchedAt)) current
        else recent?.let { chapters[it.seasonId to it.episodeId] }
    val next = current ?: archive.drop(archive.indexOf(last) + 1).firstOrNull { it.key !in seen }
        ?: archive.firstOrNull { it.key !in seen }
    return SeriesProgress(this, seen.size, last, next)
}
