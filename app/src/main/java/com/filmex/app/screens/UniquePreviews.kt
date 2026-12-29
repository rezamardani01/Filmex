package com.filmex.app.screens

// Resolve claims in visual order, independent of which HTTP request completes first.
internal fun <K, T> uniquePreviews(
    order: List<K>, candidates: Map<K, List<T>>, featured: List<T>, limit: Int = 12
): Map<K, Set<T>> {
    val used = featured.toMutableSet()
    return buildMap {
        for (key in order) {
            val row = candidates[key] ?: continue
            put(key, row.asSequence().filter { used.add(it) }.take(limit).toSet())
        }
    }
}
