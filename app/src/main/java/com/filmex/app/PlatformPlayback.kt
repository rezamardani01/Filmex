package com.filmex.app

import android.content.Context
import android.net.Uri
import androidx.media3.datasource.*
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import java.io.IOException

// Per-request diagnostics. Never retain or log the path, query, headers or exception text.
internal class RouteFailure(val summary: String, cause: IOException) : IOException("Playback transport", cause)

@androidx.media3.common.util.UnstableApi
internal fun platformHttp(): DataSource.Factory {
    val factory = DefaultHttpDataSource.Factory()
        .setConnectTimeoutMs(8000).setReadTimeoutMs(22000)
        .setAllowCrossProtocolRedirects(false)
        .setUserAgent("Filmex/" + BuildConfig.VERSION_NAME)
    return DataSource.Factory { TracedHttp(factory.createDataSource()) }
}

@androidx.media3.common.util.UnstableApi
internal fun platformPlayback(context: Context) =
    DefaultMediaSourceFactory(DefaultDataSource.Factory(context, platformHttp()))

@androidx.media3.common.util.UnstableApi
private class TracedHttp(private val delegate: DataSource) : DataSource by delegate {
    private var route = ""
    private fun endpoint(uri: Uri?): String {
        val host = uri?.host?.takeIf { it.matches(Regex("[a-zA-Z0-9.:-]+")) } ?: return "unknown"
        return when (uri.scheme) {
            "https", "http" -> "${uri.scheme}://$host"
            else -> "unknown"
        }
    }
    private inline fun <T> trace(stage: String, block: () -> T): T {
        try { return block() } catch (e: IOException) {
            val types = generateSequence<Throwable>(e) { it.cause }.take(6)
                .joinToString("/") { it.javaClass.simpleName }
            val summary = "$route stage=$stage exception=$types"
            android.util.Log.i("FilmexRoute", summary)
            throw RouteFailure(summary, e)
        }
    }
    override fun open(dataSpec: DataSpec): Long {
        // Match CCloud filename escaping without re-encoding percent escapes or signed queries.
        val uri = dataSpec.uri
        val path = uri.encodedPath.orEmpty()
        val safePath = path.replace("[", "%5B").replace("]", "%5D")
            .replace("{", "%7B").replace("}", "%7D").replace("|", "%7C")
            .replace("^", "%5E").replace("`", "%60").replace(" ", "%20")
        val spec = if (path == safePath) dataSpec
            else dataSpec.withUri(uri.buildUpon().encodedPath(safePath).build())
        val start = endpoint(spec.uri)
        route = "initial=$start final=unknown redirect=unknown"
        return trace("open") {
            val length = try {
                delegate.open(spec)
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                if (e.responseCode !in listOf(400, 404) || uri.query != null ||
                    spec.httpMethod != DataSpec.HTTP_METHOD_GET || spec.httpRequestHeaders.keys.any {
                        it.lowercase() !in setOf("icy-metadata", "range", "user-agent", "accept", "accept-encoding", "if-range")
                    } ||
                    ('(' !in safePath && ')' !in safePath)) throw e
                delegate.close()
                val escaped = safePath.replace("(", "%28").replace(")", "%29")
                delegate.open(spec.withUri(uri.buildUpon().encodedPath(escaped).build()))
            }
            val end = delegate.uri
            val redirect = when (end) {
                null -> "unknown"
                spec.uri -> "unchanged"
                else -> "changed"
            }
            route = "initial=$start final=${endpoint(end)} redirect=$redirect"
            android.util.Log.i("FilmexRoute", "$route stage=open range=${dataSpec.position > 0}")
            length
        }
    }
    override fun read(buffer: ByteArray, offset: Int, length: Int) =
        trace("read") { delegate.read(buffer, offset, length) }
    override fun close() = trace("close") { delegate.close() }
}
