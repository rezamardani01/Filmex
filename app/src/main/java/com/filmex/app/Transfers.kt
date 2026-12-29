package com.filmex.app

import android.app.*
import android.content.Context
import android.net.*
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File
import java.util.UUID

internal object Transfers {
    private val cleanup = java.util.concurrent.Executors.newSingleThreadExecutor()
    val slots = Semaphore(2)
    val locks = Array(16) { Semaphore(1) }
    @Volatile internal var client = OkHttpClient.Builder().followSslRedirects(false).build()
    fun folder(c: Context) = File(c.noBackupFilesDir, "offline").apply { mkdirs() }
    fun file(c: Context, key: String) = File(folder(c), key)
    fun prefs(c: Context) = c.getSharedPreferences("offline_index", 0)
    fun supported(url: String): Boolean {
        val uri = url.toHttpUrlOrNull() ?: return false
        return uri.username.isEmpty() && uri.password.isEmpty()
    }
    fun add(c: Context, url: String, title: String, quality: String, poster: String): Boolean {
        if (!supported(url)) return false
        val id = UUID.nameUUIDFromBytes(url.toByteArray()).toString()
        val p = prefs(c)
        if (p.contains(id)) return false
        p.edit().putString(id, title).putString("$id.poster", poster).putString("$id.quality", quality).putString("$id.url", url)
            .putBoolean("$id.wifi", p.getBoolean("wifi", false)).apply()
        start(c, id)
        return true
    }
    fun start(c: Context, id: String) {
        val p = prefs(c)
        p.edit().remove("$id.state").apply()
        val req = OneTimeWorkRequestBuilder<FilmWorker>()
            .addTag("transfer:$id")
            .setInputData(workDataOf("id" to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(
                if (p.getBoolean("$id.wifi", false)) NetworkType.UNMETERED else NetworkType.CONNECTED
            ).build()).build()
        WorkManager.getInstance(c).enqueueUniqueWork(id, ExistingWorkPolicy.REPLACE, req)
    }
    fun stop(c: Context, id: String, delete: Boolean) {
        val p = prefs(c)
        val edit = p.edit()
        if (delete) p.all.keys.filter { it.startsWith(id) }.forEach { edit.remove(it) }
        else edit.putString("$id.state", "pause")
        edit.apply()
        WorkManager.getInstance(c).cancelUniqueWork(id)
        if (delete) {
            file(c, id).delete()
            file(c, "$id.part").delete()
            file(c, "$id.m3u8").delete()
            if (file(c, "$id.segments").exists()) cleanup.execute {
                val dir = file(c, "$id.segments")
                if (!p.contains(id)) {
                    dir.listFiles()?.forEach { it.delete() }
                    dir.delete()
                }
            }
        }
    }
}

class FilmWorker(private val c: Context, params: WorkerParameters) : CoroutineWorker(c, params) {
    private val key = inputData.getString("id")!!
    private val p = Transfers.prefs(c)
    private fun notification(percent: Int): ForegroundInfo {
        val nm = c.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
            NotificationChannel("offline", c.getString(R.string.dl_title), NotificationManager.IMPORTANCE_LOW))
        val n = NotificationCompat.Builder(c, "offline").setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(p.getString(key, "")).setOnlyAlertOnce(true).setOngoing(true)
            .setProgress(100, percent, percent == 0).build()
        return ForegroundInfo(key.hashCode() or 1, n, if (Build.VERSION.SDK_INT >= 29)
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0)
    }
    private fun allowed(): Boolean {
        if (!p.getBoolean("$key.wifi", false)) return true
        val cm = c.getSystemService(ConnectivityManager::class.java)
        return cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Transfers.locks[key.hashCode() and 15].withPermit {
        Transfers.slots.withPermit transfer@{
            val url = p.getString("$key.url", null) ?: return@transfer Result.failure()
            if (!allowed()) return@transfer Result.retry()
            var reason = R.string.dl_fail
            try {
                setForeground(notification(0))
                val part = Transfers.file(c, "$key.part")
                val target = Transfers.file(c, key)
                if (part.exists() && part.length() >= p.getLong("$key.total", Long.MAX_VALUE)) part.delete()
                val tag = p.getString("$key.tag", null)
                val offset = if (tag != null) part.length() else 0L
                val request = Request.Builder().url(url).header("Accept-Encoding", "identity")
                if (offset > 0) request.header("Range", "bytes=$offset-").header("If-Range", tag!!)
                Transfers.client.newCall(request.build()).execute().use { response ->
                    if (response.code == 416) part.delete()
                    val body = checkNotNull(response.body)
                    val mime = response.header("Content-Type").orEmpty().substringBefore(';').trim().lowercase()
                    if (mime.contains("mpegurl") || response.request.url.encodedPath.endsWith(".m3u8", true)) {
                        reason = R.string.fx_protected
                        check(response.code == 200)
                        val input = body.source()
                        check(!input.request(2L * 1024 * 1024))
                        val text = input.readUtf8()
                        val parts = parseVod(response.request.url, text)
                        reason = R.string.dl_fail
                        return@transfer downloadSegments(parts, text)
                    }
                    if (mime.contains("dash+xml")) reason = R.string.fx_protected
                    else if (mime.contains("html") || mime.contains("json")) reason = R.string.fx_unavailable
                    check(mime in setOf("video/mp4", "video/quicktime", "video/webm", "video/x-matroska", "application/x-matroska", "application/mp4", "video/x-m4v", "application/octet-stream"))
                    val append = response.code == 206 && offset > 0
                    check(append || response.code == 200)
                    val size = body.contentLength()
                    if (size <= 0) reason = R.string.fx_unknown_size
                    check(size > 0)
                    var done = if (append) offset else 0L
                    val total = size + done
                    if (append && !validRange(offset, size, response.header("Content-Range"), tag,
                        response.header("ETag")?.takeUnless { it.startsWith("W/") } ?: response.header("Last-Modified"))) {
                        part.delete()
                        error("invalid range")
                    }
                    if (part.parentFile!!.usableSpace < size + 8388608L) {
                        reason = R.string.dl_space
                        error("space")
                    }
                    ensureActive()
                    check(p.contains(key))
                    part.outputStreamFor(append).use { output ->
                        p.edit().putLong("$key.total", total).putString("$key.tag",
                            response.header("ETag")?.takeUnless { it.startsWith("W/") } ?: response.header("Last-Modified")).apply()
                        val input = body.byteStream()
                        val buffer = ByteArray(65536)
                        var last = android.os.SystemClock.elapsedRealtime()
                        var base = done
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            done += count
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (now - last >= 1000) {
                                if (!allowed()) return@transfer Result.retry()
                                setProgress(workDataOf("rate" to (done - base) * 1000 / (now - last)))
                                setForeground(notification((100 * done / total).toInt()))
                                base = done
                                last = now
                            }
                        }
                    }
                    ensureActive()
                    check(done == total && part.length() == total && p.contains(key))
                    if (!hasVideoTrack(part)) {
                        part.delete()
                        error("invalid container")
                    }
                    ensureActive()
                    check(p.contains(key) && part.renameTo(target))
                }
                Result.success()
            } catch (e: Exception) {
                ensureActive()
                if (e is java.io.IOException && runAttemptCount < 3) Result.retry()
                else {
                    if (p.contains(key) && !p.contains("$key.state")) p.edit().putString("$key.state", when (reason) {
                        R.string.dl_space -> "space"
                        R.string.fx_unknown_size -> "size"
                        R.string.fx_protected -> "manifest"
                        R.string.fx_unavailable -> "unsupported"
                        else -> "error"
                    }).apply()
                    Result.failure()
                }
            }
        }
    }
    }
    private suspend fun downloadSegments(parts: List<VodSegment>, raw: String): Result {
        val dir = Transfers.file(c, "$key.segments")
        check(dir.isDirectory || dir.mkdir())
        val version = UUID.nameUUIDFromBytes(raw.toByteArray()).toString()
        if (p.getString("$key.version", null) != version) {
            dir.listFiles()?.forEach { it.delete() }
            p.edit().putString("$key.version", version).apply()
        }
        val manifest = StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-TARGETDURATION:")
            .append(kotlin.math.ceil(parts.maxOf { it.seconds }).toInt()).append("\n#EXT-X-MEDIA-SEQUENCE:0\n")
        var bytes = 0L
        var last = android.os.SystemClock.elapsedRealtime()
        var received = 0L
        for ((i, segment) in parts.withIndex()) {
            currentCoroutineContext().ensureActive()
            check(p.contains(key))
            if (!allowed()) return Result.retry()
            val name = "$i.ts"
            val file = File(dir, name)
            if (!file.isFile) {
                val temp = File(dir, "current.part")
                val request = Request.Builder().url(segment.url).build()
                Transfers.client.newCall(request).execute().use { r ->
                    check(r.code == 200 && r.request.url.host == segment.url.host)
                    val stream = checkNotNull(r.body).byteStream()
                    val buffer = ByteArray(65536)
                    temp.outputStream().use { out ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = stream.read(buffer)
                            if (n < 0) break
                            check(dir.usableSpace > 8388608 && temp.length() < 268435456)
                            out.write(buffer, 0, n)
                            received += n
                        }
                    }
                }
                check(temp.inputStream().use { it.read() } == 0x47 && temp.length() % 188 == 0L)
                if (i == 0) check(hasVideoTrack(temp))
                currentCoroutineContext().ensureActive()
                check(p.contains(key) && temp.renameTo(file))
            }
            bytes += file.length()
            manifest.append("#EXTINF:").append(segment.seconds).append(",\n$key.segments/$name\n")
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - last >= 1000 || i == parts.lastIndex) {
                val rate = received * 1000 / (now - last).coerceAtLeast(1L)
                p.edit().putLong("$key.bytes", bytes).putInt("$key.percent", 100 * (i + 1) / parts.size).apply()
                setProgress(workDataOf("rate" to rate))
                setForeground(notification(100 * (i + 1) / parts.size))
                last = now
                received = 0
            }
        }
        currentCoroutineContext().ensureActive()
        val tmp = Transfers.file(c, "$key.part")
        tmp.writeText(manifest.append("#EXT-X-ENDLIST\n").toString())
        check(p.contains(key))
        p.edit().putLong("$key.total", bytes).apply()
        check(tmp.renameTo(Transfers.file(c, "$key.m3u8")))
        return Result.success()
    }

    private fun hasVideoTrack(file: File): Boolean {
        val extractor = android.media.MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            (0 until extractor.trackCount).any {
                extractor.getTrackFormat(it).getString(android.media.MediaFormat.KEY_MIME)?.startsWith("video/") == true
            }
        } catch (_: Exception) {
            false
        } finally {
            extractor.release()
        }
    }

    private fun File.outputStreamFor(append: Boolean) = java.io.FileOutputStream(this, append)
}
