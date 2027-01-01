package com.filmex.app

import android.content.Context
import android.security.NetworkSecurityPolicy
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import okhttp3.*
import java.io.IOException
import java.util.concurrent.TimeUnit

internal fun HttpUrl.upgradeMediaScheme(): HttpUrl =
    if (isHttps) this else newBuilder().scheme("https").port(if (port == 80) 443 else port).build()

// Parentheses are legal path characters. Preserve the provider spelling first.
// Only retry a rejected unsigned GET/HEAD, never a TLS error or a signed query.
internal fun Request.escapedMediaPath(status: Int): Request? {
    if (status !in listOf(400, 404) || method !in listOf("GET","HEAD") ||
        url.query != null || header("Authorization") != null || header("Cookie") != null) return null
    val path = url.encodedPath
    if ('(' !in path && ')' !in path) return null
    val encoded = path.replace("(", "%28").replace(")", "%29")
    return newBuilder().url(url.newBuilder().encodedPath(encoded).build()).build()
}

// Local OkHttp tag, never sent to the provider. Inline trailers keep their existing policy.
internal object OfflineDownload

internal class UnsafeMediaRoute : IOException("Media route blocked")

// Policy applies to media requests only. No catalog keys, user cookies or credentials.
internal class MediaRoutes(
    private val permitted: (String) -> Boolean = { NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(it) }
) : Interceptor {
    private fun legacy(host: String) = listOf("dlserver9090.info", "dlserver8080.info")
        .firstOrNull { host == it || host.endsWith(".$it") }

    internal fun mayUseHttp(request: Request): Boolean = with(request.url) {
        !isHttps && port == 80 && legacy(host) != null && permitted(host) &&
            username.isEmpty() && password.isEmpty() && query == null &&
            request.method in listOf("GET","HEAD") &&
            request.headers.names().all { it.lowercase() in publicHeaders } &&
            !encodedPath.contains(Regex("(?i)(?:token|secret|signature|api[_-]?key|auth)[=/]"))
    }

    private fun publicDownload(request: Request): Boolean =
        request.tag(OfflineDownload::class.java) != null &&
            request.method in listOf("GET", "HEAD") &&
            request.headers.names().all { it.lowercase() in publicHeaders }

    internal fun redirect(from: HttpUrl, to: HttpUrl): Boolean =
        to.isHttps && to.username.isEmpty() && to.password.isEmpty() &&
            ((from.host == to.host && from.upgradeMediaScheme().port == to.port) ||
                (to.port == 443 && legacy(from.host) != null && legacy(from.host) == legacy(to.host)))

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val url = original.url
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) throw UnsafeMediaRoute()
        // Preserve the provider's explicit public HTTP route. Never retry HTTPS over HTTP.
        val download = publicDownload(original)
        val target = if (download || mayUseHttp(original)) url else url.upgradeMediaScheme()
        if (!target.isHttps && !permitted(target.host)) throw UnsafeMediaRoute()
        val path = target.encodedPath
        val normalized = if (target.query == null && ('[' in path || ']' in path))
            target.newBuilder().encodedPath(path.replace("[", "%5B").replace("]", "%5D")).build()
        else target
        var request = original.newBuilder().url(normalized).build()
        repeat(5) { hop ->
            var response = chain.proceed(request)
            val alternate = response.request.escapedMediaPath(response.code)
            if (alternate != null) {
                response.close()
                response = chain.proceed(alternate)
            }
            if (!response.isRedirect) return response
            response.use {
                val from = it.request.url
                val next = it.header("Location")?.let(from::resolve) ?: throw UnsafeMediaRoute()
                val allowed = if (download) {
                    next.username.isEmpty() && next.password.isEmpty() &&
                        (next.isHttps || (!from.isHttps && permitted(next.host)))
                } else redirect(from, next)
                if (!allowed || hop == 4) throw UnsafeMediaRoute()
                request = request.newBuilder().url(next).apply {
                    if (next.host != from.host) {
                        for (header in request.headers.names()) {
                            if (header.lowercase() !in publicHeaders) removeHeader(header)
                        }
                    }
                }.build()
            }
        }
        throw UnsafeMediaRoute()
    }

    companion object {
        private val publicHeaders = setOf("accept", "accept-encoding", "user-agent", "range", "if-range", "icy-metadata")
        fun client(): OkHttpClient {
            val routes = MediaRoutes()
            return OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .connectTimeout(12, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false).addInterceptor(routes).build()
        }
    }
}

@androidx.media3.common.util.UnstableApi
internal fun filmexMediaSource(context: Context): DefaultMediaSourceFactory {
    val http = OkHttpDataSource.Factory(Transfers.client).setUserAgent("Filmex/" + BuildConfig.VERSION_NAME)
    return DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http))
        .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(0))
}
