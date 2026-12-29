package com.filmex.app.utils

private val markupBreak = Regex("""(?i)<(?:br\s*/?|/?p|/?div|/?li)\b[^>]*>""")
private val markup = Regex("<[^>]+>")
private val heading = Regex(
    """(?i)(?:^|[\s|•▪🔹🎬📌])(?:خلاصه(?:[ یٔ‌]*(?:داستان|فیلم|سریال|انیمه))?|داستان فیلم|داستان سریال|درباره داستان|synopsis|plot|storyline|overview)\s*(?:[:：]|[-–]|\n)"""
)
private val metadata = Regex(
    """(?i)(?:^|[\s|•▪🔹🎬📌])(?:نام(?: اصلی| پارسی| فارسی| انگلیسی)?(?: فیلم| سریال| انیمه| اثر)?|عنوان(?: اصلی| پارسی| فارسی| انگلیسی| فیلم| سریال)?|ژانر(?:ها)?|محصول(?: کشور)?|کشور(?: سازنده)?|سال(?: ساخت| تولید| انتشار)?|تاریخ انتشار|کیفیت|مدت(?: زمان)?|زبان(?: اصلی)?|زیرنویس|دوبله|امتیاز(?: imdb)?|رده سنی|وضعیت(?: پخش)?|تعداد (?:قسمت|فصل)(?: ها)?|کارگردان|بازیگران|نویسنده|ستارگان|تهیه کننده|لینک دانلود|imdb|title|genre|director|cast|release date|year|country|language|rating|runtime)\s*[:：]"""
)
private val sourceSuffix = Regex(
    """(?:^|(?<=[.!؟…])|[\s|•،–-])(?:با\s+)?(?:زیر\s*نویس(?:\s*چسبیده)?\s*[فپ]ارسی(?:\s*چسبیده)?|دوبله[ٔ\s]+[فپ]ارسی|زبان اصلی|نسخه بدون سانسور)[\s\p{P}\p{S}]*$"""
)

// Match invisible separators and combining marks without changing the story's typography.
private fun String.withoutBadge(): String {
    val normalized = map { if (it.isWhitespace() || it.category == CharCategory.FORMAT ||
        it.category == CharCategory.NON_SPACING_MARK) ' ' else it }.joinToString("")
    val match = sourceSuffix.find(normalized) ?: return this
    return take(match.range.first)
}

private val decorations = Regex("""^[\s|•▪️🔹📌🎬⭐️✅📝📽️🎭🔸:–-]+|[\s|•▪️🔹📌🎬⭐️✅📝📽️🎭🔸]+$""")

internal fun synopsisText(raw: String, title: String): String {
    val clean = raw.replace(markupBreak, "\n").replace(markup, "")
        .replace("&nbsp;", " ").replace("&amp;", "&").replace('ي','ی').replace('ك','ک')
        .replace("\r","\n").replace(Regex("[\\t ]+"), " ").trim()
    val start = heading.find(clean)
    val body = if (start != null) {
        val tail = clean.substring(start.range.last + 1)
        tail.substringBeforeMetadata()
    } else clean.lineSequence().map { it.substringBeforeMetadata() }.joinToString("\n")
    return body.lineSequence().map { it.replace(decorations, "").withoutBadge().trim() }
        .filter { it.isNotBlank() && !it.equals(title.trim(), true) &&
            it.lowercase() !in setOf("null","no description available","n/a","unknown") &&
            !it.startsWith("http") && !it.startsWith("@") }
        .joinToString(" ").trim()
}

private fun String.substringBeforeMetadata() = metadata.find(this)?.let { substring(0, it.range.first) } ?: this

private val localName = Regex("""(?:نام|عنوان)(?:[ \t‌]+(?:فارسی|پارسی|فیلم|سریال|انیمیشن|انیمه|اثر)){0,3}[ \t‌]*[:：]""")
private val originalName = Regex("""(?:نام|عنوان)\s+(?:اصلی|انگلیسی)(?:\s+(?:فیلم|سریال|انیمیشن|انیمه|اثر))?\s*[:：]""")
private val nameEnd = Regex("""[\n|•▪]|(?:ژانر(?:ها)?|امتیاز(?: فیلم| سریال| انیمه| imdb)?|سال(?: ساخت| تولید)?|محصول(?: کشور)?|تاریخ انتشار|کشور|زبان|رده سنی|مدت زمان|کیفیت|نام(?: اصلی| انگلیسی| فارسی| پارسی)?(?: فیلم| سریال)?|خلاصه(?: داستان| فیلم| سریال)?)\s*[:：]""", RegexOption.IGNORE_CASE)
private val persianLetter = Regex("[آ-غف-يپچژگکی]")
private val latin = Regex("[a-zA-Z]")
private val bidiMarks = Regex("[\u200e\u200f\u202a-\u202e\u2066-\u2069\ufeff]")
private val blanks = Regex("[\\t \\u00a0]+")

internal data class TitlePair(val display: String, val english: String?)

internal fun titlePair(original: String, description: String, explicit: String? = null): TitlePair {
    val clean = description.take(1800).replace(markupBreak, "\n").replace(markup, "")
        .replace("&nbsp;", " ").replace("&amp;", "&").replace('ي','ی').replace('ك','ک')
        .replace('\r','\n').replace(bidiMarks,"").replace(blanks," ")
    val header = clean.take(heading.find(clean)?.range?.first ?: clean.length)
    fun usable(raw: String) = raw.trim().takeIf {
        it.isNotBlank() && !it.contains("://") && it.lowercase() !in setOf(
            "null", "unknown", "unknown title", "n/a", "نامشخص", "ندارد", "نامعلوم", "دوبله فارسی", "زیرنویس فارسی")
    }
    fun field(label: Regex, accept: (String) -> Boolean) = label.findAll(header).mapNotNull { match ->
        val tail = header.substring(match.range.last + 1).trimStart()
        val value = tail.take(nameEnd.find(tail)?.range?.first ?: tail.length)
            .replace(decorations, "").trim().withoutBadge().trim()
        usable(value)?.takeIf { it.length <= 240 && accept(it) }
    }.firstOrNull()
    val base = usable(original).orEmpty()
    val fa = explicit?.let(::usable)?.takeIf(persianLetter::containsMatchIn)
        ?: field(localName, persianLetter::containsMatchIn)
        ?: base.takeIf(persianLetter::containsMatchIn)
    fun english(text: String) = latin.containsMatchIn(text) && !persianLetter.containsMatchIn(text)
    val en = base.takeIf(::english) ?: field(originalName, ::english)
    return TitlePair(fa ?: en ?: base, en)
}

internal fun localizedTitle(original: String, description: String) = titlePair(original, description).display
