package com.filmex.app

import android.security.NetworkSecurityPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaNetworkPolicyTest {
    @Test fun upgradesOnlyBlockedHttpAndPreservesSignedQueries() {
        val path = "clips/a%20b.m3u8?x=1%2F2&a=+/b&x=%3D"
        org.junit.Assert.assertEquals("https://cdn.example.org/$path", mediaTransportUrl("http://cdn.example.org/$path"))
        org.junit.Assert.assertEquals("https://cdn.example.org:8443/$path", mediaTransportUrl("http://cdn.example.org:8443/$path"))
        for (original in listOf("file:///data/offline", "https://cdn.example.org/$path",
            "http://movie.dlserver9090.info/$path", "http://episode.dlserver8080.info/$path")) {
            org.junit.Assert.assertEquals(original, mediaTransportUrl(original))
        }
        assertTrue(mediaTransportUrl("http://dlserver9090.info.example.org/$path").startsWith("https://"))
    }

    @Test fun onlyLegacyCdnCanUseCleartext() {
        val policy = NetworkSecurityPolicy.getInstance()
        assertTrue(policy.isCleartextTrafficPermitted("peer.tci.cdn.146.dlserver9090.info"))
        assertTrue(policy.isCleartextTrafficPermitted("drive3.google.dlserver8080.info"))
        assertFalse(policy.isCleartextTrafficPermitted("dlserver9090.info.example.org"))
        assertFalse(policy.isCleartextTrafficPermitted("example.org"))
        assertFalse(policy.isCleartextTrafficPermitted("github.com"))
    }
}
