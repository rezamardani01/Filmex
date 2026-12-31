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

    @Test fun onlyDirectTcpFailuresOnPublicLegacyLinksCanFallBack() {
        val attempts = mutableListOf<String>()
        fun simulate(url: String, cause: java.io.IOException, phase: String = "tcp"): Boolean {
            attempts.clear()
            // This terminal interceptor records requests and never opens a socket.
            val client = okhttp3.OkHttpClient.Builder().addInterceptor(policy).addInterceptor { chain ->
                val request = chain.request()
                attempts.add(request.url.scheme)
                if (request.url.isHttps) {
                    if (phase != "dns") policy.connectionEvents.connectStart(chain.call(),
                        java.net.InetSocketAddress.createUnresolved(request.url.host,443), java.net.Proxy.NO_PROXY)
                    if (phase == "tls") policy.connectionEvents.secureConnectStart(chain.call())
                    throw cause
                }
                okhttp3.Response.Builder().request(request).protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(200).message("OK").body(okhttp3.ResponseBody.create(null, "OK")).build()
            }.build()
            return runCatching { client.newCall(Request.Builder().url(url).build()).execute().use { it.isSuccessful } }
                .getOrDefault(false)
        }
        val url = "http://cdn.dlserver8080.info/public/movie.mp4"
        assertTrue(simulate(url, ConnectException()))
        assertEquals(listOf("https", "http"), attempts)
        assertTrue(simulate(url, SocketTimeoutException()))
        assertEquals(listOf("https", "http"), attempts)
        assertFalse(simulate(url, SocketTimeoutException(), "tls"))
        assertFalse(simulate(url, SocketTimeoutException(), "dns"))
        assertFalse(simulate("$url?signature=hidden", SocketTimeoutException()))
        for (cause in listOf(SSLHandshakeException("bad"), UnknownHostException())) {
            assertFalse(simulate(url, cause))
            assertEquals(listOf("https"),attempts)
        }
        assertFalse(simulate("$url?token=x", ConnectException()))
        assertFalse(simulate(url.replace("http:", "https:"), ConnectException()))
        assertFalse(simulate("http://untrusted.invalid/movie", ConnectException()))
    }
}
