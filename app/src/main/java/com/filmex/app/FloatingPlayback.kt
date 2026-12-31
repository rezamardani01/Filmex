package com.filmex.app

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ActivityInfo
import android.graphics.Rect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import com.filmex.app.utils.DeviceUtils

// TV's supported PiP use cases exclude long-form entertainment playback.
internal fun supportsFloating(context: Context) = Build.VERSION.SDK_INT >= 26 &&
    !DeviceUtils.isTv(context) && context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

@androidx.annotation.RequiresApi(26)
internal class FloatingPlayback(
    private val host: VideoPlayerActivity, private val player: Player
) : Player.Listener {
    private val automatic get() = host.getSharedPreferences("experience", 0).getBoolean("pip_auto", false)
    private var preparing = false
    private var previousOrientation: Int? = null
    private val action = host.packageName + ".pip." + System.identityHashCode(host)
    private val control = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != action || !host.isInPictureInPictureMode) return
            if (player.playWhenReady) player.pause() else player.play()
        }
    }

    init {
        ContextCompat.registerReceiver(host, control, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
        player.addListener(this)
        sync()
    }

    private fun parameters(): PictureInPictureParams {
        val v = player.videoSize
        val ratio = if (v.width > 0 && v.height > 0 && v.pixelWidthHeightRatio > 0f)
            v.width * v.pixelWidthHeightRatio / v.height else 16f / 9f
        val playing = player.playWhenReady
        val label = host.getString(if (playing) R.string.pip_pause else R.string.pip_play)
        val icon = Icon.createWithResource(host, if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
        val pending = PendingIntent.getBroadcast(host, 0, Intent(action).setPackage(host.packageName), PendingIntent.FLAG_IMMUTABLE)
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational((ratio.coerceIn(.42f, 2.38f) * 1000).toInt(), 1000))
            .setActions(listOf(RemoteAction(icon, label, label, pending)))
        if (Build.VERSION.SDK_INT >= 31) {
            builder.setAutoEnterEnabled(automatic && player.isPlaying && !host.isFinishing)
            val bounds = Rect()
            if (!host.isInPictureInPictureMode && host.window.decorView.getGlobalVisibleRect(bounds)) {
                if (bounds.width() > bounds.height() * ratio) {
                    bounds.inset(((bounds.width() - bounds.height() * ratio) / 2).toInt(), 0)
                } else {
                    bounds.inset(0, ((bounds.height() - bounds.width() / ratio) / 2).toInt())
                }
                if (!bounds.isEmpty) builder.setSourceRectHint(bounds)
            }
        }
        return builder.build()
    }

    fun enter(explicit: Boolean) {
        if (preparing || host.isFinishing || host.isInPictureInPictureMode || player.playerError != null) return
        if (!explicit && (!automatic || !player.isPlaying || Build.VERSION.SDK_INT >= 31)) return
        if (explicit && Build.VERSION.SDK_INT >= 31 && host.resources.configuration.smallestScreenWidthDp < 600 &&
            host.intent.getBooleanExtra("fromPortrait", false) &&
            host.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
            // Pinning the landscape window while Android rotates back to the underlying
            // portrait task can leave a full-screen, invisible PiP surface. Let rotation
            // settle first. The same player survives configuration changes.
            preparing = true
            previousOrientation = host.requestedOrientation
            host.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER
            host.lifecycleScope.launch {
                try {
                    val decor = host.window.decorView
                    val deadline = android.os.SystemClock.uptimeMillis() + 900
                    do {
                        delay(32)
                    } while ((decor.width >= decor.height || decor.isLayoutRequested) &&
                        android.os.SystemClock.uptimeMillis() < deadline)
                    // Allow the resized video surface to submit a frame before the system snapshots it.
                    kotlinx.coroutines.android.awaitFrame()
                    kotlinx.coroutines.android.awaitFrame()
                    if (host.lifecycle.currentState == Lifecycle.State.RESUMED && !host.isFinishing &&
                        !host.isInPictureInPictureMode && player.playerError == null) pin(true)
                    else if (!host.isInPictureInPictureMode) restoreOrientation()
                } finally {
                    preparing = false
                }
            }
        } else pin(explicit)
    }

    private fun pin(explicit: Boolean) {
        if (!runCatching { host.enterPictureInPictureMode(parameters()) }.getOrDefault(false) && explicit) {
            restoreOrientation()
            android.widget.Toast.makeText(host, R.string.pip_disabled, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun restoreOrientation() {
        val orientation = previousOrientation ?: return
        previousOrientation = null
        if (!host.isFinishing && !host.isDestroyed) host.requestedOrientation = orientation
    }

    private fun sync() {
        if (!host.isFinishing && !host.isDestroyed) runCatching { host.setPictureInPictureParams(parameters()) }
    }
    override fun onIsPlayingChanged(isPlaying: Boolean) = sync()
    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = sync()
    override fun onVideoSizeChanged(videoSize: VideoSize) = sync()

    fun release() {
        player.removeListener(this)
        host.unregisterReceiver(control)
    }
}
