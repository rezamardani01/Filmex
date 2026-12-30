package com.filmex.app

import android.app.NotificationManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.filmex.app.data.model.*
import com.filmex.app.data.repository.*
import com.filmex.app.following.*
import com.filmex.app.utils.StorageUtils
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.*
import org.junit.Assert.*
import java.io.File

/** Opt-in, isolated emulators only. Screenshots are taken by Android, including system UI. */
class NextDeviceTest {
    @get:Rule val ui = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext
    private val suite = InstrumentationRegistry.getArguments().getString("featureGallery")
    private fun until(description: String, timeout: Long = 30000L, ready: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + timeout
        while (!ready()) {
            check(SystemClock.elapsedRealtime() < deadline) { description }
            Thread.sleep(250)
        }
    }

    private fun match(label: String) = ui.onAllNodesWithText(label, substring = true)
    private fun shown(label: String) = match(label).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
    private fun click(label: String) {
        until("Missing control $label") { shown(label) }
        ui.onAllNodes(hasText(label, substring = true) and hasClickAction()).onFirst().performClick()
        Thread.sleep(800)
    }

    private fun capture(name: String) {
        Thread.sleep(1500)
        val shot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        app.filesDir.resolve("$name.png").outputStream().use { check(shot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        shot.recycle()
    }

    private fun shell(command: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command)).use { it.readBytes() }
        Thread.sleep(700)
    }

    @Test fun archive() {
        if (suite == null) return
        ActivityScenario.launch(MainActivity::class.java).use {
            until("Bottom bar or rail") { shown("فیلم‌ها") }
            Thread.sleep(6500)
            capture("navigation")
            click("فیلم‌ها")
            until("Archive controls") { shown("همه ژانرها") }
            Thread.sleep(4500)
            capture("movies")
            click("همه ژانرها")
            until("Genre index") { shown("اکشن") || shown("درام") || shown("ترسناک") }
            capture("genre")
            click(listOf("اکشن","درام","ترسناک").first { label -> shown(label) })
            Thread.sleep(3400)
            click("پیش‌فرض")
            until("Local sort choices") { shown("فقط در نتایج") }
            capture("sort")
            click("بیشترین امتیاز")
            Thread.sleep(2800)
            capture("combined")
            click("فیلترها")
            until("Advanced filters") { shown("اعمال فیلترها") }
            capture("advanced")
            click("پاک کردن همه")
            until("Reset query") { shown("همه ژانرها") && shown("پیش‌فرض") }
            click("سریال‌ها")
            until("Library shortcut") { shown("سریال‌های من") }
            Thread.sleep(3000)
            capture("series")
            click("سریال‌های من")
            until("Empty library") { shown("کشف سریال‌ها") }
            capture("library-empty")
        }
    }

