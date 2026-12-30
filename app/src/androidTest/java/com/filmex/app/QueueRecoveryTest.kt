package com.filmex.app

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import okio.Buffer
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.UUID
import java.util.concurrent.TimeUnit

class QueueRecoveryTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext
    private val gallery = InstrumentationRegistry.getArguments().getString("filmexGallery") == "true"

    private fun click(label: Int) {
        val text = app.getString(label)
        compose.waitUntil(20000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText(text)[0].performClick()
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        if (!gallery || Build.VERSION.SDK_INT < 29) return
        Thread.sleep(650)
        val image = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        val resolver = app.contentResolver
        val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "filmex-$name.png")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        }))
        checkNotNull(resolver.openOutputStream(uri)).use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        image.recycle()
    }

    @Test fun queuedTransferRespondsToWifiChangesAndRemovalRequiresConfirmation() {
        val server = MockWebServer()
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        val host = HandshakeCertificates.Builder().heldCertificate(cert).build()
        val peer = HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
        server.useHttps(host.sslSocketFactory(), false)
        val bytes = instrumentation.context.assets.open("pattern.mp4").use { it.readBytes() }
        server.enqueue(MockResponse().setHeader("Content-Type","video/mp4").setBody(Buffer().write(bytes))
            .throttleBody((bytes.size / 100).toLong(), 350, TimeUnit.MILLISECONDS))
        server.start()
        val original = Transfers.client
        val url = server.url("/queue.mp4").toString().replaceFirst("https:", "http:")
        val id = UUID.nameUUIDFromBytes(url.toByteArray()).toString()
        val prefs = Transfers.prefs(app)
        val wifi = prefs.getBoolean("wifi", false)
        try {
            Transfers.client = original.newBuilder().sslSocketFactory(peer.sslSocketFactory(), peer.trustManager).build()
            if (Build.VERSION.SDK_INT >= 33)
                instrumentation.uiAutomation.grantRuntimePermission(app.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
            Transfers.setWifiOnly(app, true)
            click(R.string.settings)
            click(R.string.dl_title)
            val gate = Transfers.waitingFor(app)
            val artwork = "android.resource://" + app.packageName + "/" + R.drawable.filmex_symbol
            assertTrue(Transfers.add(app, url, "ویدیوی آزمایشی فیلمکس", "MP4", artwork))
            if (gallery) assertEquals("wifi", gate)
            if (gate != null) {
                compose.waitUntil(15000) { prefs.getString("$id.wait", "") == gate }
                assertEquals(0, server.requestCount)
                if (gate == "wifi") {
                    val message = app.getString(R.string.dl_wifi_wait)
                    compose.waitUntil(5000) { compose.onAllNodesWithText(message).fetchSemanticsNodes().isNotEmpty() }
                    capture("downloads-wifi")
                }
            }
            compose.onNode(isToggleable()).performClick()
            assertFalse(prefs.getBoolean("wifi", true))
            compose.waitUntil(20000) { Transfers.file(app, "$id.part").length() > bytes.size / 10 }
            assertEquals(1, server.requestCount)
            capture("downloads-active")
            click(R.string.dl_stop)
            compose.waitUntil(5000) { prefs.getString("$id.state", "") == "pause" }
            capture("downloads-paused")
            click(R.string.dl_cancel)
            compose.onNodeWithText(app.getString(R.string.dl_remove_title)).assertExists()
            capture("downloads-confirm")
            click(R.string.ui_cancel)
            assertTrue(prefs.contains(id))
            assertTrue(Transfers.file(app, "$id.part").exists())
            click(R.string.dl_cancel)
            click(R.string.dl_confirm_delete)
            compose.waitUntil(5000) { !prefs.contains(id) && !Transfers.file(app, "$id.part").exists() }
        } finally {
            Transfers.stop(app, id, true)
            Transfers.setWifiOnly(app, wifi)
            Transfers.client = original
            server.shutdown()
        }
    }
}
