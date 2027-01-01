package com.filmex.app

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.junit.Assert.*
import org.junit.Test
import java.net.*
import javax.net.ssl.*
import java.security.cert.CertificateExpiredException

class MediaRoutesTest {
    private val policy = MediaRoutes { true }
    @Test fun preserveEncodedBytesAndSignedQueries() {
        val raw = Request.Builder().url("https://example.org/A (2026)/part%282%29%2F(3)+فیلم.mp4")
            .header("Range","bytes=400-").build()
        val fixed = requireNotNull(raw.escapedMediaPath(404))
        assertEquals(raw.url.encodedPath.replace("(", "%28").replace(")", "%29"), fixed.url.encodedPath)
        assertEquals("bytes=400-",fixed.header("Range"))
        assertNull(fixed.escapedMediaPath(404))
        assertNull(raw.escapedMediaPath(403))
        assertNull(raw.escapedMediaPath(200))
        assertNull(raw.newBuilder().url(raw.url.newBuilder().encodedQuery("sig=(A)%2B&B=2").build())
            .build().escapedMediaPath(400))
    }

    @Test fun noHostConfusionOrLeaks() {
        val url = "http://cdn.dlserver8080.info/watch/a%20b.m3u8?k=2%2F3&k=1".toHttpUrl()
        assertEquals("https://cdn.dlserver8080.info/watch/a%20b.m3u8?k=2%2F3&k=1", url.upgradeMediaScheme().toString())
        assertFalse(policy.mayUseHttp(Request.Builder().url(url).build()))
        val open = url.newBuilder().query(null).build()
        assertTrue(policy.mayUseHttp(Request.Builder().url(open).build()))
        assertFalse(policy.mayUseHttp(Request.Builder().url(open).header("Authorization","private").build()))
        assertFalse(policy.mayUseHttp(Request.Builder().url("http://x.dlserver8080.info.invalid/a").build()))
        assertFalse(policy.redirect(url.upgradeMediaScheme(), url))
        assertTrue(policy.redirect(url, url.upgradeMediaScheme()))
        assertFalse(policy.redirect(url, "https://x.dlserver8080.info.invalid/h".toHttpUrl()))
        assertFalse(policy.redirect(url,"https://a@cdn.dlserver8080.info/".toHttpUrl()))
    }
    @Test fun failuresKeepNetworkAndCertificateErrorsSeparate() {
        assertEquals(FailureKind.TIMEOUT, explainFailure(2002, SocketTimeoutException(), true).kind)
        assertEquals(FailureKind.OFFLINE, explainFailure(2001, UnknownHostException(), false).kind)
        assertEquals(FailureKind.DNS, explainFailure(2001, UnknownHostException(), true).kind)
        assertEquals(FailureKind.TLS, explainFailure(2001, SSLHandshakeException("bad"), true).kind)
        assertEquals(FailureKind.CERT_TIME, explainFailure(2001, SSLException(CertificateExpiredException()), false).kind)
        assertEquals(FailureKind.BLOCKED, explainFailure(2001, UnsafeMediaRoute(), true).kind)
        assertEquals(FailureKind.FORMAT, explainFailure(4003, Exception(), true).kind)
        assertFalse(explainFailure(2007, Exception("private"), true).kind.transient)
    }

    @Test fun originalPublicMediaUsesProviderSchemeAndEncodedPath() {
        val attempts = mutableListOf<String>()
        val client = okhttp3.OkHttpClient.Builder().addInterceptor(policy).addInterceptor { chain ->
            val request = chain.request()
            attempts.add(request.url.toString())
            assertEquals("bytes=500-", request.header("Range"))
            if (request.url.isHttps) throw SSLHandshakeException("expired")
            okhttp3.Response.Builder().request(request).protocol(okhttp3.Protocol.HTTP_1_1)
                .code(206).message("Partial").body(okhttp3.ResponseBody.create(null, "OK")).build()
        }.build()
        fun simulate(url: String): Boolean {
            attempts.clear()
            val request = Request.Builder().url(url).header("Range", "bytes=500-").build()
            return try {
                client.newCall(request).execute().use { it.isSuccessful }
            } catch (_: SSLHandshakeException) { false }
        }
        val url = "http://cdn.dlserver8080.info/public/[01] A(2)%5B3%5D.mp4"
        assertTrue(simulate(url))
        assertEquals(listOf("http://cdn.dlserver8080.info/public/%5B01%5D%20A(2)%5B3%5D.mp4"), attempts)
        for (blocked in listOf("https://cdn.dlserver8080.info/movie.mp4",
            "http://cdn.dlserver9090.info/movie.mp4?token=a%2Fb", "http://untrusted.invalid/movie")) {
            assertFalse(simulate(blocked))
            assertEquals(listOf(blocked.replaceFirst("http:", "https:")), attempts)
        }
    }

    @Test fun downloadsPreserveHttpAndRejectHttpsDowngrades() {
        val seen = mutableListOf<String>()
        val client = okhttp3.OkHttpClient.Builder().followRedirects(false)
            .addInterceptor(policy).addInterceptor { chain ->
                val request = chain.request()
                seen.add(request.url.toString())
                assertEquals("bytes=400-", request.header("Range"))
                val next = when (request.url.encodedPath) {
                    "/start" -> "http://edge.example.org:8080/a%20b(1).mp4?key=a%2Fb"
                    "/unsafe" -> "http://example.org/movie"
                    else -> null
                }
                okhttp3.Response.Builder().request(request).protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(if (next == null) 206 else 302).message("Test")
                    .apply { if (next != null) header("Location", next) }
                    .body(okhttp3.ResponseBody.create(null, "OK")).build()
            }.build()
        fun fetch(url: String) = client.newCall(Request.Builder().url(url)
            .tag(OfflineDownload::class.java, OfflineDownload).header("Range","bytes=400-")
            .build()).execute().use { it.code }
        assertEquals(206, fetch("http://new.example.org/start"))
        assertEquals(listOf("http://new.example.org/start",
            "http://edge.example.org:8080/a%20b(1).mp4?key=a%2Fb"), seen)
        assertTrue(runCatching { fetch("https://new.example.org/unsafe") }.exceptionOrNull() is UnsafeMediaRoute)
        assertEquals(3, seen.size)
    }
}
