package com.filmex.app

import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient

// Cleartext media is allowed by Android. Explicitly require TLS on other clients.
internal fun nonMediaClientBuilder(): OkHttpClient.Builder = OkHttpClient.Builder()
    .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
    .followSslRedirects(false)
