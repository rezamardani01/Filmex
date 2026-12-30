package com.filmex.app.following

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.*
import com.filmex.app.data.model.*
import com.filmex.app.data.repository.SeasonsRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.*
import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

internal const val SIX_HOURS = 6 * 60 * 60 * 1000L
private const val JOB = "filmex-following"

@Serializable
internal data class Library(
    val shows: Map<Int,Subscription> = emptyMap(),
    val alerts: Boolean = true, val wifi: Boolean = false, val lastSuccess: Long = 0
)

internal enum class Check { IDLE, BUSY, UPDATED, WIFI, OFFLINE, INCOMPLETE, EMPTY }

internal object SeriesFeed {
    private val lock = Mutex()
    private val sync = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Keep rapid toggles in submission order, even while a refresh is waiting for I/O.
    private val changes = Dispatchers.IO.limitedParallelism(1)
    private val codec = Json { ignoreUnknownKeys = true }
    private val data = MutableStateFlow<Library?>(null)
    val state = data.asStateFlow()
    val check = MutableStateFlow(Check.IDLE)
    private val changed = MutableStateFlow(0)
    val revision = changed.asStateFlow()

    fun mark(c: Context, item: WatchedEpisode, watched: Boolean) {
        val app = c.applicationContext
        scope.launch(changes) {
            if (watched) {
                com.filmex.app.utils.StorageUtils.saveWatchedEpisode(app, item)
                com.filmex.app.History.remove(app, com.filmex.app.WatchPoint(item.seriesId, "", "", item.seasonId, item.episodeId))
            } else com.filmex.app.utils.StorageUtils.removeWatchedEpisode(app, item.seriesId, item.seasonId, item.episodeId)
            changed.update { it + 1 }
        }
    }

    private fun prefs(app: Context) = app.getSharedPreferences("series_feed", Context.MODE_PRIVATE)
    private fun load(app: Context): Library {
        return data.value ?: run {
            val raw = prefs(app).getString("subscriptions", null)
            val library = raw?.let { runCatching { codec.decodeFromString<Library>(it) }.getOrNull() } ?: Library()
            data.value = library
            library
        }
    }
    suspend fun read(c: Context) = withContext(Dispatchers.IO) { lock.withLock { load(c) } }

    private fun save(app: Context, value: Library) {
        if (value == data.value) return
        check(prefs(app).edit().putString("subscriptions", codec.encodeToString(value)).commit())
        data.value = value
    }

    private fun update(c: Context, change: (Library) -> Library) {
        val app = c.applicationContext
        scope.launch(changes) {
            lock.withLock {
                val previous = load(app)
                val next = change(previous)
                save(app, next)
                if (previous.shows.isEmpty() != next.shows.isEmpty()) schedule(app,next)
                previous.shows.forEach { (id, _) ->
                    if (!next.alerts || next.shows[id]?.alerts != true || next.shows[id]?.unseen.isNullOrEmpty())
                        EpisodeAlerts.cancel(app,id)
                }
                check.value = Check.IDLE
            }
        }
    }

    fun follow(c: Context, series: Series, seasons: List<Season>) = update(c) { old ->
        val snapshot = chapters(seasons).orEmpty()
        if (series.id in old.shows) old else old.copy(shows = old.shows + (series.id to
            Subscription(series.copy(trailer = null), snapshot, if (snapshot.isEmpty()) 0 else System.currentTimeMillis())))
    }
    fun remove(c: Context, id: Int) = update(c) { it.copy(shows = it.shows - id) }
    fun alerts(c: Context, enabled: Boolean) = update(c) { it.copy(alerts = enabled) }
    fun wifi(c: Context, enabled: Boolean) = update(c) { it.copy(wifi = enabled) }
    fun change(c: Context, id: Int, f: (Subscription) -> Subscription) = update(c) { old ->
        val item = old.shows[id] ?: return@update old
        old.copy(shows = old.shows + (id to f(item)))
    }

