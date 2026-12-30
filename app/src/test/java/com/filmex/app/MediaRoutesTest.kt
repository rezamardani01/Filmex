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
}
