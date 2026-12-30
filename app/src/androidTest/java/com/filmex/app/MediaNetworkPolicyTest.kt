package com.filmex.app

import android.security.NetworkSecurityPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaNetworkPolicyTest {
    @Test fun onlyPublicLegacyRequestsCanFallback() {
        val routes = MediaRoutes()
        fun ok(url: String) = routes.mayUseHttp(okhttp3.Request.Builder().url(url).build())
        assertTrue(ok("http://drive3.google.dlserver8080.info/video.mp4"))
        assertFalse(ok("http://drive3.google.dlserver8080.info/video.mp4?token=redacted"))
        assertFalse(ok("http://dlserver9090.info.example.org/video.mp4"))
        assertFalse(ok("https://cdn.example.org/path"))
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