    private fun schedule(c: Context, library: Library) {
        val wm = WorkManager.getInstance(c)
        if (library.shows.isEmpty()) {
            wm.cancelUniqueWork(JOB)
            wm.cancelUniqueWork("$JOB-entry")
            return
        }
        val request = PeriodicWorkRequestBuilder<EpisodeWorker>(6, TimeUnit.HOURS)
            .setConstraints(connected()).setInitialDelay(6, TimeUnit.HOURS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES).build()
        wm.enqueueUniquePeriodicWork(JOB, ExistingPeriodicWorkPolicy.KEEP, request)
    }
    private fun connected() = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    private fun expired(show: Subscription, time: Long) = time - show.checked !in 0 until SIX_HOURS
    fun enter(c: Context) {
        val app = c.applicationContext
        scope.launch {
            lock.withLock {
                val lib = load(app)
                if (lib.shows.isEmpty()) return@withLock
                schedule(app,lib)
                if (lib.shows.values.any { expired(it, System.currentTimeMillis()) }) {
                    val request = OneTimeWorkRequestBuilder<EpisodeWorker>().setConstraints(connected())
                        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES).build()
                    WorkManager.getInstance(app).enqueueUniqueWork("$JOB-entry", ExistingWorkPolicy.KEEP, request)
                }
            }
        }
    }

    private fun network(c: Context, wifi: Boolean): Check? {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        if (caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true) return Check.OFFLINE
        if (wifi && !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return Check.WIFI
        return null
    }

    suspend fun refresh(c: Context, manual: Boolean = false,
        get: suspend (Int) -> List<Season> = { SeasonsRepository().getSeasons(it, strict = true) }
    ): Check = withContext(Dispatchers.IO) {
        if (!sync.tryLock()) return@withContext Check.BUSY
        try {
            check.value = Check.BUSY
            val lib = read(c)
            if (lib.shows.isEmpty()) return@withContext Check.EMPTY.also { check.value = it }
            val now = System.currentTimeMillis()
            var failure: Check? = null
            // Sequential by design. Recheck preferences and follow generation across each I/O.
            for ((id, previous) in lib.shows) {
                if (!manual && !expired(previous, now)) continue
                val latest = read(c)
                if (latest.shows[id]?.followed != previous.followed) continue
                val unavailable = network(c, latest.wifi)
                if (unavailable != null) { failure = unavailable; break }
                val entries = try {
                    withTimeoutOrNull(30000L) { chapters(get(id)) }
                } catch (_: Exception) { currentCoroutineContext().ensureActive(); null }
                lock.withLock {
                    val current = load(c)
                    val sub = current.shows[id] ?: return@withLock
                    if (sub.followed != previous.followed) return@withLock
                    val diff = entries?.let { sub.refresh(it, System.currentTimeMillis()) }
                    if (diff == null) { failure = Check.INCOMPLETE; return@withLock }
                    val (next, added) = diff
                    // Persist the IDs before notifying so a reboot cannot resend an episode.
                    save(c,current.copy(shows = current.shows + (id to next)))
                    if (added.isNotEmpty() && current.alerts && sub.alerts) {
                        EpisodeAlerts.post(c, next, added)
                    }
                }
            }
            if (failure == null && (manual || lib.shows.values.any { expired(it,now) })) lock.withLock {
                val current = load(c)
                save(c,current.copy(lastSuccess = System.currentTimeMillis()))
            }
            (failure ?: Check.UPDATED).also { check.value = it }
        } finally {
            if (check.value == Check.BUSY) check.value = Check.IDLE
            sync.unlock()
        }
    }
}

class EpisodeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context,params) {
    override suspend fun doWork(): Result = when (SeriesFeed.refresh(applicationContext)) {
        Check.INCOMPLETE, Check.OFFLINE -> if (runAttemptCount < 3) Result.retry() else Result.failure()
        else -> Result.success()
    }
}
