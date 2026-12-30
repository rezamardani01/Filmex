package com.filmex.app

import android.content.Context
import android.net.Uri
import android.security.NetworkSecurityPolicy
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun HttpUrl.upgradeMediaScheme(): HttpUrl =
    if (isHttps) this else newBuilder().scheme("https").port(if (port == 80) 443 else port).build()

// Only the two legacy CDN families in network_security_config may keep HTTP.
// Preserve signed paths and queries. Never downgrade HTTPS or bypass TLS validation.
internal fun mediaTransportUrl(raw: String): String {
    if (!raw.startsWith("http:", ignoreCase = true)) return raw
    val url = raw.toHttpUrlOrNull() ?: return raw
    if (NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(url.host)) return raw
    return url.upgradeMediaScheme().toString()
}

// Resolve every request, including child playlists, segments and quality changes.
@androidx.media3.common.util.UnstableApi
internal fun filmexMediaSource(context: Context): DefaultMediaSourceFactory {
    val factory = ResolvingDataSource.Factory(DefaultDataSource.Factory(context),
        object : ResolvingDataSource.Resolver {
            override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
                val original = dataSpec.uri.toString()
                val target = mediaTransportUrl(original)
                return if (original == target) dataSpec else dataSpec.withUri(Uri.parse(target))
            }
        })
    return DefaultMediaSourceFactory(factory)
}