    @Test fun following() {
        if (suite == null) return
        // Use the real catalogue. Stage a single arrival by withholding the last known ID.
        val (show, seasons) = runBlocking {
            val source = SeasonsRepository()
            val choices = SeriesRepository().getSeries().take(6)
            choices.firstNotNullOf { row ->
                val data = source.getSeasons(row.id, strict = true)
                if (chapters(data).orEmpty().size >= 2) row to data else null
            }
        }
        StorageUtils.saveSeriesToFile(app, show)
        SeriesFeed.follow(app, show, seasons)
        fun record() = SeriesFeed.state.value?.shows?.get(show.id)
        until("Subscription persisted") { record() != null }
        val intent = Intent(app, MainActivity::class.java).putExtra(SERIES_TARGET, show.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<MainActivity>(intent).use {
            until("Cold start deep link") { shown("در حال دنبال کردن") }
            click("در حال دنبال کردن")
            click("لغو دنبال کردن")
            until("Unfollow") { record() == null && shown("دنبال کردن سریال") }
            capture("follow")
            click("دنبال کردن سریال")
            until("Follow") { record()?.archive?.size == chapters(seasons)?.size }
            shell("input keyevent 4")
            click("سریال‌های من")
            until("Progress card") { shown("باقی‌مانده") }
            val baseline = checkNotNull(record()).archive.dropLast(1)
            SeriesFeed.change(app,show.id) { row -> row.copy(archive = baseline) }
            until("Staged arrival") { record()?.archive == baseline }
            fun scan(rows: List<Season>) = runBlocking { SeriesFeed.refresh(app, manual = true) { rows } }
            val nm = app.getSystemService(NotificationManager::class.java)
            assertEquals(Check.INCOMPLETE, scan(emptyList()))
            assertEquals(baseline, record()?.archive)
            assertEquals(Check.UPDATED, scan(seasons))
            assertEquals(1, record()?.unseen?.size)
            capture("my-series")
            val notification = nm.activeNotifications.single { n -> n.id == show.id }
            assertEquals(Check.UPDATED, scan(seasons))
            assertEquals(notification.postTime, nm.activeNotifications.single { n -> n.id == show.id }.postTime)
            shell("cmd statusbar expand-notifications")
            capture("notification")
            shell("cmd statusbar collapse")
            notification.notification.contentIntent.send()
            until("Notification opens correct series") { shown("در حال دنبال کردن") && record()?.unseen?.isEmpty() == true }
            SeriesFeed.remove(app,show.id)
            until("Removed") { record() == null }
        }
    }

    private fun play(host: MainActivity, source: Source, options: List<Source> = listOf(source)): VideoPlayerActivity {
        val monitor = instrumentation.addMonitor(VideoPlayerActivity::class.java.name, null, false)
        try {
            instrumentation.runOnMainSync {
                VideoPlayerActivity.play(host, WatchPoint(-20,"فیلمکس",""), source, options)
            }
            return instrumentation.waitForMonitorWithTimeout(monitor, 12000) as VideoPlayerActivity
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun local(): Source {
        val file = File(app.cacheDir, "feature.mp4")
        instrumentation.context.assets.open("feature.mp4").use { input ->
            file.outputStream().use { input.copyTo(it) }
        }
        return Source(50,"720p","file", Uri.fromFile(file).toString())
    }

    private fun position(player: VideoPlayerActivity): Long {
        var time = 0L
        instrumentation.runOnMainSync { time = player.playbackPositionMs }
        return time
    }

    @Test fun floating() {
        if (suite == null) return
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var host: MainActivity
            scenario.onActivity { host = it }
            until("Home") { shown("خانه") }
            Thread.sleep(5000)
            val player = play(host, local())
            try {
                until("Player advances") { position(player) > 400L }
                if (!supportsFloating(app)) {
                    assertFalse(player.canFloat)
                    capture("fullscreen")
                    return
                }
                check(!app.getSharedPreferences("experience",0).getBoolean("pip_auto",false))
                instrumentation.runOnMainSync { player.enterFloating() }
                until("Enter PiP") { player.inFloatingMode }
                val start = position(player)
                capture("pip")
                until("Position advances while floating", 12000L) { position(player) > start + 500L }
            } finally {
                instrumentation.runOnMainSync { player.finish() }
            }
            until("Closed PiP") { player.isDestroyed }
        }
    }

    @Test fun invalidCertificate() {
        if (suite == null) return
        val server = MockWebServer()
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        server.useHttps(HandshakeCertificates.Builder().heldCertificate(cert).build().sslSocketFactory(), false)
        server.start()
        try {
            val bad = Source(2,"480p","mp4",server.url("/untrusted.mp4").toString())
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                lateinit var host: MainActivity
                scenario.onActivity { host = it }
                until("Home") { shown("خانه") }
                val player = play(host,bad,listOf(bad, local()))
                try {
                    until("Certificate rejected") { shown(FailureKind.CERT.message) || shown(FailureKind.TLS.message) }
                    assertEquals(0, server.requestCount)
                    capture("player-error")
                    click("کیفیت یا منبع دیگر")
                    click("720p")
                    until("Alternative plays") { position(player) > 250L }
                } finally {
                    instrumentation.runOnMainSync { player.finish() }
                }
            }
        } finally { server.shutdown() }
    }
}
