package com.filmex.app.updates

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.filmex.app.nonMediaClientBuilder
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

internal const val LATEST_API = "https://api.github.com/repos/rezamardani01/Filmex/releases/latest"
internal const val RELEASE_HISTORY = "https://github.com/rezamardani01/Filmex/releases"
internal const val UNIVERSAL_APK = "Filmex-universal.apk"
internal const val DOWNLOAD_URL = "$RELEASE_HISTORY/latest/download/$UNIVERSAL_APK"

@Serializable
internal data class FilmexRelease(
    val version: String,
    val published: Long?,
    val bytes: Long?,
    val notes: String
)

@Serializable
private data class ReleaseAsset(val name: String, val size: Long, val state: String = "uploaded")

@Serializable
private data class GitHubRelease(
    @SerialName("tag_name") val tag: String,
    val prerelease: Boolean,
    val draft: Boolean,
    @SerialName("published_at") val published: String? = null,
    val body: String? = null,
    val assets: List<ReleaseAsset> = emptyList()
)

internal sealed interface ReleaseResult {
    data class Checked(val release: FilmexRelease?) : ReleaseResult
    data class Limited(val until: Long) : ReleaseResult
    data object Failed : ReleaseResult
}

private val parser = Json { ignoreUnknownKeys = true }

internal fun parseRelease(payload: String): FilmexRelease? {
    val item = parser.decodeFromString<GitHubRelease>(payload)
    if (item.draft || item.prerelease) return null
    val version = requireNotNull(SemanticVersion.parse(item.tag))
    if (!version.stable) return null
    val apk = item.assets.firstOrNull { it.name == UNIVERSAL_APK && it.state == "uploaded" }
    val published = item.published?.let { time ->
        runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
                isLenient = false
            }.parse(time.replace(Regex("\\.[0-9]+(?=Z|[+-])"), ""))?.time
        }.getOrNull()
    }
    return FilmexRelease(item.tag.dropWhile { it == 'v' || it == 'V' }, published,
        apk?.size?.takeIf { it > 0L }, readableNotes(item.body.orEmpty()))
}

// GitHub notes are untrusted plain text. Keep Persian paragraphs from bilingual
// releases and link to the original notes without rendering remote HTML or images.
internal fun readableNotes(raw: String): String {
    val heading = Regex("^#{1,6}\\s+")
    val persian = Regex("[آ-ی]")
    val link = Regex("""!?\[([^\]\n]{0,300})]\([^)\n]{1,2048}\)""")
    val bullet = Regex("^[-*+]\\s+")
    val lines = mutableListOf<String>()
    var hasPersian = false
    for (line in raw.lineSequence()) {
        val text = line.trim()
        if (heading.containsMatchIn(text)) {
            val label = text.replaceFirst(heading, "")
            if (hasPersian && label.startsWith("Filmex ", true) && !persian.containsMatchIn(label)) break
            if (lines.isEmpty() && (label.startsWith("فیلمکس ") || label.startsWith("Filmex ", true))) continue
        }
        if (persian.containsMatchIn(text)) hasPersian = true
        val clean = text.replaceFirst(heading, "").replace(link, "$1")
            .replace("**", "").replace("__", "").replace("`", "")
            .replaceFirst(bullet, "• ")
        if (clean.isNotBlank() || lines.lastOrNull()?.isNotEmpty() == true) lines.add(clean)
    }
    return lines.joinToString("\n").trim()
}

internal class ReleaseClient(
    private val endpoint: String = LATEST_API,
    client: okhttp3.OkHttpClient.Builder = nonMediaClientBuilder(),
    private val now: () -> Long = System::currentTimeMillis
) {
    private val http by lazy {
        client.connectTimeout(5, TimeUnit.SECONDS).callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(false).retryOnConnectionFailure(false).build()
    }

    // Only called on Dispatchers.IO. Never trust a download URL from a response.
    fun fetch(): ReleaseResult = try {
        val request = Request.Builder().url(endpoint)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Filmex-Android").build()
        http.newCall(request).execute().use { response ->
            when (response.code) {
                200 -> {
                    val source = checkNotNull(response.body).source()
                    require(!source.request(1024L * 1024L))
                    val release = parseRelease(source.readUtf8())
                    // Releases may be visible before the universal APK finishes uploading.
                    // Retry later instead of caching an unusable download for twelve hours.
                    if (release != null && release.bytes == null) ReleaseResult.Failed
                    else ReleaseResult.Checked(release)
                }
                404 -> ReleaseResult.Checked(null)
                403, 429 -> {
                    val time = now()
                    val after = response.header("Retry-After")?.let { header ->
                        header.toLongOrNull()?.takeIf { it in 1..604800 }?.let { time + it * 1000L }
                            ?: runCatching {
                                SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
                                    timeZone = TimeZone.getTimeZone("GMT")
                                }.parse(header)?.time
                            }.getOrNull()
                    }
                    val reset = if (response.header("X-RateLimit-Remaining") == "0")
                        response.header("X-RateLimit-Reset")?.toLongOrNull()?.times(1000L) else null
                    ReleaseResult.Limited(listOfNotNull(after, reset).filter { it > time }.maxOrNull()
                        ?: (time + TimeUnit.MINUTES.toMillis(15)))
                }
                else -> ReleaseResult.Failed
            }
        }
    } catch (_: Exception) {
        ReleaseResult.Failed
    }
}
