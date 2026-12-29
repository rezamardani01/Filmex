package com.filmex.app.utils

private val markupBreak = Regex("""(?i)<(?:br\s*/?|/?p|/?div|/?li)\b[^>]*>""")
private val markup = Regex("<[^>]+>")
private val heading = Regex(
    """(?i)(?:^|[\s|•▪🔹🎬📌])(?:خلاصه(?:[ یٔ‌]*(?:داستان|فیلم|سریال|انیمه))?|داستان فیلم|داستان سریال|درباره داستان|synopsis|plot|storyline|overview)\s*(?:[:：]|[-–]|\n)"""
)
private val metadata = Regex(
    """(?i)(?:^|[\s|•▪🔹🎬📌])(?:نام(?: اصلی| فارسی| انگلیسی)?(?: فیلم| سریال| انیمه| اثر)?|عنوان(?: اصلی| فارسی| انگلیسی| فیلم| سریال)?|ژانر(?:ها)?|محصول(?: کشور)?|کشور(?: سازنده)?|سال(?: ساخت| تولید| انتشار)?|تاریخ انتشار|کیفیت|مدت(?: زمان)?|زبان(?: اصلی)?|زیرنویس|دوبله|امتیاز(?: imdb)?|رده سنی|وضعیت(?: پخش)?|تعداد (?:قسمت|فصل)(?: ها)?|کارگردان|بازیگران|نویسنده|ستارگان|تهیه کننده|لینک دانلود|imdb|title|genre|director|cast|release date|year|country|language|rating|runtime)\s*[:：]"""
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

private val localName = Regex("""(?:نام|عنوان)(?: (?:فارسی|فیلم|سریال|انیمیشن|انیمه|اثر)){0,2}\s*[:：]\s*""")
private val persianLetter = Regex("[آ-غف-يپچژگکی]")

internal fun localizedTitle(original: String, description: String): String {
    if (persianLetter.containsMatchIn(original)) return original
    val clean = description.take(1600).replace(markupBreak, "\n").replace(markup, "")
        .replace("&nbsp;", " ").replace('ي','ی').replace('ك','ک')
    val header = clean.take(heading.find(clean)?.range?.first ?: clean.length)
    for (match in localName.findAll(header)) {
        val tail = header.substring(match.range.last + 1)
        val name = tail.take(metadata.find(tail)?.range?.first ?: tail.length)
            .substringBefore('\n').substringBefore('|').substringBefore('•')
            .replace(decorations, "").trim().withoutBadge().trim()
        if (name.length in 1..100 && persianLetter.containsMatchIn(name)) return name
    }
    return original
}
