package com.filmex.app

import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient

// Android grants cleartext per app, so keep non-media traffic TLS-only in Preview.
internal fun nonMediaClientBuilder(): OkHttpClient.Builder = OkHttpClient.Builder().apply {
    if (BuildConfig.APPLICATION_ID.endsWith(".preview")) {
        connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        followSslRedirects(false)
    }
}
