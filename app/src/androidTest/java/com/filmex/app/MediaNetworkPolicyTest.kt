package com.filmex.app

import android.security.NetworkSecurityPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaNetworkPolicyTest {
    @Test fun onlyLegacyCdnCanUseCleartext() {
        val policy = NetworkSecurityPolicy.getInstance()
        assertTrue(policy.isCleartextTrafficPermitted("peer.tci.cdn.146.dlserver9090.info"))
        assertTrue(policy.isCleartextTrafficPermitted("drive3.google.dlserver8080.info"))
        assertFalse(policy.isCleartextTrafficPermitted("dlserver9090.info.example.org"))
        assertFalse(policy.isCleartextTrafficPermitted("example.org"))
        assertFalse(policy.isCleartextTrafficPermitted("github.com"))
    }
}
