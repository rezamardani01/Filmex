package com.filmex.app

import android.content.Context
import android.security.NetworkSecurityPolicy
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import okhttp3.*
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.ConcurrentHashMap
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

internal class UnsafeMediaRoute : IOException("Media route blocked")

// Policy applies to media requests only. No catalog keys, user cookies or credentials.
internal class MediaRoutes(
    private val permitted: (String) -> Boolean = { NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(it) }
) : Interceptor {
    // A read timeout or TLS handshake timeout must never authorize HTTP. Track only
    // the direct TCP dial of an eligible upgrade, separately for concurrent calls.
    private val dialing = ConcurrentHashMap<Call, Boolean>()
    internal val connectionEvents = object : EventListener() {
        override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) {
            dialing.replace(call, proxy.type() == Proxy.Type.DIRECT)
        }
        override fun secureConnectStart(call: Call) { dialing.remove(call) }
        override fun connectionAcquired(call: Call, connection: Connection) { dialing.remove(call) }
    }

    private fun legacy(host: String) = listOf("dlserver9090.info", "dlserver8080.info")
        .firstOrNull { host == it || host.endsWith(".$it") }

    internal fun mayUseHttp(request: Request): Boolean = with(request.url) {
        !isHttps && port == 80 && legacy(host) != null && permitted(host) &&
            username.isEmpty() && password.isEmpty() && query == null &&
            request.method in listOf("GET","HEAD") &&
            request.headers.names().all { it.lowercase() in publicHeaders } &&
            !encodedPath.contains(Regex("(?i)(?:token|secret|signature|api[_-]?key|auth)[=/]"))
    }

    internal fun redirect(from: HttpUrl, to: HttpUrl): Boolean =
        to.isHttps && to.username.isEmpty() && to.password.isEmpty() &&
            ((from.host == to.host && from.upgradeMediaScheme().port == to.port) ||
                (to.port == 443 && legacy(from.host) != null && legacy(from.host) == legacy(to.host)))

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val url = original.url
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) throw UnsafeMediaRoute()
        // The real GET (including Range) is the HTTPS capability check. No extra HEAD
        // and no insecure retry of a bad certificate, a redirect or an HTTPS request.
        var request = original.newBuilder().url(url.upgradeMediaScheme()).build()
        repeat(5) { hop ->
            val eligible = hop == 0 && mayUseHttp(original)
            val call = chain.call()
            if (eligible) dialing[call] = false
            var response = try {
                chain.proceed(request)
            } catch (e: IOException) {
                val tcpFailure = dialing[call] == true && (e is ConnectException || e is SocketTimeoutException)
                if (!eligible || !tcpFailure || call.isCanceled()) throw e
                dialing.remove(call)
                chain.proceed(original)
            } finally {
                if (eligible) dialing.remove(call)
            }
            val alternate = response.request.escapedMediaPath(response.code)
            if (alternate != null) {
                response.close()
                response = chain.proceed(alternate)
            }
            if (!response.isRedirect) return response
            response.use {
                val from = it.request.url
                val next = it.header("Location")?.let(from::resolve) ?: throw UnsafeMediaRoute()
                if (!redirect(from, next) || hop == 4) throw UnsafeMediaRoute()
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
            .eventListener(routes.connectionEvents)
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
