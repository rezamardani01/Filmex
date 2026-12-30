package com.filmex.app.updates

/** SemVer 2.0 precedence. Ignore build metadata and accept Git's optional v prefix. */
internal class SemanticVersion private constructor(
    private val core: List<String>,
    private val pre: List<String>
) : Comparable<SemanticVersion> {
    val stable get() = pre.isEmpty()

    override fun compareTo(other: SemanticVersion): Int {
        for (i in core.indices) {
            val result = numeric(core[i], other.core[i])
            if (result != 0) return result
        }
        if (stable != other.stable) return if (stable) 1 else -1
        for (i in 0 until minOf(pre.size, other.pre.size)) {
            val a = pre[i]
            val b = other.pre[i]
            val left = a.all(Char::isDigit)
            val right = b.all(Char::isDigit)
            val result = when {
                left && right -> numeric(a, b)
                left -> -1
                right -> 1
                else -> a.compareTo(b)
            }
            if (result != 0) return result
        }
        return pre.size.compareTo(other.pre.size)
    }

    companion object {
        private val identifier = Regex("[A-Za-z0-9-]+")
        private val number = Regex("0|[1-9][0-9]*")

        // No Int/Long conversion: numeric identifiers can be arbitrarily large.
        private fun numeric(a: String, b: String) =
            if (a.length == b.length) a.compareTo(b) else a.length.compareTo(b.length)

        fun parse(text: String): SemanticVersion? {
            val raw = if (text.startsWith("v", true)) text.drop(1) else text
            val version = raw.substringBefore('+')
            if ('+' in raw && raw.substringAfter('+').split('.').any { !identifier.matches(it) }) return null
            val core = version.substringBefore('-').split('.')
            if (core.size != 3 || !core.all(number::matches)) return null
            val pre = if ('-' in version) version.substringAfter('-').split('.') else emptyList()
            if (pre.any { !identifier.matches(it) || (it.all(Char::isDigit) && !number.matches(it)) }) return null
            return SemanticVersion(core, pre)
        }
    }
}
