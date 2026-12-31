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

    @Test fun mediaHostsDoNotChangeOtherClients() {
        val policy = NetworkSecurityPolicy.getInstance()
        assertTrue(policy.isCleartextTrafficPermitted("peer.tci.229.cdnzo.com"))
        assertTrue(policy.isCleartextTrafficPermitted("example.org"))
        val api = nonMediaClientBuilder().build()
        assertTrue(api.connectionSpecs.all { it.isTls })
        assertFalse(api.followSslRedirects)
        assertFalse(MediaRoutes().mayUseHttp(okhttp3.Request.Builder().url("http://example.org/m").build()))
    }
}
