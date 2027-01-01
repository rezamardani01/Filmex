package com.filmex.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.filmex.app.components.LocalDownloads
import com.filmex.app.data.model.Source
import com.filmex.app.screens.DownloadMenu
import com.filmex.app.screens.Downloads
import okhttp3.mockwebserver.*
import okhttp3.tls.*
import okio.Buffer
import org.junit.*
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class DownloadFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectPauseRangeResumeAndOpenOffline() = exerciseDownload(true)
    @Test fun httpPauseRangeResumeAndOpenOffline() = exerciseDownload(false)

    private fun exerciseDownload(tls: Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val c = instrumentation.targetContext
        val bytes = instrumentation.context.assets.open("pattern.mp4").use { it.readBytes() }
        val server = MockWebServer()
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        val host = HandshakeCertificates.Builder().heldCertificate(cert).build()
        val peer = HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
        if (tls) server.useHttps(host.sslSocketFactory(), false)
        val resumed = AtomicBoolean()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val start = request.getHeader("Range")?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
                val response = MockResponse().setHeader("Content-Type","video/mp4").setHeader("ETag", "demo")
                if (start > 0) {
                    resumed.set(true)
                    response.setResponseCode(206).setHeader("Content-Range", "bytes $start-${bytes.size-1}/${bytes.size}")
                } else response.throttleBody(16384, 150, TimeUnit.MILLISECONDS)
                return response.setBody(Buffer().write(bytes, start, bytes.size-start))
            }
        }
        server.start()
        val original = Transfers.client
        val url = server.url(if (tls) "/pattern.mp4" else "/pattern.mp4?part=a%2Fb").toString()
        val id = UUID.nameUUIDFromBytes(url.toByteArray()).toString()
        try {
            Transfers.client = original.newBuilder().sslSocketFactory(peer.sslSocketFactory(), peer.trustManager).build()
            if (android.os.Build.VERSION.SDK_INT >= 33)
                instrumentation.uiAutomation.grantRuntimePermission(c.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
            compose.setContent {
                var queue by remember { mutableStateOf(false) }
                MaterialTheme {
                    CompositionLocalProvider(LocalDownloads provides { queue = true }) {
                        if (queue) Downloads() else DownloadMenu("", "Test", listOf(
                            Source(1, "A", "mp4", url), Source(2, "B", "mp4", url)), {}) {}
                    }
                }
            }
            fun click(text: String) {
                compose.waitUntil(20000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
                compose.onAllNodesWithText(text)[0].performClick()
            }
            click("A")
            click(c.getString(R.string.fx_save))
            compose.waitUntil(30000) { Transfers.file(c, "$id.part").length() > 0 }
            click(c.getString(R.string.dl_stop))
            click(c.getString(R.string.dl_cancel))
            compose.onNodeWithText(c.getString(R.string.dl_remove_title)).assertExists()
            click(c.getString(R.string.ui_cancel))
            Assert.assertTrue(Transfers.prefs(c).contains(id))
            click(c.getString(R.string.dl_resume))
            compose.waitUntil(40000) { Transfers.file(c,id).exists() }
            Assert.assertTrue(resumed.get())
            Assert.assertArrayEquals(bytes, Transfers.file(c,id).readBytes())
            server.shutdown()
            val monitor = instrumentation.addMonitor(VideoPlayerActivity::class.java.name, null, false)
            click(c.getString(R.string.ui_play))
            val activity = instrumentation.waitForMonitorWithTimeout(monitor, 10000) as VideoPlayerActivity
            val path = activity.intent.getStringExtra(VideoPlayerActivity.EXTRA_VIDEO_URL)!!
            Assert.assertEquals("file", android.net.Uri.parse(path).scheme)
            compose.waitUntil(20000) {
                var played = false
                instrumentation.runOnMainSync { played = activity.playbackPositionMs > 250 }
                played
            }
            activity.runOnUiThread { activity.finish() }
            click(c.getString(R.string.dl_delete_file))
            compose.onNodeWithText(c.getString(R.string.dl_delete_title)).assertExists()
            Assert.assertTrue(Transfers.file(c,id).isFile)
            click(c.getString(R.string.dl_confirm_delete))
            compose.waitUntil(5000) { !Transfers.file(c,id).exists() }
        } finally {
            Transfers.stop(c,id,true)
            Transfers.client = original
            runCatching { server.shutdown() }
        }
    }

    @Test fun pauseDoesNotHoldTheTransferSlotUntilReadTimeout() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val c = instrumentation.targetContext
        val bytes = instrumentation.context.assets.open("pattern.mp4").use { it.readBytes() }
        val server = MockWebServer()
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        val host = HandshakeCertificates.Builder().heldCertificate(cert).build()
        val peer = HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
        server.useHttps(host.sslSocketFactory(), false)
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        server.enqueue(MockResponse().setHeader("Content-Type","video/mp4").setBody(Buffer().write(bytes)))
        server.start()
        val original = Transfers.client
        val url = server.url("/stalled.mp4").toString()
        val id = UUID.nameUUIDFromBytes(url.toByteArray()).toString()
        try {
            Transfers.client = original.newBuilder().sslSocketFactory(peer.sslSocketFactory(), peer.trustManager).build()
            Assert.assertTrue(Transfers.add(c, url, "Slow connection", "480", ""))
            Assert.assertNotNull(server.takeRequest(15, TimeUnit.SECONDS))
            Transfers.stop(c, id, false)
            Transfers.start(c, id)
            // Default read timeout is 30 s. The second request should start immediately.
            Assert.assertNotNull(server.takeRequest(12, TimeUnit.SECONDS))
            compose.waitUntil(15000) { Transfers.file(c, id).exists() }
            Assert.assertArrayEquals(bytes, Transfers.file(c, id).readBytes())
        } finally {
            Transfers.stop(c, id, true)
            Transfers.client = original
            server.shutdown()
        }
    }

    @Test fun clearVodPlaysWithServerStopped() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val c = instrumentation.targetContext
        val bytes = instrumentation.context.assets.open("fragment.ts").use { it.readBytes() }
        val server = MockWebServer()
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        val host = HandshakeCertificates.Builder().heldCertificate(cert).build()
        val peer = HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
        server.useHttps(host.sslSocketFactory(), false)
        server.enqueue(MockResponse().setHeader("Content-Type","application/vnd.apple.mpegurl")
            .setBody("#EXTM3U\n#EXT-X-TARGETDURATION:15\n#EXTINF:15,\nfragment.ts\n#EXT-X-ENDLIST\n"))
        server.enqueue(MockResponse().setHeader("Content-Type","video/mp2t").setBody(Buffer().write(bytes)))
        server.start()
        val original = Transfers.client
        // The catalogue can return an HTTP URL for a TLS-capable origin.
        val url = server.url("/film.m3u8").toString()
        val id = UUID.nameUUIDFromBytes(url.toByteArray()).toString()
        try {
            Transfers.client = original.newBuilder().sslSocketFactory(peer.sslSocketFactory(), peer.trustManager).build()
            compose.setContent { MaterialTheme { Downloads() } }
            Assert.assertTrue(Transfers.add(c, url, "VOD", "480", ""))
            compose.waitUntil(30000) { Transfers.file(c, "$id.m3u8").isFile }
            server.shutdown()
            val monitor = instrumentation.addMonitor(VideoPlayerActivity::class.java.name, null, false)
            val button = c.getString(R.string.ui_play)
            compose.waitUntil(12000) { compose.onAllNodesWithText(button).fetchSemanticsNodes().isNotEmpty() }
            compose.onAllNodesWithText(button)[0].performClick()
            val activity = instrumentation.waitForMonitorWithTimeout(monitor, 10000) as VideoPlayerActivity
            compose.waitUntil(20000) {
                var played = false
                instrumentation.runOnMainSync { played = activity.playbackPositionMs > 250 }
                played
            }
            activity.runOnUiThread { activity.finish() }
        } finally {
            Transfers.stop(c, id, true)
            Transfers.client = original
            runCatching { server.shutdown() }
        }
    }
}
