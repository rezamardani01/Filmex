package com.filmex.app.updates

import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmex.app.BuildConfig
import com.filmex.app.R
import com.filmex.app.navigation.AppScreens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val CACHE_MS = 12L * 60 * 60 * 1000
internal const val SNOOZE_MS = 24L * 60 * 60 * 1000
private const val FAILURE_DELAY = 10L * 60 * 1000

internal data class UpdateHistory(
    val automatic: Boolean = true,
    val checkedAt: Long = 0,
    val cached: FilmexRelease? = null,
    val retryAt: Long = 0,
    val limitedUntil: Long = 0,
    val remindAt: Long = 0,
    val ignored: String? = null
) {
    fun fresh(now: Long) = checkedAt > 0 && now - checkedAt in 0 until CACHE_MS

    fun canPrompt(release: FilmexRelease, installed: String, now: Long, manual: Boolean): Boolean {
        val latest = SemanticVersion.parse(release.version) ?: return false
        val current = SemanticVersion.parse(installed) ?: return false
        if (!latest.stable || latest <= current) return false
        if (manual) return true
        val skipped = ignored?.let(SemanticVersion::parse)
        return automatic && now >= remindAt && (skipped == null || latest > skipped)
    }
}

internal class UpdateStore(context: Context, private val name: String = "filmex_updates") {
    private val app = context.applicationContext
    private val prefs by lazy { app.getSharedPreferences(name, Context.MODE_PRIVATE) }

    fun read(): UpdateHistory = with(prefs) {
        UpdateHistory(getBoolean("auto", true), getLong("checked", 0),
            getString("version", null)?.let {
                FilmexRelease(it, getLong("published", 0).takeIf { value -> value > 0 },
                    getLong("size", 0).takeIf { value -> value > 0 }, getString("notes", "").orEmpty())
            }, getLong("retry", 0), getLong("limit", 0), getLong("remind", 0), getString("ignored", null))
    }

    fun save(history: UpdateHistory) = with(history) {
        prefs.edit().putBoolean("auto", automatic).putLong("checked", checkedAt)
            .putLong("retry", retryAt).putLong("limit", limitedUntil).putLong("remind", remindAt)
            .putString("ignored", ignored).putString("version", cached?.version)
            .putString("notes", cached?.notes).putLong("size", cached?.bytes ?: 0L)
            .putLong("published", cached?.published ?: 0L).apply()
    }
}

internal data class UpdateOffer(val release: FilmexRelease, val origin: String?)

internal val LocalUpdates = staticCompositionLocalOf<UpdateModel> { error("Missing Filmex update host") }

internal class UpdateModel(
    private val store: UpdateStore,
    val installed: String = BuildConfig.VERSION_NAME,
    private val fetch: () -> ReleaseResult = ReleaseClient()::fetch,
    private val now: () -> Long = System::currentTimeMillis
) : ViewModel() {
    var history by mutableStateOf(UpdateHistory())
        private set
    var ready by mutableStateOf(false)
        private set
    var checking by mutableStateOf(false)
        private set
    var message by mutableIntStateOf(0)
        private set
    var offer by mutableStateOf<UpdateOffer?>(null)
        private set
    private var entered = false
    private var downloaded: String? = null
    private var manualOrigin: String? = null

    init {
        viewModelScope.launch {
            history = withContext(Dispatchers.IO) { store.read() }
            ready = true
            if (entered) onEntry()
        }
    }

    private fun save(value: UpdateHistory) {
        history = value
        store.save(value)
    }

    fun onEntry() {
        entered = true
        if (!ready || !history.automatic || checking || offer != null) return
        val time = now()
        if (history.fresh(time)) consider(null)
        else if (time >= maxOf(history.retryAt, history.limitedUntil)) check(null)
    }

    fun manual(origin: String) {
        if (!ready || checking) return
        if (now() < history.limitedUntil) {
            message = R.string.update_rate_limited
            return
        }
        offer = null
        check(origin)
    }

    private fun check(origin: String?) {
        checking = true
        manualOrigin = origin
        message = 0
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { fetch() }
            val time = now()
            val manual = manualOrigin != null
            when (result) {
                is ReleaseResult.Checked -> {
                    save(history.copy(checkedAt = time, cached = result.release, retryAt = 0, limitedUntil = 0))
                    if (origin == null || manual) consider(origin)
                }
                is ReleaseResult.Limited -> {
                    save(history.copy(limitedUntil = result.until))
                    if (manual) message = R.string.update_rate_limited
                }
                ReleaseResult.Failed -> {
                    save(history.copy(retryAt = time + FAILURE_DELAY))
                    if (manual) message = R.string.message_unable_to_check_for_updates
                }
            }
            manualOrigin = null
            checking = false
        }
    }

    private fun consider(origin: String?) {
        val release = history.cached
        val manual = origin != null
        if (release != null && history.canPrompt(release, installed, now(), manual) &&
            (manual || downloaded != release.version)) {
            offer = UpdateOffer(release, origin)
        } else if (manual) {
            message = when {
                release == null -> R.string.no_release
                SemanticVersion.parse(installed) == null -> R.string.release_unknown
                else -> R.string.message_app_is_up_to_date
            }
        }
    }

    fun automatic(enabled: Boolean) {
        if (!ready) return
        save(history.copy(automatic = enabled))
        if (!enabled && offer?.origin == null) offer = null
    }

    fun routeChanged(route: String?) {
        if (manualOrigin != route) manualOrigin = null
        if (offer?.origin != null && offer?.origin != route) offer = null
        if (route != AppScreens.Settings.route && route != AppScreens.About.route) message = 0
    }

    fun later() {
        if (offer == null) return
        save(history.copy(remindAt = now() + SNOOZE_MS))
        offer = null
    }

    fun ignore() {
        val release = offer?.release ?: return
        save(history.copy(ignored = release.version, remindAt = 0))
        offer = null
    }

    fun openedDownload() {
        downloaded = offer?.release?.version
        offer = null
    }
}
