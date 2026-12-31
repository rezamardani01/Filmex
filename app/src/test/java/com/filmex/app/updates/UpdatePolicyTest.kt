package com.filmex.app.updates

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class UpdatePolicyTest {
    private val now = 1_800_000_000_000L
    private val latest = FilmexRelease("2.10.0", null, 3000000, "")
    private val json = """{
        "tag_name":"v2.10.0","draft":false,"prerelease":false,
        "published_at":"2026-01-01T00:00:00Z",
        "assets":[{"name":"Filmex-arm64.apk","size":2500000},
            {"name":"Filmex-universal.apk","size":3000000,"browser_download_url":"https://example.invalid/a"}],
        "body":"# فیلمکس ۲\n\n- **بهبود عملکرد**\n- [پخش](https://example.invalid/)\n\n## Filmex 2\n\nEnglish"
    }"""

    @Test fun followsSemVerPrecedence() {
        val versions = listOf("1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0", "1.0.1", "1.9.0", "v1.10.0",
            "2.0.0", "123456789012345678901.0.0")
        versions.map { checkNotNull(SemanticVersion.parse(it)) }.zipWithNext().forEach { (a,b) ->
            assertTrue(a < b && b > a)
        }
        assertEquals(0, SemanticVersion.parse("v1.0.0+build.10")!!.compareTo(SemanticVersion.parse("1.0.0+other")!!))
        for (invalid in listOf("1.01.0", "1.0", "v.1.0.0", "v1.0.0-01", "1.0.0+", "1.0.0-beta..1",
            "v1.0.0.0", "1.0.0-rc_1", " 1.0.0", "v1.0.0+foo+", "1.0.0+foo.")) {
            assertNull(invalid, SemanticVersion.parse(invalid))
        }
    }

    @Test fun readsOnlyStableUniversalReleaseAndPersianNotes() {
        val release = checkNotNull(parseRelease(json))
        assertEquals("2.10.0", release.version)
        assertEquals(3_000_000L, release.bytes)
        assertEquals(1767225600000L, release.published)
        assertEquals("• بهبود عملکرد\n• پخش", release.notes)
        assertNull(parseRelease(json.replace("2.10.0", "2.10.0-beta.1")))
        for (flag in listOf("draft","prerelease")) {
            assertNull(parseRelease(json.replace("\"$flag\":false", "\"$flag\":true")))
        }
        assertNull(parseRelease(json.replace("Filmex-universal.apk", "Filmex.aab"))?.bytes)
        assertEquals("https://github.com/rezamardani01/Filmex/releases/latest/download/Filmex-universal.apk", DOWNLOAD_URL)
    }

    @Test fun cacheAndSnoozeExpireAtTheBoundary() {
        val history = UpdateHistory(checkedAt = now, cached = latest, remindAt = now + SNOOZE_MS)
        assertTrue(history.fresh(now + 12 * 3600000L - 1))
        assertFalse(history.fresh(now + 12 * 3600000L))
        assertFalse(history.fresh(now - 1))
        assertFalse(history.canPrompt(latest, "2.9.0", now + 24 * 3600000L - 1, false))
        assertTrue(history.canPrompt(latest, "2.9.0", now + 24 * 3600000L, false))
        assertTrue(history.canPrompt(latest, "2.9.0", now, true))
    }

    @Test fun ignoresOnlyThroughSkippedVersionAndRejectsDowngrades() {
        val history = UpdateHistory(ignored = "2.10.0+previous")
        assertFalse(history.canPrompt(latest, "2.9.0", now, false))
        assertFalse(history.canPrompt(latest.copy(version = "2.9.9"), "2.9.0", now, false))
        assertTrue(history.canPrompt(latest.copy(version = "2.10.1"), "2.9.0", now, false))
        assertTrue(history.canPrompt(latest, "2.9.0", now, true))
        assertFalse(history.canPrompt(latest, "2.10.0+123", now, true))
        assertFalse(history.canPrompt(latest, "3.0.0", now, true))
        assertFalse(history.canPrompt(latest.copy(version = "3.0.0-rc"), "2.9.0", now, true))
        assertFalse(UpdateHistory(automatic = false).canPrompt(latest, "2.9.0", now, false))
    }

    @Test fun anonymousApiAndBackoff() {
        MockWebServer().use { server ->
            val cert = okhttp3.tls.HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
            val host = okhttp3.tls.HandshakeCertificates.Builder().heldCertificate(cert).build()
            val peer = okhttp3.tls.HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
            server.useHttps(host.sslSocketFactory(), false)
            val client = com.filmex.app.nonMediaClientBuilder()
                .sslSocketFactory(peer.sslSocketFactory(), peer.trustManager)
            val api = ReleaseClient(server.url("/releases/latest").toString(), client) { now }
            server.enqueue(MockResponse().setBody(json))
            assertEquals(latest.version, (api.fetch() as ReleaseResult.Checked).release?.version)
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertNull(request.getHeader("Authorization"))
            assertEquals("application/vnd.github+json", request.getHeader("Accept"))
            server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "90"))
            assertEquals(ReleaseResult.Limited(now + 90000), api.fetch())
            server.enqueue(MockResponse().setResponseCode(403).setHeader("X-RateLimit-Remaining", "0")
                .setHeader("X-RateLimit-Reset", now / 1000 + 300))
            assertEquals(ReleaseResult.Limited(now + 300000), api.fetch())
            server.enqueue(MockResponse().setResponseCode(404))
            assertEquals(ReleaseResult.Checked(null), api.fetch())
            server.enqueue(MockResponse().setResponseCode(503))
            assertSame(ReleaseResult.Failed, api.fetch())
            server.enqueue(MockResponse().setBody("not a release"))
            assertSame(ReleaseResult.Failed, api.fetch())
            server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "https://example.invalid"))
            assertSame(ReleaseResult.Failed, api.fetch())
            server.enqueue(MockResponse().setBody(json.replace("Filmex-universal.apk", "Filmex.aab")))
            assertSame(ReleaseResult.Failed, api.fetch())
            server.enqueue(MockResponse().setBody(json.replace("\"size\":3000000", "\"size\":3000000,\"state\":\"starter\"")))
            assertSame(ReleaseResult.Failed, api.fetch())
            assertEquals(9, server.requestCount)
        }
    }
}
