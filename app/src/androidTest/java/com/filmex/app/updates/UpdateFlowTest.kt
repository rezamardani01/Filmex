package com.filmex.app.updates

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.os.PatternMatcher
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.platform.app.InstrumentationRegistry
import com.filmex.app.BuildConfig
import com.filmex.app.MainScreen
import com.filmex.app.R
import com.filmex.app.navigation.AppScreens
import com.filmex.app.screens.SettingsScreen
import com.filmex.app.ui.theme.FilmexTheme
import com.filmex.app.ui.theme.LocalMotion
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import org.junit.*
import org.junit.Assert.*

class UpdateFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext
    private val store = UpdateStore(app, "filmex_test_updates")
    private val gallery = InstrumentationRegistry.getArguments().getString("updatesGallery") == "true"
    private val time = AtomicLong(System.currentTimeMillis())
    private val requests = AtomicInteger()

    @Before fun reset() {
        app.getSharedPreferences("filmex_test_updates", 0).edit().clear().commit()
    }

    private fun release(): FilmexRelease {
        if (gallery) return checkNotNull(parseRelease(instrumentation.context.assets.open("latest.json")
            .bufferedReader().use { it.readText() }))
        return FilmexRelease("2.0.0", time.get(), 23456789, "توضیحات آزمایشی انتشار\n".repeat(45))
    }

    private fun waitFor(label: Int, visible: Boolean = true) {
        val text = app.getString(label)
        compose.waitUntil(20000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() == visible }
    }

    private fun click(label: Int) {
        waitFor(label)
        compose.onAllNodesWithText(app.getString(label))[0].performClick()
        compose.waitForIdle()
    }

    private fun verifyOfficialLink(label: Int, path: String) {
        val filter = IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addDataScheme("https")
            addDataAuthority("github.com", null)
            addDataPath(path, PatternMatcher.PATTERN_LITERAL)
        }
        val monitor = instrumentation.addMonitor(filter, Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true)
        try {
            click(label)
            assertEquals(1, monitor.hits)
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun capture(name: String) {
        if (!gallery) return
        Thread.sleep(1300)
        val image = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        app.filesDir.resolve("$name.png").outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        image.recycle()
    }

    @Test fun modalActionsAndReentry() {
        val actual = release()
        var result = actual
        lateinit var model: UpdateModel
        compose.setContent {
            model = viewModel { UpdateModel(store, "0.0.0", {
                requests.incrementAndGet()
                ReleaseResult.Checked(result)
            }, time::get) }
            FilmexTheme { MainScreen() }
        }
        waitFor(R.string.update_title)
        compose.onNodeWithText(app.getString(R.string.update_get)).assertIsDisplayed()
        compose.onNodeWithText(app.getString(R.string.update_ignore)).assertIsDisplayed()
        compose.onNodeWithText(versionText(actual.version)).assertExists()
        compose.onNodeWithText(actual.notes).assertExists()
        if (gallery) Thread.sleep(4500)
        capture("update-offer")
        click(R.string.update_remind)
        waitFor(R.string.update_title, false)
        val reminder = time.get() + SNOOZE_MS
        assertEquals(reminder, store.read().remindAt)
        compose.runOnIdle { model.onEntry() }
        assertEquals(1, requests.get())
        time.set(reminder - 1)
        compose.runOnIdle { model.onEntry() }
        compose.waitUntil(10000) { !model.checking }
        assertEquals(2, requests.get())
        assertNull(model.offer)
        time.incrementAndGet()
        compose.runOnIdle { model.onEntry() }
        click(R.string.update_ignore)
        waitFor(R.string.update_title, false)
        assertEquals(actual.version, store.read().ignored)
        compose.runOnIdle { model.onEntry() }
        assertNull(model.offer)
        result = actual.copy(version = "99999.0.0")
        time.addAndGet(CACHE_MS)
        compose.runOnIdle { model.onEntry() }
        waitFor(R.string.update_title)
        verifyOfficialLink(R.string.update_get, "/rezamardani01/Filmex/releases/latest/download/Filmex-universal.apk")
        waitFor(R.string.update_title, false)
        compose.runOnIdle { model.onEntry() }
        assertNull(model.offer)
    }

    @Test fun preferencesAndManualOverride() {
        store.read()
        store.save(UpdateHistory(automatic = false, ignored = "3.0.0"))
        var result = release().copy(version = BuildConfig.VERSION_NAME)
        lateinit var model: UpdateModel
        compose.setContent {
            model = viewModel { UpdateModel(store, BuildConfig.VERSION_NAME, {
                requests.incrementAndGet()
                ReleaseResult.Checked(result)
            }, time::get) }
            FilmexTheme {
                CompositionLocalProvider(LocalMotion provides false) {
                    UpdateHost(AppScreens.Settings.route, model) { modifier ->
                        Surface(modifier) { SettingsScreen() }
                    }
                }
            }
        }
        compose.waitUntil(10000) { model.ready }
        assertEquals(0, requests.get())
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(7)
        click(R.string.update_settings)
        click(R.string.ui_check_for_updates)
        waitFor(R.string.message_app_is_up_to_date)
        assertEquals(1, requests.get())
        assertEquals(time.get(), store.read().checkedAt)
        compose.onNodeWithText(app.getString(R.string.update_auto)).performClick()
        compose.runOnIdle { assertTrue(store.read().automatic) }
        capture("update-settings")
        verifyOfficialLink(R.string.update_history, "/rezamardani01/Filmex/releases")
        result = result.copy(version = "3.0.0")
        click(R.string.ui_check_for_updates)
        waitFor(R.string.update_title)
        click(R.string.update_remind)
        waitFor(R.string.update_title, false)
        assertEquals(2, requests.get())
    }

    @Test fun deferredUntilHomeAndLimitedAcrossEntries() {
        val release = release()
        lateinit var model: UpdateModel
        val route = androidx.compose.runtime.mutableStateOf(AppScreens.Movies.route)
        compose.setContent {
            model = viewModel { UpdateModel(store, "0.0.0", {
                if (requests.incrementAndGet() == 1) ReleaseResult.Checked(release)
                else ReleaseResult.Limited(time.get() + 60000L)
            }, time::get) }
            FilmexTheme { UpdateHost(route.value, model) { } }
        }
        compose.waitUntil(10000) { model.offer != null }
        compose.onNodeWithText(app.getString(R.string.update_title)).assertDoesNotExist()
        compose.runOnIdle { route.value = AppScreens.Home.route }
        click(R.string.update_ignore)
        waitFor(R.string.update_title, false)
        time.addAndGet(CACHE_MS)
        compose.runOnIdle { model.onEntry() }
        compose.waitUntil(10000) { !model.checking }
        assertEquals(2, requests.get())
        assertNull(model.offer)
        assertEquals(0, model.message)
        assertEquals(time.get() + 60000L, store.read().limitedUntil)
        compose.runOnIdle {
            model.onEntry()
            model.manual(AppScreens.Settings.route)
        }
        assertEquals(2, requests.get())
        assertEquals(R.string.update_rate_limited, model.message)
    }

    @Test fun cachePersistsAndFailureIsQuiet() {
        val release = release()
        store.read()
        store.save(UpdateHistory(checkedAt = time.get(), cached = release))
        lateinit var model: UpdateModel
        compose.setContent {
            model = viewModel { UpdateModel(store, "0.0.0", {
                requests.incrementAndGet()
                ReleaseResult.Failed
            }, time::get) }
            FilmexTheme { UpdateHost(AppScreens.Home.route, model) { } }
        }
        click(R.string.update_remind)
        waitFor(R.string.update_title, false)
        assertEquals(0, requests.get())
        time.addAndGet(SNOOZE_MS)
        compose.runOnIdle { model.onEntry() }
        compose.waitUntil(10000) { !model.checking }
        assertEquals(1, requests.get())
        assertNull(model.offer)
        assertEquals(0, model.message)
        assertEquals(release, store.read().cached)
        compose.runOnIdle { model.onEntry() }
        assertEquals(1, requests.get())
    }
}
