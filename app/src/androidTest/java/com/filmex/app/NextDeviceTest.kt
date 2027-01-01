package com.filmex.app

import android.app.NotificationManager
import androidx.activity.compose.setContent
import androidx.core.view.descendants
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.accessibilityservice.AccessibilityServiceInfo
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
import okhttp3.mockwebserver.*
import java.util.concurrent.CopyOnWriteArrayList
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
    @Before fun onlyOnDedicatedAvd() {
        Assume.assumeTrue("Run through scripts/next-device.py", suite != null)
    }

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
        ui.waitForIdle()
        Thread.sleep(1500)
        ui.waitForIdle()
        val file = app.filesDir.resolve("$name.png")
        val device = instrumentation.uiAutomation
        val shot = if (name.startsWith("pip")) null else device.takeScreenshot()
        if (shot != null) {
            file.outputStream().use { check(shot.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            shot.recycle()
        } else {
            android.os.ParcelFileDescriptor.AutoCloseInputStream(device.executeShellCommand("screencap -p")).use { stream ->
                file.outputStream().use { stream.copyTo(it) }
            }
        }
        check(file.length() > 1024) { "Missing system screenshot" }
    }

    private fun shell(command: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command)).use { it.readBytes() }
        Thread.sleep(700)
    }

    @Test fun archive() {
        ActivityScenario.launch(MainActivity::class.java).use {
            until("Bottom bar or rail") { shown("فیلم‌ها") }
            Thread.sleep(6500)
            capture("navigation")
            click("فیلم‌ها")
            until("Archive controls") { shown("همه ژانرها") }
            Thread.sleep(4500)
            capture("movies")
            ui.onNodeWithTag("archive-genre").performClick()
            val choices = ui.onAllNodesWithTag("choice")
            until("Genre index") { choices.fetchSemanticsNodes().size > 1 }
            capture("genre")
            choices[1].performClick()
            Thread.sleep(3400)
            ui.onNodeWithTag("archive-sort").performClick()
            until("Local sort choices") { shown("فقط در نتایج") }
            capture("sort")
            ui.onNode(hasTestTag("choice") and hasText("بیشترین امتیاز", substring = true)).performClick()
            until("Selected sorting and genre") { shown("فیلترها (۲)") && !shown("فقط در نتایج") }
            Thread.sleep(3800)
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
            if (suite == "features") {
                click("کشف سریال‌ها")
                shell("settings put system accelerometer_rotation 0")
                shell("settings put system user_rotation 1")
                try {
                    until("Landscape series") { shown("سریال‌های من") }
                    capture("landscape")
                } finally {
                    shell("settings put system user_rotation 0")
                }
            }
        }
    }

    @Test fun rapidFilters() {
        val genres = com.filmex.app.screens.mainGenres(GenreRepository().let { runBlocking { it.getGenres() } })
        check(genres.size >= 2)
        val query = ArchiveQuery(genreId = genres[0].id, server = FilterType.BY_YEAR)
        val handle = androidx.lifecycle.SavedStateHandle()
        lateinit var vm: com.filmex.app.ui.movies.MoviesViewModel
        instrumentation.runOnMainSync {
            vm = com.filmex.app.ui.movies.MoviesViewModel(handle)
            repeat(3) {
                vm.select(ArchiveQuery(genreId = genres[1].id))
                vm.select(query)
            }
        }
        until("Latest query wins") { !vm.isLoading && vm.movies.isNotEmpty() }
        val first = vm.movies
        assertTrue(first.all { it.type == "movie" && it.genres.any { g -> g.id == query.genreId } })
        instrumentation.runOnMainSync { vm.nextPage() }
        until("Second archive page") { !vm.isLoadingMore && vm.currentPage == 1 }
        check(vm.movies.size > first.size && vm.movies.take(first.size) == first)
        assertEquals(vm.movies.size,vm.movies.distinctBy { it.id }.size)
        val country = vm.movies.flatMap { it.country }.first { it.id > 0 }
        val selected = ArchiveQuery(filters = Refinement(countryId = country.id))
        instrumentation.runOnMainSync { vm.select(selected) }
        until("Mixed country query") { !vm.isLoading && vm.currentPage == 0 }
        assertNull(vm.errorMessage)
        assertTrue(vm.movies.isNotEmpty())
        assertTrue(vm.movies.all { it.type == "movie" && it.country.any { area -> area.id == country.id } })
        assertEquals(selected, handle.get<ArchiveQuery>("query"))
    }

    @Test fun following() {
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
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            until("Cold start deep link") { shown("در حال دنبال کردن") }
            click("در حال دنبال کردن")
            click("لغو دنبال کردن")
            until("Unfollow") { record() == null && shown("دنبال کردن سریال") }
            capture("follow")
            click("دنبال کردن سریال")
            until("Follow") {
                record()?.archive?.size == chapters(seasons)?.size && shown("در حال دنبال کردن")
            }
            ui.waitForIdle()
            fun backFromDetails() {
                until("Series activity resumed and focused") {
                    var ready = false
                    scenario.onActivity { host ->
                        ready = host.hasWindowFocus() &&
                            host.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.RESUMED
                    }
                    ready
                }
                androidx.test.espresso.Espresso.pressBack()
            }
            backFromDetails()
            until("Returned to home") { !shown("در حال دنبال کردن") && shown("سریال‌های من") }
            ui.waitForIdle()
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
            val seen = baseline.first()
            SeriesFeed.mark(app, WatchedEpisode(show.id,seen.season,seen.episode), true)
            until("First episode marked") { StorageUtils.isEpisodeWatched(app, show.id,seen.season,seen.episode) }
            until("New episode badge") { shown("۱ قسمت جدید") }
            capture("my-series")
            val notification = nm.activeNotifications.single { n -> n.id == show.id }
            assertEquals(Check.UPDATED, scan(seasons))
            assertEquals(notification.postTime, nm.activeNotifications.single { n -> n.id == show.id }.postTime)
            shell("cmd statusbar expand-notifications")
            capture("notification")
            shell("cmd statusbar collapse")
            until("Activity focused after shade") {
                var focused = false
                scenario.onActivity { activity -> focused = activity.hasWindowFocus() }
                focused
            }
            ui.waitForIdle()
            notification.notification.contentIntent.send()
            until("Notification opens correct series") { shown("در حال دنبال کردن") && record()?.unseen?.isEmpty() == true }
            // Complete the notification round trip before tearing down the activity.
            ui.waitForIdle()
            backFromDetails()
            until("Back to the series library after opening the alert") {
                shown("باقی‌مانده") && !shown("در حال دنبال کردن")
            }
            ui.waitForIdle()
            SeriesFeed.mark(app, WatchedEpisode(show.id,seen.season,seen.episode), false)
            SeriesFeed.remove(app,show.id)
            until("Removed") { record() == null }
            ui.waitForIdle()
        }
    }

    @Test fun noPermission() {
        assertFalse(EpisodeAlerts.allowed(app))
        val db = app.getSystemService(NotificationManager::class.java)
        val show = Series(615,"serie","آزمون","",0,0.0,0.0,null,"","",emptyList(),emptyList())
        val episodes = (1..3).map { Episode(it,"قسمت $it","",null,"",emptyList()) }
        fun page(n: Int) = listOf(Season(7,"فصل ۱",episodes.take(n)))
        SeriesFeed.follow(app,show,page(1))
        until("Follow without permission") { SeriesFeed.state.value?.shows?.containsKey(show.id) == true }
        val state = runBlocking { SeriesFeed.refresh(app, manual = true) { page(3) } }
        assertEquals(Check.UPDATED,state)
        assertEquals(2, SeriesFeed.state.value?.shows?.get(show.id)?.unseen?.size)
        assertTrue(db.activeNotifications.none { it.id == show.id })
        SeriesFeed.mark(app,WatchedEpisode(615,7,1),true)
        until("Mark seen") { StorageUtils.isEpisodeWatched(app,615,7,1) }
    }

    @Test fun restored() {
        val show = checkNotNull(runBlocking { SeriesFeed.read(app) }.shows[615])
        assertEquals(2,show.unseen.size)
        assertEquals(1,show.progress(StorageUtils.loadAllWatchedEpisodes(app),emptyList()).count)
        SeriesFeed.mark(app,WatchedEpisode(615,7,1),false)
        until("Mark unseen") { !StorageUtils.isEpisodeWatched(app,615,7,1) }
        SeriesFeed.remove(app,615)
        until("Remove persisted show") { SeriesFeed.state.value?.shows?.containsKey(615) == false }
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
                    if (suite == "tv") {
                        fun center() = instrumentation.runOnMainSync {
                            assertTrue(player.onKeyDown(android.view.KeyEvent.KEYCODE_DPAD_CENTER, null))
                        }
                        center()
                        val paused = position(player)
                        Thread.sleep(900)
                        assertTrue(position(player) - paused < 200L)
                        center()
                        until("Playback resumes with the remote") { position(player) > paused + 500L }
                    }
                    return
                }
                check(!app.getSharedPreferences("experience",0).getBoolean("pip_auto",false))
                instrumentation.runOnMainSync { player.enterFloating() }
                until("Enter PiP") { player.inFloatingMode }
                val start = position(player)
                until("Position advances while floating", 15000L) { position(player) > start + 3500L }
                check(player.inFloatingMode)
                capture("pip")
                if (suite == "features") {
                    inspectFloatingWindow(player)
                }
            } finally {
                instrumentation.runOnMainSync { player.finish() }
            }
            until("Closed PiP") { player.isDestroyed }
        }
    }

    private fun inspectFloatingWindow(player: VideoPlayerActivity) {
        val service = instrumentation.uiAutomation
        val options = service.serviceInfo
        options.flags = options.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
            AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        service.serviceInfo = options
        val rect = Rect()
        // SurfaceView-only PiP windows may have no accessibility root.
        val screen = Rect()
        instrumentation.runOnMainSync {
            rect.set(player.windowManager.currentWindowMetrics.bounds)
            screen.set(player.windowManager.maximumWindowMetrics.bounds)
        }
        val overlay = service.windows.firstOrNull { it.isInPictureInPictureMode }
        overlay?.getBoundsInScreen(rect)
        android.util.Log.i("FilmexDevice", "bounds=$rect screen=$screen overlay=${overlay != null}")
        check(player.isInPictureInPictureMode && !rect.isEmpty)
        check(rect.width() > rect.height())
        check(rect.width() < screen.width() && rect.height() < screen.height()) {
            "The pinned surface still covers the full screen"
        }
        val start = position(player)
        shell("input tap ${rect.centerX()} ${rect.centerY()}")
        val buttons = service.windows.mapNotNull { it.root }.flatMap { root ->
            root.findAccessibilityNodeInfosByViewId("com.android.systemui:id/expand_button")
        }
        capture("pip-controls")
        android.util.Log.i("FilmexDevice","expandButtons=${buttons.size}")
        if (buttons.isNotEmpty()) buttons.first().performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
        else {
            // The accessibility overlay is not exposed on some emulator images.
            val back = android.content.Intent(player, VideoPlayerActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            instrumentation.runOnMainSync { player.startActivity(back) }
        }
        until("Expand the same player") { !player.inFloatingMode && !player.isDestroyed }
        until("Playback continues from PiP") { position(player) > start + 300L }
        app.getSharedPreferences("experience",0).edit().putBoolean("pip_auto",true).commit()
        try {
            shell("input keyevent KEYCODE_MEDIA_PAUSE")
            instrumentation.runOnMainSync {
                player.onKeyDown(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE, null)
                player.onKeyDown(android.view.KeyEvent.KEYCODE_MEDIA_PLAY, null)
            }
            val beforeHome = position(player)
            until("Resumed playback") { position(player) > beforeHome + 500 }
            shell("input keyevent KEYCODE_HOME")
            until("Auto PiP on Home") { player.inFloatingMode }
            until("Playing after Home") { position(player) > beforeHome + 3000L }
            capture("pip-auto")
        } finally {
            app.getSharedPreferences("experience",0).edit().remove("pip_auto").commit()
        }
    }

    @Test fun invalidCertificate() {
        val ca = HeldCertificate.Builder().certificateAuthority(0).build()
        val now = System.currentTimeMillis()
        val expired = HeldCertificate.Builder().signedBy(ca).addSubjectAlternativeName("localhost")
            .validityInterval(now-172800000L, now-86400000L).build()
        val trust = HandshakeCertificates.Builder().addTrustedCertificate(ca.certificate).build()
        MockWebServer().use { endpoint ->
            endpoint.useHttps(HandshakeCertificates.Builder().heldCertificate(expired, ca.certificate)
                .build().sslSocketFactory(), false)
            endpoint.start()
            val client = Transfers.client.newBuilder().sslSocketFactory(trust.sslSocketFactory(), trust.trustManager).build()
            val request = okhttp3.Request.Builder().url(endpoint.url("/movie(2026).mp4")).build()
            val error = runCatching { client.newCall(request).execute().close() }.exceptionOrNull()
            assertEquals(0,endpoint.requestCount)
            val failure = checkNotNull(error)
            val chain = generateSequence(failure) { it.cause }.take(18).toList()
            val result = explainFailure(2001,failure,true).kind
            val validator = chain.filterIsInstance<java.security.cert.CertPathValidatorException>().firstOrNull()
            val hasLeaf = validator?.certPath?.certificates?.contains(expired.certificate) == true
            android.util.Log.i("FilmexDevice","expired handshake=$result leaf=$hasLeaf " +
                chain.joinToString("/") { it.javaClass.simpleName })
            // Some Android providers only expose an opaque certificate error.
            if (hasLeaf || chain.any { it is java.security.cert.CertificateExpiredException }) {
                assertEquals(FailureKind.CERT_TIME, result)
            } else {
                assertTrue(result == FailureKind.CERT || result == FailureKind.CERT_TIME)
            }
            val path = java.security.cert.CertificateFactory.getInstance("X.509")
                .generateCertPath(listOf(expired.certificate))
            val opaque = java.security.cert.CertPathValidatorException("rejected", null, path, 0)
            assertEquals(FailureKind.CERT_TIME, explainFailure(2001,opaque,true).kind)
        }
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

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun compareTransports() {
        val policy = android.security.NetworkSecurityPolicy.getInstance()
        val peerHost = "peer.tci.229.cdnzo.com"
        assertTrue(policy.isCleartextTrafficPermitted(peerHost))
        assertTrue(policy.isCleartextTrafficPermitted("new-provider.invalid"))
        val api = nonMediaClientBuilder().build()
        assertTrue(api.connectionSpecs.all { it.isTls })
        assertFalse(api.followSslRedirects)
        val denied = androidx.media3.datasource.HttpDataSource.CleartextNotPermittedException(
            java.io.IOException(), androidx.media3.datasource.DataSpec(android.net.Uri.parse("http://example.invalid/")))
        assertEquals(FailureKind.BLOCKED, explainFailure(2000, RouteFailure("open", denied), true).kind)
        android.util.Log.i("FilmexRoute", "PASS platform=policy HTTP media supported and non-media TLS enforced")
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        val peer = HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
        val original = javax.net.ssl.HttpsURLConnection.getDefaultSSLSocketFactory()
        val previous = Transfers.client
        val bytes = instrumentation.context.assets.open("feature.mp4").use { it.readBytes() }
        val ranges = CopyOnWriteArrayList<String>()
        MockWebServer().use { server ->
            server.useHttps(HandshakeCertificates.Builder().heldCertificate(cert).build().sslSocketFactory(), false)
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    if (request.path == "/%5B01%5D%20start") return MockResponse().setResponseCode(302)
                        .setHeader("Location", "/movie.mp4")
                    val range = request.getHeader("Range")
                    val offset = range?.substringAfter("=")?.substringBefore("-")?.toInt() ?: 0
                    val result = MockResponse().setHeader("Content-Type", "video/mp4")
                    if (range != null) {
                        ranges.add(range)
                        result.setResponseCode(206).setHeader("Content-Range", "bytes $offset-${bytes.lastIndex}/${bytes.size}")
                    }
                    return result.setBody(okio.Buffer().write(bytes, offset, bytes.size-offset))
                }
            }
            server.start()
            val url = server.url("/").toString() + "[01] start"
            val probe = platformHttp().createDataSource()
            try {
                probe.open(androidx.media3.datasource.DataSpec(android.net.Uri.parse("$url?private=hidden")))
                fail("Untrusted certificate accepted")
            } catch (e: RouteFailure) {
                assertTrue(e.summary.contains("stage=open"))
                assertFalse(e.summary.contains("hidden"))
                assertTrue(generateSequence<Throwable>(e) { it.cause }.any { it is javax.net.ssl.SSLException })
            } finally { probe.close() }
            try {
                // Only in the isolated test process, trust the ephemeral localhost certificate.
                javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(peer.sslSocketFactory())
                Transfers.client = previous.newBuilder().sslSocketFactory(peer.sslSocketFactory(),peer.trustManager).build()
                val spec = androidx.media3.datasource.DataSpec.Builder().setUri(url).setPosition(4096).build()
                for (platform in listOf(false, true)) {
                    val data = if (platform) platformHttp().createDataSource()
                        else androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(Transfers.client).createDataSource()
                    try {
                        data.open(spec)
                        assertEquals("/movie.mp4", data.uri?.path)
                        val sample = ByteArray(1)
                        assertEquals(1, data.read(sample,0,1))
                        assertEquals(bytes[4096],sample[0])
                        assertTrue(ranges.contains("bytes=4096-"))
                        ranges.clear()
                    } finally { data.close() }
                    lateinit var player: androidx.media3.exoplayer.ExoPlayer
                    instrumentation.runOnMainSync {
                        player = androidx.media3.exoplayer.ExoPlayer.Builder(app)
                            .setMediaSourceFactory(if (platform) platformPlayback(app) else filmexMediaSource(app)).build()
                        player.setMediaItem(androidx.media3.common.MediaItem.fromUri(url))
                        player.prepare()
                        player.play()
                    }
                    fun current(): Long {
                        var value = 0L
                        instrumentation.runOnMainSync { value = player.currentPosition }
                        return value
                    }
                    try {
                        until("start platform=$platform") { current() > 600 }
                        instrumentation.runOnMainSync { player.seekTo(25000) }
                        until("seek platform=$platform") { current() > 26000 }
                        val point = current()
                        until("continue platform=$platform") { current() > point + 600 }
                        android.util.Log.i("FilmexRoute","PASS platform=$platform redirect range start seek continue")
                    } finally { instrumentation.runOnMainSync { player.release() } }
                }
            } finally {
                Transfers.client = previous
                javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(original)
            }
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    @Test fun adaptiveAndRetry() {
        compareTransports()
        val server = MockWebServer()
        val cert = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
        server.useHttps(HandshakeCertificates.Builder().heldCertificate(cert).build().sslSocketFactory(), false)
        val peer = HandshakeCertificates.Builder().addTrustedCertificate(cert.certificate).build()
        val previous = Transfers.client
        val requests = CopyOnWriteArrayList<String>()
        val assets = instrumentation.context.assets
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty().removePrefix("/")
                requests.add(path)
                if (path == "%5B01%5D%20episode.mp4") return MockResponse().setHeader("Content-Type","video/mp4")
                    .setBody(okio.Buffer().write(assets.open("feature.mp4").use { it.readBytes() }))
                if (path == "clip(1).mp4") return MockResponse().setResponseCode(404)
                val name = if (path == "clip%281%29.mp4") "feature.mp4" else path
                if (name == "retry.mp4" && requests.count { it == name } == 1) {
                    return MockResponse().setResponseCode(503)
                }
                if (name == "retry.mp4") return MockResponse().setResponseCode(302).setHeader("Location", "/feature.mp4")
                if (name == "blocked") return MockResponse().setResponseCode(302)
                    .setHeader("Location", "https://foreign.invalid/blocked")
                if (name !in assets.list("").orEmpty()) return MockResponse().setResponseCode(404)
                val mime = when (name.substringAfterLast(".")) {
                    "m3u8" -> "application/vnd.apple.mpegurl"
                    "ts" -> "video/mp2t"
                    "mpd" -> "application/dash+xml"
                    else -> "video/mp4"
                }
                val bytes = assets.open(name).use { it.readBytes() }
                return MockResponse().setHeader("Content-Type", mime).setBody(okio.Buffer().write(bytes))
            }
        }
        server.start()
        val plain = MockWebServer()
        plain.dispatcher = server.dispatcher
        plain.start()
        val oldTls = javax.net.ssl.HttpsURLConnection.getDefaultSSLSocketFactory()
        try {
            javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(peer.sslSocketFactory())
            Transfers.client = previous.newBuilder().sslSocketFactory(peer.sslSocketFactory(), peer.trustManager).build()
            val blocked = okhttp3.Request.Builder().url(server.url("/blocked")).build()
            val failure = runCatching { Transfers.client.newCall(blocked).execute().close() }.exceptionOrNull()
            assertTrue(failure is UnsafeMediaRoute)
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                lateinit var host: MainActivity
                scenario.onActivity { host = it }
                until("Home") { shown("خانه") }
                for ((i, name) in listOf("retry.mp4", "stream.m3u8", "stream.mpd", "clip(1).mp4", "[01] episode.mp4").withIndex()) {
                    val source = Source(i+100,"360p",name.substringAfter("."), if (i == 4) plain.url("/").toString() + name else server.url("/"+name).toString())
                    val player = play(host,source)
                    try {
                        until("No playback for $name") { position(player) > 400L }
                        when (i) {
                            0 -> {
                                assertEquals(2,requests.count { it == "retry.mp4" })
                                assertTrue(requests.contains("feature.mp4"))
                            }
                            1 -> assertTrue(requests.any { it.endsWith(".ts") })
                            2 -> assertTrue(requests.any { it.endsWith(".m4s") })
                            4 -> assertTrue(requests.contains("%5B01%5D%20episode.mp4"))
                            3 -> assertEquals(listOf("clip(1).mp4","clip%281%29.mp4"),
                                requests.filter { it.startsWith("clip") }.take(2))
                        }
                    } finally {
                        instrumentation.runOnMainSync { player.finish() }
                        until("Player closed") { player.isDestroyed }
                    }
                }
                for (endpoint in listOf(plain, server)) {
                    val url = endpoint.url("/feature.mp4").toString()
                    val movieTrailer = org.json.JSONObject().put("trailer_url", url).videoPreview()
                    assertEquals(url, movieTrailer)
                    val raw = org.json.JSONObject("""{"id":9,"episodes":[
                        {"id":41,"title":"تیزر","sources":[{"quality":"720p","url":"$url"}]},
                        {"id":42,"title":"قسمت ۱","sources":[{"quality":"720p","url":"$url"}]}
                    ]}""")
                    val season = SeasonsRepository().parseSeason(raw)
                    assertEquals(42, season.episodes.single().id)
                    assertEquals(url, season.trailer)
                    for (clip in listOf(movieTrailer, season.trailer)) {
                        val before = requests.count { it == "feature.mp4" }
                        scenario.onActivity { activity ->
                            activity.setContent {
                                androidx.compose.foundation.layout.Column {
                                    com.filmex.app.screens.InlinePreview(clip, "")
                                }
                            }
                        }
                        ui.onNodeWithContentDescription(app.getString(R.string.preview_play)).performClick()
                        // Compose uses its own clock in tests. Flush the click and AndroidView mount
                        // before observing the Media3 clock, and read the currently resumed host.
                        ui.waitForIdle()
                        var state = "not mounted"
                        ui.waitUntil(20000L) {
                            var playing = false
                            scenario.onActivity { activity ->
                                val inline = (activity.window.decorView as android.view.ViewGroup).descendants
                                    .filterIsInstance<androidx.media3.ui.PlayerView>().firstOrNull()?.player
                                state = "state=${inline?.playbackState} play=${inline?.playWhenReady} error=${inline?.playerError?.errorCode}"
                                playing = (inline?.currentPosition ?: 0L) > 400L
                            }
                            playing
                        }
                        check(requests.count { it == "feature.mp4" } > before) { state }
                        scenario.onActivity { activity -> activity.setContent {} }
                        ui.waitForIdle()
                    }
                }
            }
        } finally {
            javax.net.ssl.HttpsURLConnection.setDefaultSSLSocketFactory(oldTls)
            plain.shutdown()
            Transfers.client = previous
            server.shutdown()
        }
    }
}
