package com.filmex.app.data.model

enum class Order { ORIGINAL, NEWEST, OLDEST, HIGHEST, LOWEST, AZ, ZA, PERSIAN, PERSIAN_DESC, ENGLISH, ENGLISH_DESC, SHORT, LONG }

data class Refinement(
    val kind: String = "",
    val genres: Set<String> = emptySet(),
    val country: String = "",
    val quality: String = "",
    val firstYear: Int = 0,
    val lastYear: Int = 0,
    val minScore: Float = 0f,
    val maxScore: Float = 10f,
    val order: Order = Order.ORIGINAL,
    val minMinutes: Int = 0, val maxMinutes: Int = 0,
    val audio: String = "",
    val height: Int = 0,
    val countryId: Int = 0
) : java.io.Serializable {
    fun filter(input: List<Movie>): List<Movie> {
        val matches = input.filter { m ->
            (kind.isEmpty() || kind == m.type) &&
                (countryId == 0 || m.country.any { it.id == countryId }) &&
                (audio.isEmpty() || audio in m.audioLabels()) &&
                (height == 0 || height in m.heights()) &&
                ((minMinutes == 0 && maxMinutes == 0) || m.runtimeMinutes()?.let {
                    it >= minMinutes && (maxMinutes == 0 || it <= maxMinutes)
                } == true) &&
                (country.isEmpty() || m.country.any { it.title == country }) &&
                (quality.isEmpty() || m.sources.any { it.qualityLabel == quality }) &&
                genres.all { name -> m.genres.any { normalizedTag(it.title) == normalizedTag(name) } } &&
                (firstYear == 0 || m.year >= firstYear) &&
                (lastYear == 0 || m.year in 1..lastYear) &&
                ((minScore == 0f && maxScore == 10f) ||
                    (m.imdb in 0.01..10.0 && m.imdb >= minScore.toDouble() && m.imdb <= maxScore.toDouble()))
        }
        return when (order) {
            Order.ORIGINAL -> matches
            Order.NEWEST -> matches.sortedByDescending { it.year }
            Order.OLDEST -> matches.sortedBy { if (it.year > 0) it.year else Int.MAX_VALUE }
            Order.HIGHEST -> matches.sortedByDescending { it.imdb }
            Order.LOWEST -> matches.sortedBy { if (it.imdb > 0) it.imdb else Double.MAX_VALUE }
            Order.AZ -> matches.sortedBy { it.title.lowercase() }
            Order.ZA -> matches.sortedByDescending { it.title.lowercase() }
            Order.SHORT -> matches.sortedBy { it.runtimeMinutes() ?: Int.MAX_VALUE }
            Order.LONG -> matches.sortedByDescending { it.runtimeMinutes() ?: 0 }
            Order.PERSIAN, Order.PERSIAN_DESC, Order.ENGLISH, Order.ENGLISH_DESC -> {
                val fa = order == Order.PERSIAN || order == Order.PERSIAN_DESC
                val reverse = order == Order.PERSIAN_DESC || order == Order.ENGLISH_DESC
                val collator = java.text.Collator.getInstance(java.util.Locale(if (fa) "fa" else "en"))
                collator.strength = java.text.Collator.PRIMARY
                matches.map { it to it.sortName(fa) }.sortedWith { a,b ->
                    val left = a.second
                    val right = b.second
                    when {
                        left == null -> if (right == null) 0 else 1
                        right == null -> -1
                        reverse -> collator.compare(right,left)
                        else -> collator.compare(left,right)
                    }
                }.map { it.first }
            }
        }
    }
}

private fun String.ascii() = map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
private val minutesPattern = Regex("""^(\d{1,4})\s*(?:min(?:utes?)?|دقیقه)?$""",RegexOption.IGNORE_CASE)
private val clockPattern = Regex("""^(\d{1,2}):([0-5]\d)(?::[0-5]\d)?$""")
private val qualityPattern = Regex("""(?i)(?<!\d)(480|720|1080|2160|4k)(?:p)?(?!\d)""")
private val english = Regex("[a-zA-Z]")

// Some promotional entries are tagged as movies across several genres and rated
// at the maximum. Keep incomplete movie records when there is any film evidence.
// Series always load their playable sources separately from the seasons endpoint.
internal fun Movie.isCatalogTitle(): Boolean =
    type != "movie" || imdb != 10.0 || genres.size < 2 ||
        sources.any { it.url.isNotBlank() && !it.url.equals("null", ignoreCase = true) } ||
        !trailer.isNullOrBlank() || !facts.originalTitle.isNullOrBlank() || runtimeMinutes() != null

internal fun Movie.runtimeMinutes(): Int? {
    if (type != "movie") return null // The series field contains season counts.
    val text = duration?.trim()?.ascii() ?: return null
    val found = minutesPattern.matchEntire(text)?.groupValues?.get(1)?.toIntOrNull()
        ?: clockPattern.matchEntire(text)?.let { it.groupValues[1].toInt()*60 + it.groupValues[2].toInt() }
    return found?.takeIf { it in 1..1440 }
}
internal fun Movie.sortName(fa: Boolean): String? = if (fa) {
    title.trim().replace("ي","ی").replace("ك","ک").takeIf { t -> t.any { it in 'آ'..'ی' && it.isLetter() } }
} else listOfNotNull(facts.originalTitle, title).firstOrNull { english.containsMatchIn(it) }

internal fun Movie.heights() = sources.mapNotNull { source ->
    qualityPattern.find(source.qualityLabel.ascii())?.groupValues?.get(1)?.let { it.toIntOrNull() ?: 2160 }
}.toSet()

internal fun Movie.audioLabels() = buildSet {
    sources.forEach {
        val label = it.quality.replace("‌","").replace(" ","")
        if ("دوبلهفارسی" in label) add("دوبله فارسی")
        if ("زباناصلی" in label) add("زبان اصلی")
        if ("زیرنویسفارسی" in label) add("زیرنویس فارسی")
    }
}
