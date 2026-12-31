package com.filmex.app

import android.net.Uri
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.filmex.app.data.model.Source
import com.filmex.app.screens.Downloads
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import okio.Buffer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

class ConcurrentPlaybackTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun playsVerifiedHttpsSourceWithSignedQuery() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bytes = instrumentation.context.assets.open("pattern.mp4").use { it.readBytes() }
        val server = MockWebServer()
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        val host = HandshakeCertificates.Builder().heldCertificate(cert).build()
        val peer = HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
        server.useHttps(host.sslSocketFactory(), false)
        repeat(5) {
            server.enqueue(MockResponse().setHeader("Content-Type","video/mp4").setBody(Buffer().write(bytes)))
        }
        server.start()
        val url = server.url("/clip.mp4?token=a%2Fb").toString()
        val source = Source(11, "test", "mp4", url)
        val monitor = instrumentation.addMonitor(VideoPlayerActivity::class.java.name, null, false)
        val oldTls = javax.net.ssl.HttpsURLConnection.getDefaultSSLSocketFactory()
        val previous = Transfers.client
        try {
            // Trust only this ephemeral localhost certificate in the instrumentation process.
            javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(peer.sslSocketFactory())
            Transfers.client = previous.newBuilder().sslSocketFactory(peer.sslSocketFactory(), peer.trustManager).build()
            instrumentation.runOnMainSync {
                VideoPlayerActivity.play(compose.activity, WatchPoint(-7, "TLS", ""), source, listOf(source))
            }
            val player = instrumentation.waitForMonitorWithTimeout(monitor, 10000) as VideoPlayerActivity
            try {
                compose.waitUntil(20000) {
                    var playing = false
                    instrumentation.runOnMainSync { playing = player.playbackPositionMs > 250 }
                    playing
                }
                val request = checkNotNull(server.takeRequest(3, TimeUnit.SECONDS))
                assertNotNull(request.handshake)
                assertEquals("/clip.mp4?token=a%2Fb", request.path)
            } finally {
                instrumentation.runOnMainSync { player.finish() }
            }
        } finally {
            javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(oldTls)
            Transfers.client = previous
            instrumentation.removeMonitor(monitor)
            server.shutdown()
        }
    }

    @Test fun reopenPlayerDuringConcurrentTransfers() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        val bytes = instrumentation.context.assets.open("pattern.mp4").use { it.readBytes() }
        val local = File.createTempFile("pattern", ".mp4", app.cacheDir).apply { writeBytes(bytes) }
        val source = Source(9, "test", "file", Uri.fromFile(local).toString())
        val oldTls = javax.net.ssl.HttpsURLConnection.getDefaultSSLSocketFactory()
        val original = Transfers.client
        val server = MockWebServer()
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        val host = HandshakeCertificates.Builder().heldCertificate(cert).build()
        val peer = HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
        server.useHttps(host.sslSocketFactory(), false)
        repeat(2) {
            server.enqueue(MockResponse().setHeader("Content-Type","video/mp4")
                .setBody(Buffer().write(bytes)).throttleBody((bytes.size / 60).toLong(), 250, TimeUnit.MILLISECONDS))
        }
        server.start()
        val urls = (0..32).map { server.url("/video-$it.mp4").toString() }
            .associateBy { UUID.nameUUIDFromBytes(it.toByteArray()).toString() }
            .entries.distinctBy { it.key.hashCode() and 15 }.take(2)
        assertEquals(2, urls.size)
        try {
            javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(peer.sslSocketFactory())
            Transfers.client = original.newBuilder().sslSocketFactory(peer.sslSocketFactory(), peer.trustManager).build()
            compose.setContent { MaterialTheme { Downloads() } }
            urls.forEach { assertTrue(Transfers.add(app, it.value, "Parallel", "test", "")) }
            compose.waitUntil(20000) { urls.all { Transfers.file(app, "${it.key}.part").length() > 0 } }
            repeat(3) { round ->
                val monitor = instrumentation.addMonitor(VideoPlayerActivity::class.java.name, null, false)
                val started = SystemClock.elapsedRealtime()
                instrumentation.runOnMainSync {
                    VideoPlayerActivity.play(compose.activity, WatchPoint(-1, "Local", ""), source, listOf(source))
                }
                val activity = instrumentation.waitForMonitorWithTimeout(monitor, 12000) as VideoPlayerActivity
                try {
                    compose.waitUntil(20000) {
                        var playing = false
                        instrumentation.runOnMainSync { playing = activity.playbackPositionMs > 250 }
                        playing
                    }
                    val elapsed = SystemClock.elapsedRealtime() - started
                    val active = urls.count { Transfers.file(app, "${it.key}.part").exists() }
                    android.util.Log.i("FilmexPlayback", "trial=$round elapsed=$elapsed partial=$active")
                    if (round == 0) assertEquals(2, active)
                } finally {
                    instrumentation.runOnMainSync { activity.finish() }
                    instrumentation.waitForIdleSync()
                }
            }
            compose.waitUntil(40000) { urls.all { Transfers.file(app, it.key).exists() } }
            urls.forEach { assertArrayEquals(bytes, Transfers.file(app, it.key).readBytes()) }
        } finally {
            urls.forEach { Transfers.stop(app, it.key, true) }
            javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(oldTls)
            Transfers.client = original
            local.delete()
            server.shutdown()
        }
    }
}
