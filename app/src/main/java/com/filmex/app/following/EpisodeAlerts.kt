package com.filmex.app.following

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.*
import com.filmex.app.MainActivity
import com.filmex.app.R
import com.filmex.app.utils.LanguageUtils.digits
import kotlinx.coroutines.*

internal const val SERIES_ROUTE = "series_library"
internal const val SERIES_TARGET = "com.filmex.app.OPEN_FOLLOWED"
internal fun Chapter.label() = "فصل ${digits(seasonNumber.toString())}، قسمت ${digits(number.toString())}"

internal object EpisodeAlerts {
    private const val CHANNEL = "filmex_episodes"
    fun allowed(c: Context) = c.getSystemService(NotificationManager::class.java).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c,
            android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        (Build.VERSION.SDK_INT < 26 || c.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)

    fun cancel(c: Context, id: Int) = c.getSystemService(NotificationManager::class.java).cancel(CHANNEL,id)

    internal fun target(c: Context, id: Int) = PendingIntent.getActivity(c,id,
        Intent(c,MainActivity::class.java).putExtra(SERIES_TARGET,id)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    @android.annotation.SuppressLint("MissingPermission")
    suspend fun post(c: Context, show: Subscription, added: List<Chapter>) {
        if (added.isEmpty() || !allowed(c)) return
        val nm = c.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "قسمت‌های جدید سریال‌ها", NotificationManager.IMPORTANCE_DEFAULT))
        val where = added.take(4).joinToString(" • ") { it.label() }
        val text = if (added.size == 1) "$where از سریال «${show.series.title}» به فیلمکس اضافه شد."
            else "${digits(added.size.toString())} قسمت جدید از «${show.series.title}» به فیلمکس اضافه شد.\n$where"
        val alert = NotificationCompat.Builder(c,CHANNEL)
            .setSmallIcon(R.drawable.ic_episode_notice).setColor(0xFFE50930.toInt())
            .setContentTitle(if (added.size == 1) "🍿 قسمت جدید منتشر شد!" else "🍿 قسمت‌های جدید منتشر شدند!")
            .setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true).setContentIntent(target(c,show.series.id))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        // Optional cached art. Never issue another network request to post an alert.
        runCatching {
            withTimeoutOrNull(450) {
                val image = c.imageLoader.execute(ImageRequest.Builder(c).data(show.series.image)
                    .size(144,216).allowHardware(false).networkCachePolicy(CachePolicy.DISABLED).build())
                if (image is SuccessResult) alert.setLargeIcon(image.drawable.toBitmap())
            }
        }
        currentCoroutineContext().ensureActive()
        try { nm.notify(CHANNEL,show.series.id,alert.build()) } catch (_: SecurityException) { /* Permission changed. */ }
    }
}
