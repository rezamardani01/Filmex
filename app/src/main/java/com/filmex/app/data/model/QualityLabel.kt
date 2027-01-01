package com.filmex.app.data.model

private val size = Regex("""(?i)(?:حجم\s*[:：]?\s*)?[0-9]+(?:[.,٫٬][0-9]+)*\s*(?:[kmgt]i?b|(?:کیلو|مگا|گیگا)\s*بایت)(?![a-z])""")
private val download = Regex("""(?i)(?:لین[کك][\s‌]*|لینک مستقیم )?دانلود(?:\s+مستقیم)?|(?:direct\s+)?download(?:\s+link)?""")
private val resolution = Regex("""(?i)(?<![0-9])(?:4320|2160|1440|1080|720|576|540|480|360|240|144|[48]k)p?(?![0-9])""")
private val audio = Regex("""(?i)زیر[\s‌]*نویس|دوبله|زبان\s*اصلی|hard\s*sub|soft\s*sub""")
private val spaces = Regex("""[\s\u00a0]+""")
private val emptyPair = Regex("""\(\s*\)|\[\s*]""")

// Catalog labels sometimes contain parts of neighboring download rows. Keep the
// resolution attached to the audio/subtitle label, never infer it from the URL.
internal fun qualityLabelOf(raw: String): String {
    val text = raw.map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
    val withoutSize = size.replace(text, " ")
    val afterLink = download.find(withoutSize)?.let { withoutSize.substring(it.range.last + 1) }
    val row = afterLink?.takeIf { resolution.containsMatchIn(it) } ?: withoutSize
    val cleaned = download.replace(row, " ").replace(emptyPair, " ")
        .replace(spaces, " ").trim { it.isWhitespace() || it in "-–—|•:،," }
    if (cleaned.isBlank() || cleaned.equals("unknown", true)) return "کیفیت نامشخص"
    val matches = resolution.findAll(cleaned).toList()
    if (matches.size < 2) return cleaned
    val marker = audio.find(cleaned)
    if (marker == null && cleaned == text && matches.map { it.value }.distinct().size > 1) return cleaned
    val primary = marker?.let { m -> matches.lastOrNull { it.range.last < m.range.first } } ?: matches.first()
    val label = resolution.replace(cleaned) { if (it.range == primary.range) it.value else " " }
    return label.replace(emptyPair, " ").replace(spaces, " ").trim { it.isWhitespace() || it in "-–—|•:،,/" }
}
