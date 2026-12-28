package com.filmex.app

import androidx.compose.foundation.layout.absoluteOffset

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import kotlin.math.abs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.filmex.app.data.model.SubtitleSettings
import com.filmex.app.data.model.VideoPlayerSettings
import com.filmex.app.data.model.FontSettings
import com.filmex.app.data.model.WatchedEpisode
import com.filmex.app.utils.StorageUtils
import com.filmex.app.ui.theme.FontManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Extension function to set subtitle text size on PlayerView
fun PlayerView.setSubtitleTextSize(spSize: Float) {
    // Convert sp to pixels
    val displayMetrics = context.resources.displayMetrics
    val pixels = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, spSize, displayMetrics)
    
    // Set the subtitle text size
    subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, pixels)
}

// Extension function to set subtitle colors and font
fun PlayerView.setSubtitleColors(settings: SubtitleSettings, typeface: Typeface? = null) {
    // Create a custom CaptionStyleCompat with the typeface
    // Use transparent background as default
    val style = CaptionStyleCompat(
        settings.textColor,
        android.graphics.Color.TRANSPARENT, // Always use transparent background
        settings.borderColor,
        CaptionStyleCompat.EDGE_TYPE_OUTLINE,
        settings.borderColor,
        typeface
    )
    subtitleView?.setStyle(style)
    
    // Note: ExoPlayer's subtitle rendering has limited support for custom fonts.
    // The font may not be applied to all subtitle formats or on all Android versions.
    // This is a known limitation of ExoPlayer's subtitle rendering system.
}

class VideoPlayerActivity : ComponentActivity() {
    companion object {
        const val EXTRA_VIDEO_URL = "video_url"
        const val EXTRA_SERIES_ID = "series_id"
        const val EXTRA_SEASON_ID = "season_id"
        const val EXTRA_EPISODE_ID = "episode_id"
        const val REQUEST_WRITE_SETTINGS = 1001
        
        fun play(context: Context, point: WatchPoint, source: com.filmex.app.data.model.Source,
            choices: List<com.filmex.app.data.model.Source>) {
            val item = point.copy(source = source.id)
            context.startActivity(Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(EXTRA_VIDEO_URL, source.url)
                putExtra("watch", kotlinx.serialization.json.Json.encodeToString(WatchPoint.serializer(), item))
                putExtra("choices", kotlinx.serialization.json.Json.encodeToString(
                    kotlinx.serialization.builtins.ListSerializer(com.filmex.app.data.model.Source.serializer()), choices))
                if (item.episode >= 0) {
                    putExtra(EXTRA_SERIES_ID, item.id)
                    putExtra(EXTRA_SEASON_ID, item.season)
                    putExtra(EXTRA_EPISODE_ID, item.episode)
                }
            })
        }
    }
    
    private var exoPlayer: ExoPlayer? = null
    internal val playbackPositionMs: Long get() = exoPlayer?.currentPosition ?: 0L
    private lateinit var watch: WatchPoint
    private var videoUrl: String? = null
    private var seriesId: Int? = null
    private var seasonId: Int? = null
    private var episodeId: Int? = null
    private var playerInitialized = false
    private var isActivityResumed = false
    private var hasMarkedAsWatched = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Set fullscreen landscape mode
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        
        // Enable immersive full-screen mode
        enableFullScreenMode()
        
        // Keep screen on while in video player
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        watch = kotlinx.serialization.json.Json.decodeFromString(WatchPoint.serializer(),
            intent.getStringExtra("watch") ?: return finish())
        videoUrl = intent.getStringExtra(EXTRA_VIDEO_URL)
        seriesId = intent.getIntExtra(EXTRA_SERIES_ID, -1).takeIf { it != -1 }
        seasonId = intent.getIntExtra(EXTRA_SEASON_ID, -1).takeIf { it != -1 }
        episodeId = intent.getIntExtra(EXTRA_EPISODE_ID, -1).takeIf { it != -1 }
        
        if (videoUrl != null) {
            setContent {
                val settings = remember { com.filmex.app.ui.theme.ThemeManager(this).loadThemeSettings() }
                val font = remember { StorageUtils.loadFontSettings(this) }
                com.filmex.app.ui.theme.FilmexTheme(settings, font) {
                    VideoPlayerScreen(
                        title = if (watch.episode < 0) watch.title else watch.title + " • " +
                            getString(R.string.resume_episode, watch.seasonNumber.toString(), watch.episodeNumber.toString()),
                        watch = watch,
                        videoUrl = videoUrl!!,
                        seriesId = seriesId,
                        seasonId = seasonId,
                        episodeId = episodeId,
                        onBack = this::finish
                    ) { player ->
                        exoPlayer = player
                        playerInitialized = true
                    }
                }
            }
        } else {
            finish()
        }
    }
    
    // Handle TV remote control key events
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        try {
            exoPlayer?.let { player ->
                when (keyCode) {
                    android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    android.view.KeyEvent.KEYCODE_DPAD_CENTER -> {
                        player.playWhenReady = !player.playWhenReady
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        player.playWhenReady = true
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        player.playWhenReady = false
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                        val newPosition = (player.currentPosition - 10000).coerceAtLeast(0L) // Rewind 10 seconds
                        player.seekTo(newPosition)
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (player.duration <= 0) return true
                        val newPosition = (player.currentPosition + 10000).coerceAtMost(player.duration) // Forward 10 seconds
                        player.seekTo(newPosition)
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_BACK -> {
                        finish()
                        return true
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore key event errors
        }
        return super.onKeyDown(keyCode, event)
    }
    
    private fun enableFullScreenMode() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // For Android 11 and above
                window.insetsController?.let { controller ->
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                // For Android 4.4 to Android 10
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
            } else {
                // For even older versions
                @Suppress("DEPRECATION")
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
            }
        } catch (e: Exception) {
            // Fallback to basic fullscreen if there's an issue
            try {
                @Suppress("DEPRECATION")
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
            } catch (e2: Exception) {
                // Ignore fullscreen errors
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        exoPlayer = null
        playerInitialized = false
        
        // Remove keep screen on flag to conserve battery
        try {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } catch (e: Exception) {
            // Ignore flag clear errors
        }
    }
    
    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        // Re-enable full-screen mode when resuming
        try {
            enableFullScreenMode()
        } catch (e: Exception) {
            // Ignore fullscreen errors
        }
        
        // Player will remain paused until user manually starts it
        try {
            if (playerInitialized && exoPlayer != null) {
                // Keep player paused - let user manually start playback
                exoPlayer?.playWhenReady = false
            }
        } catch (e: Exception) {
            // Ignore player state errors
        }
    }
    
    override fun onPause() {
        super.onPause()
        isActivityResumed = false
        
        // Stop player completely when activity pauses (app switch or screen off)
        try {
            if (playerInitialized && exoPlayer != null) {
                exoPlayer?.playWhenReady = false
                // Note: currentPosition is managed in the Composable scope
                // Player will remain paused until user manually starts it
            }
        } catch (e: Exception) {
            // Ignore player stop errors
        }
    }
}

@Composable
fun VideoPlayerScreen(
    watch: WatchPoint,
    title: String,
    videoUrl: String,
    seriesId: Int?,
    seasonId: Int?,
    episodeId: Int?,
    onBack: () -> Unit,
    onPlayerReady: (ExoPlayer) -> Unit
) {
    val context = LocalContext.current
    val activity = context as Activity
    val options = remember { context.getSharedPreferences("experience", 0) }
    val choices = remember {
        kotlinx.serialization.json.Json.decodeFromString<List<com.filmex.app.data.model.Source>>(
            activity.intent.getStringExtra("choices") ?: "[]")
    }
    var selected by remember { mutableStateOf(choices.firstOrNull { it.url == videoUrl }) }
    LaunchedEffect(selected) {
        selected?.quality?.takeIf { it.isNotBlank() }?.let { options.edit().putString("quality", it).apply() }
    }
    var qualityOpen by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }
    var next by remember { mutableStateOf<Pair<WatchPoint, List<com.filmex.app.data.model.Source>>?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableStateOf(if (options.getBoolean("continue", true)) History.read(context, watch) else 0L) }
    var duration by remember { mutableStateOf(0L) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var buffering by remember { mutableStateOf(false) }
    var retryCount by remember { mutableStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var fit by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var buffered by remember { mutableStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var isSeeking by remember { mutableStateOf(false) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var isRetrying by remember { mutableStateOf(false) }
    var showForwardIndicator by remember { mutableStateOf(false) }
    var showRewindIndicator by remember { mutableStateOf(false) }
    var wasPlayingBeforeSeek by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(options.getFloat("speed", 1f)) }
    var showSpeedDropdown by remember { mutableStateOf(false) }
    var playerInitialized by remember { mutableStateOf(false) }
    var hasMarkedAsWatched by remember { mutableStateOf(false) }
    
    // Track selection state
    var showTrackSelectionDialog by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var trackSelector by remember { mutableStateOf<DefaultTrackSelector?>(null) }
    
    // Predefined playback speed options
    val speedOptions = remember {
        listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f, 3.5f)
    }
    
    // Load font settings
    val fontSettings = remember(context) {
        try {
            StorageUtils.loadFontSettings(context)
        } catch (e: Exception) {
            com.filmex.app.data.model.FontSettings.DEFAULT
        }
    }
    
    // Load custom font typeface
    val customTypeface = remember(fontSettings.fontType) {
        try {
            when (fontSettings.fontType) {
                com.filmex.app.data.model.FontType.DEFAULT -> null
                com.filmex.app.data.model.FontType.VAZIRMATN -> {
                    try {
                        // Load the Vazirmatn font from assets
                        Typeface.createFromAsset(context.assets, "font/vazirmatn_regular.ttf")
                    } catch (e: Exception) {
                        null
                    }
                }
            }
        } catch (e: Exception) {
            null
        }
    }
    
    // Load video player settings (without affecting playback speed)
    val videoPlayerSettings = remember(context) {
        try {
            StorageUtils.loadVideoPlayerSettings(context)
        } catch (e: Exception) {
            com.filmex.app.data.model.VideoPlayerSettings.DEFAULT
        }
    }
    
    // Load subtitle settings
    val subtitleSettings = remember(context) {
        try {
            StorageUtils.loadSubtitleSettings(context)
        } catch (e: Exception) {
            SubtitleSettings.getDefaultSettings(context)
        }
    }
    
    val exoPlayer = remember(context) {
        try {
            // Create track selector for track selection
            val selector = DefaultTrackSelector(context)
            trackSelector = selector
            
            ExoPlayer.Builder(context)
                .setTrackSelector(selector)
                .build().apply {
                    try {
                        setMediaItem(MediaItem.fromUri(Uri.parse(selected?.url ?: videoUrl)))
                        prepare()
                        // If we're retrying, seek to the current position
                        if (currentPosition > 0) {
                            seekTo(currentPosition)
                        }
                        playWhenReady = isPlaying // Start with current play state
                        // Set initial playback speed
                        setPlaybackSpeed(playbackSpeed)
                    } catch (e: Exception) {
                        // Don't show error, just mark as retrying
                        isRetrying = true
                    }
                }
        } catch (e: Exception) {
            // Don't show error, just mark as retrying
            isRetrying = true
            null
        }
    }
    
    // Listen to track changes
    val trackListener = remember(exoPlayer) {
        object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }
        }
    }
    
    LaunchedEffect(exoPlayer) {
        if (exoPlayer == null) return@LaunchedEffect
        
        try {
            exoPlayer.addListener(trackListener)
        } catch (e: Exception) {
            // Ignore listener errors
        }
    }
    
    DisposableEffect(exoPlayer) {
        onDispose {
            try {
                exoPlayer?.removeListener(trackListener)
            } catch (e: Exception) {
                // Ignore listener removal errors
            }
        }
    }
    
    // Notify activity of player reference
    LaunchedEffect(Unit) {
        try {
            exoPlayer?.let { onPlayerReady(it) }
            playerInitialized = true
        } catch (e: Exception) {
            // Ignore callback errors
        }
    }
    
    fun checkpoint() {
        val player = exoPlayer ?: return
        if (player.duration <= 0 || !player.isCurrentMediaItemSeekable) return
        val point = watch.copy(source = selected?.id ?: watch.source, position = player.currentPosition, duration = player.duration,
            updated = System.currentTimeMillis())
        if (options.getBoolean("continue", true) || point.completed) History.save(context, point)
        if (point.completed && !hasMarkedAsWatched && seriesId != null && seasonId != null && episodeId != null) {
            StorageUtils.saveWatchedEpisode(context, WatchedEpisode(seriesId, seasonId, episodeId))
            hasMarkedAsWatched = true
        }
    }
    LaunchedEffect(exoPlayer) {
        while (exoPlayer != null) {
            delay(5000)
            if (exoPlayer.isPlaying) checkpoint()
        }
    }

    fun playNext() {
        val (item, sources) = next ?: return
        val preferred = selected?.quality.takeIf { options.getBoolean("reuse_quality", true) }
        val choice = sources.firstOrNull { it.quality == preferred } ?: sources.firstOrNull() ?: return
        VideoPlayerActivity.play(context, item, choice, sources)
        activity.finish()
    }

    LaunchedEffect(ended) {
        if (!ended || watch.episode < 0) return@LaunchedEffect
        showControls = true
        locked = false
        try {
            val seasons = com.filmex.app.data.repository.SeasonsRepository().getSeasons(watch.id)
            val index = seasons.indexOfFirst { it.id == watch.season }
            val group = seasons.getOrNull(index) ?: return@LaunchedEffect
            val i = group.episodes.indexOfFirst { it.id == watch.episode }
            if (i < 0) return@LaunchedEffect
            val same = i + 1 < group.episodes.size
            val season = if (same) group else seasons.getOrNull(index + 1) ?: return@LaunchedEffect
            val episode = season.episodes.getOrNull(if (same) i + 1 else 0) ?: return@LaunchedEffect
            if (episode.sources.isEmpty()) return@LaunchedEffect
            next = WatchPoint(watch.id, watch.title, watch.image, season.id, episode.id,
                if (same) index + 1 else index + 2, if (same) i + 2 else 1) to episode.sources
            if (options.getBoolean("autoplay", false)) {
                delay(4000)
                if (activity.hasWindowFocus()) playNext()
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { next = null }
    }

    // Update playback speed when it changes
    LaunchedEffect(playbackSpeed, exoPlayer) {
        try {
            exoPlayer?.setPlaybackSpeed(playbackSpeed)
        } catch (e: Exception) {
            // Ignore playback speed errors
        }
    }
    
    // Listen to player events and handle cleanup
    val playerListener = remember(exoPlayer) {
        object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                if (!playing && !isSeeking) checkpoint()
                // Only update isPlaying if we're not currently seeking
                if (!isSeeking) {
                    isPlaying = playing
                }
            }
            
            override fun onPlaybackStateChanged(playbackState: Int) {
                ended = playbackState == Player.STATE_ENDED
                buffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    retryCount = 0
                    playerError = null
                    isRetrying = false
                }
                try {
                    if (playbackState == Player.STATE_READY) {
                        duration = exoPlayer?.duration ?: 0L
                        
                    } else if (playbackState == Player.STATE_ENDED) {
                        checkpoint()
                        isPlaying = false
                    }
                } catch (e: Exception) {
                    // Ignore duration errors
                }
            }
            
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                try {
                    if (!isSeeking) {
                        currentPosition = exoPlayer?.currentPosition ?: 0L
                    }
                } catch (e: Exception) {
                    // Ignore position errors
                }
            }
            
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                locked = false
                isRetrying = true
                buffering = false
                showControls = true
                playerError = "playback"
                if (retryCount >= 2) return
                retryCount++
                
                // Store current position before retrying
                val retryPosition = currentPosition
                val wasPlaying = exoPlayer?.playWhenReady ?: true
                
                // Attempt to retry after a delay
                scope.launch {
                    delay(3000)
                    if (playerError == null || !isRetrying || !activity.hasWindowFocus()) return@launch
                    try {
                        exoPlayer?.let { player ->
                            // Retry loading the media
                            player.setMediaItem(MediaItem.fromUri(Uri.parse(selected?.url ?: videoUrl)))
                            player.prepare()
                            // Seek to the stored position after preparing
                            player.seekTo(retryPosition)
                            
                            // Resume playback if it was playing before the error
                            player.playWhenReady = wasPlaying
                            
                            // Update the UI state to match the player state
                            isPlaying = wasPlaying
                            isRetrying = false
                            playerError = null
                        }
                    } catch (e: Exception) {
                        // If retry fails, keep isRetrying true
                    }
                }
            }
        }
    }
    
    LaunchedEffect(exoPlayer) {
        if (exoPlayer == null) return@LaunchedEffect
        
        try {
            exoPlayer.addListener(playerListener)
            playerListener.onPlaybackStateChanged(exoPlayer.playbackState)
            isPlaying = exoPlayer.isPlaying
            exoPlayer.playerError?.let { playerListener.onPlayerError(it) }
        } catch (e: Exception) {
            // Ignore listener errors
        }
    }
    
    DisposableEffect(exoPlayer) {
        onDispose {
            try {
                exoPlayer?.removeListener(playerListener)
            } catch (e: Exception) {
                // Ignore listener removal errors
            }
        }
    }
    
    // Periodically update the current position for real-time progress tracking
    LaunchedEffect(exoPlayer, isPlaying) {
        if (exoPlayer == null) return@LaunchedEffect
        
        try {
            while (true) {
                delay(if (showControls) 250 else 1000)
                if (!isSeeking) {
                    try {
                        exoPlayer?.let { player ->
                            buffered = player.bufferedPosition
                            if (player.isPlaying) {
                                currentPosition = player.currentPosition
                                duration = player.duration
                            }
                        }
                    } catch (e: Exception) {
                        // Ignore position/duration errors
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore coroutine errors
        }
    }
    
    // Hide controls after a delay
    LaunchedEffect(showControls, isPlaying, isSeeking, showTrackSelectionDialog, showSpeedDropdown, qualityOpen) {
        try {
            if (showControls && isPlaying && !isSeeking && !showTrackSelectionDialog && !showSpeedDropdown && !qualityOpen) {
                delay(3000) // Hide controls after 3 seconds
                showControls = false
            }
        } catch (e: Exception) {
            // Ignore delay errors
        }
    }
    
    // Hide forward/rewind indicators after a delay
    LaunchedEffect(showForwardIndicator) {
        try {
            if (showForwardIndicator) {
                delay(500) // Hide after 500ms
                showForwardIndicator = false
            }
        } catch (e: Exception) {
            // Ignore delay errors
        }
    }
    
    LaunchedEffect(showRewindIndicator) {
        try {
            if (showRewindIndicator) {
                delay(500) // Hide after 500ms
                showRewindIndicator = false
            }
        } catch (e: Exception) {
            // Ignore delay errors
        }
    }
    
    // Clean up player
    DisposableEffect(exoPlayer) {
        onDispose {
            try {
                checkpoint()
                exoPlayer?.release()
            } catch (e: Exception) {
                // Ignore release errors
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Check if player is initialized
        if (exoPlayer == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_initializing_player),
                    color = Color.White,
                    modifier = Modifier.padding(16.dp)
                )
            }
            return@Box
        }
        
        // Video player
        AndroidView(
            factory = { ctx ->
                try {
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false // We're using our own controls
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        // Make the player view fill the entire screen
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        
                        // Apply subtitle settings to the player view
                        // Set subtitle styling with custom font
                        setSubtitleTextSize(subtitleSettings.textSize)
                        setSubtitleColors(subtitleSettings, customTypeface)
                    }
                } catch (e: Exception) {
                    // Return a simple view if PlayerView fails to initialize
                    View(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { playerView ->
                try {
                    // Update the player view when subtitle settings change
                    // Update subtitle styling when settings change
                    if (playerView is PlayerView) {
                        playerView.resizeMode = fit
                        playerView.setSubtitleTextSize(subtitleSettings.textSize)
                        playerView.setSubtitleColors(subtitleSettings, customTypeface)
                    }
                } catch (e: Exception) {
                    // Ignore update errors
                }
            }
        )
        
        GestureSurface(!locked, options.getBoolean("gestures", true), showControls, { showControls = !showControls }) { forward ->
            if (exoPlayer.duration > 0) {
                val step = videoPlayerSettings.seekTimeSeconds * 1000L
                val target = (exoPlayer.currentPosition + if (forward) step else -step).coerceIn(0L, exoPlayer.duration)
                exoPlayer.seekTo(target)
                currentPosition = target
                showForwardIndicator = forward
                showRewindIndicator = !forward
            }
        }
        if (locked) IconButton(onClick = { locked = false; showControls = true },
            modifier = Modifier.align(Alignment.TopStart).padding(14.dp)) {
            Icon(Icons.Default.LockOpen, androidx.compose.ui.res.stringResource(R.string.unlock_controls), tint = Color.White)
        }
        // Rewind indicator
        if (showRewindIndicator) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.seek_previous, com.filmex.app.utils.LanguageUtils.digits(videoPlayerSettings.seekTimeSeconds.toString())),
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.seconds_short, com.filmex.app.utils.LanguageUtils.digits(videoPlayerSettings.seekTimeSeconds.toString())),
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
        
        // Forward indicator
        if (showForwardIndicator) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Forward,
                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.seek_next, com.filmex.app.utils.LanguageUtils.digits(videoPlayerSettings.seekTimeSeconds.toString())),
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.seconds_short, com.filmex.app.utils.LanguageUtils.digits(videoPlayerSettings.seekTimeSeconds.toString())),
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
        
        // Custom controls overlay
        if (buffering) {
            Box(Modifier.align(Alignment.Center).padding(bottom = 84.dp)) {
                com.filmex.app.components.FilmexLoading(34.dp)
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = !locked && (showControls || playerError != null),
            enter = androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            ) {
                // Top bar with back button and settings
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_back),
                            tint = Color.White
                        )
                    }
                    
                    Text(
                        text = title,
                        modifier = Modifier.align(Alignment.Center).padding(start = 54.dp, end = if (choices.size > 1) 196.dp else 150.dp),
                        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        color = Color.White, style = MaterialTheme.typography.titleMedium
                    )
                    Row(Modifier.align(Alignment.CenterEnd).padding(end = 46.dp)) {
                        if (choices.size > 1) Box {
                            IconButton(onClick = { qualityOpen = true }) {
                                Icon(Icons.Default.Hd, androidx.compose.ui.res.stringResource(R.string.quality_switch), tint = Color.White)
                            }
                            androidx.compose.material3.DropdownMenu(expanded = qualityOpen, onDismissRequest = { qualityOpen = false }) {
                                choices.forEach { choice ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(choice.quality, color = if (choice == selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface) },
                                        onClick = {
                                            qualityOpen = false
                                            if (selected != choice) {
                                                val position = exoPlayer.currentPosition
                                                val play = exoPlayer.playWhenReady || playerError != null
                                                selected = choice
                                                retryCount = 0
                                                playerError = null
                                                isRetrying = false
                                                exoPlayer.setMediaItem(MediaItem.fromUri(choice.url), position)
                                                exoPlayer.prepare()
                                                exoPlayer.playWhenReady = play
                                            }
                                        })
                                }
                            }
                        }
                        IconButton(onClick = { locked = true }) {
                            Icon(Icons.Default.Lock, androidx.compose.ui.res.stringResource(R.string.lock_controls), tint = Color.White)
                        }
                        IconButton(onClick = {
                            fit = if (fit == AspectRatioFrameLayout.RESIZE_MODE_FIT) AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                else AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }) {
                            Icon(Icons.Default.AspectRatio, androidx.compose.ui.res.stringResource(R.string.aspect_ratio), tint = Color.White)
                        }
                    }
                    // Settings button in top right corner
                    IconButton(
                        onClick = { showTrackSelectionDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                            .align(Alignment.TopEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_settings),
                            tint = Color.White
                        )
                    }
                }
                
                // Keep physical rewind on the left in both layouts.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (duration > 0 && exoPlayer.isCurrentMediaItemSeekable) {
                        listOf(false, true).forEach { forward ->
                            val seconds = videoPlayerSettings.seekTimeSeconds
                            IconButton(onClick = {
                                val change = seconds * (if (forward) 1000L else -1000L)
                                val target = (exoPlayer.currentPosition + change).coerceIn(0L, duration)
                                currentPosition = target
                                exoPlayer.seekTo(target)
                            }, modifier = Modifier.align(Alignment.Center)
                                .absoluteOffset(x = if (forward) 92.dp else (-92).dp).size(52.dp)
                                .background(Color.Black.copy(.56f), androidx.compose.foundation.shape.CircleShape)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(if (forward) Icons.Default.Forward else Icons.Default.Replay,
                                        androidx.compose.ui.res.stringResource(
                                            if (forward) R.string.seek_next else R.string.seek_previous, seconds.toString()),
                                        Modifier.size(19.dp), tint = Color.White)
                                    Text(com.filmex.app.utils.LanguageUtils.digits(seconds.toString()),
                                        style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                exoPlayer.seekTo(0)
                                exoPlayer.play()
                            } else exoPlayer.playWhenReady = !exoPlayer.playWhenReady
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .background(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_pause) else androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_play),
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                
                // Bottom controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(16.dp)
                ) {
                    Timeline(currentPosition, if (exoPlayer.isCurrentMediaItemSeekable) duration else 0L, buffered, isSeeking, preview = {
                        isSeeking = true
                        currentPosition = it
                    }, commit = {
                        if (duration > 0) exoPlayer.seekTo(currentPosition.coerceIn(0L, duration))
                        isSeeking = false
                    })
                    // Time and controls row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatTime(currentPosition),
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontManager.loadFontFamily(context, fontSettings.fontType)
                        )
                        
                        Spacer(modifier = Modifier.weight(1f))
                        
                        // Retry button when there's an error
                        if (isRetrying) {
                            Text(
                                text = androidx.compose.ui.res.stringResource(R.string.retry_playback),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .clickable { 
                                        retryCount = 0
                                        try {
                                            exoPlayer?.let { player ->
                                                // Store current position and playback state before retrying
                                                val retryPosition = currentPosition
                                                val wasPlaying = true
                                                player.setMediaItem(MediaItem.fromUri(Uri.parse(selected?.url ?: videoUrl)))
                                                player.prepare()
                                                // Seek to the stored position after preparing
                                                player.seekTo(retryPosition)
                                                // Resume playback if it was playing before the retry
                                                player.playWhenReady = wasPlaying
                                                // Update the UI state to match the player state
                                                isPlaying = wasPlaying
                                                isRetrying = false
                                                playerError = null
                                            }
                                        } catch (e: Exception) {
                                            // If manual retry fails, keep isRetrying true
                                        }
                                    }
                                    .padding(horizontal = 8.dp)
                            )
                        }
                        
                        // Video speed controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable { showSpeedDropdown = true }
                                        .padding(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_playback_speed),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    
                                    Text(
                                        text = String.format("%.2fx", playbackSpeed),
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                        fontFamily = FontManager.loadFontFamily(context, fontSettings.fontType)
                                    )
                                }
                                
                                DropdownMenu(
                                    expanded = showSpeedDropdown,
                                    onDismissRequest = { showSpeedDropdown = false },
                                    modifier = Modifier.background(Color.Black)
                                ) {
                                    speedOptions.forEach { speed ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = String.format("%.2fx", speed),
                                                    color = if (speed == playbackSpeed) MaterialTheme.colorScheme.primary else Color.White,
                                                    fontFamily = FontManager.loadFontFamily(context, fontSettings.fontType)
                                                )
                                            },
                                            onClick = {
                                                playbackSpeed = speed
                                                showSpeedDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.width(4.dp))
                            
                            // Normal speed button
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_normal),
                                color = if (playbackSpeed == 1.0f) MaterialTheme.colorScheme.primary else Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (playbackSpeed == 1.0f) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .clickable { playbackSpeed = 1.0f }
                                    .padding(4.dp),
                                fontFamily = FontManager.loadFontFamily(context, fontSettings.fontType)
                            )
                        }
                        
                        Text(
                            text = formatTime(duration),
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontManager.loadFontFamily(context, fontSettings.fontType)
                        )
                    }
                }
            }
        }
        
        if (ended && next != null) {
            Box(Modifier.align(Alignment.CenterEnd).padding(24.dp)) {
                com.filmex.app.components.FilmexButton(androidx.compose.ui.res.stringResource(R.string.next_episode)) { playNext() }
            }
        }
        // Track selection dialog
        if (showTrackSelectionDialog) {
            TrackSelectionDialog(
                tracks = currentTracks,
                trackSelector = trackSelector,
                onDismiss = { showTrackSelectionDialog = false }
            )
        }
    }
}

@Composable
fun TrackSelectionDialog(
    tracks: Tracks,
    trackSelector: DefaultTrackSelector?,
    onDismiss: () -> Unit
) {
    val audioTrackGroups = remember(tracks) {
        tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    }
    
    val textTrackGroups = remember(tracks) {
        tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    }
    
    // State for dropdown menus
    var showAudioDropdown by remember { mutableStateOf(false) }
    var showSubtitleDropdown by remember { mutableStateOf(false) }
    
    // Current selections
    val labelContext = LocalContext.current
    val noneLabel = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_none)
    val currentAudioSelection = remember(audioTrackGroups, noneLabel) {
        audioTrackGroups.firstOrNull { it.isSelected }?.let { group ->
            (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { index ->
                val format = group.getTrackFormat(index)
                format.language?.let { 
                    if (it.isNotEmpty()) it else format.label ?: labelContext.getString(R.string.audio_number, index + 1)
                } ?: format.label ?: labelContext.getString(R.string.audio_number, index + 1)
            }
        } ?: noneLabel
    }
    
    val currentSubtitleSelection = remember(textTrackGroups, noneLabel) {
        textTrackGroups.firstOrNull { it.isSelected }?.let { group ->
            (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { index ->
                val format = group.getTrackFormat(index)
                format.language?.let { 
                    if (it.isNotEmpty()) it else format.label ?: labelContext.getString(R.string.subtitle_number, index + 1)
                } ?: format.label ?: labelContext.getString(R.string.subtitle_number, index + 1)
            }
        } ?: noneLabel
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_track_selection),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Audio track selection
                if (audioTrackGroups.isNotEmpty()) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_audio_tracks),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    // Audio dropdown
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAudioDropdown = true }
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentAudioSelection,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_expand_audio_tracks),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        DropdownMenu(
                            expanded = showAudioDropdown,
                            onDismissRequest = { showAudioDropdown = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // None option
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_none),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    trackSelector?.setParameters(
                                        trackSelector.buildUponParameters()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                                    )
                                    showAudioDropdown = false
                                }
                            )
                            
                            // Audio track options
                            audioTrackGroups.forEachIndexed { groupIndex, trackGroup ->
                                for (i in 0 until trackGroup.length) {
                                    val format = trackGroup.getTrackFormat(i)
                                    val trackName = format.language?.let { 
                                        if (it.isNotEmpty()) it else format.label ?: "Track ${groupIndex + 1}.${i + 1}"
                                    } ?: format.label ?: "Track ${groupIndex + 1}.${i + 1}"
                                    
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = trackName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            trackSelector?.setParameters(
                                                trackSelector.buildUponParameters()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                                    .setOverrideForType(
                                                        TrackSelectionOverride(trackGroup.mediaTrackGroup, i)
                                                    )
                                            )
                                            showAudioDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Subtitle track selection
                if (textTrackGroups.isNotEmpty()) {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_subtitles),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    // Subtitle dropdown
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSubtitleDropdown = true }
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentSubtitleSelection,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_expand_subtitle_tracks),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        DropdownMenu(
                            expanded = showSubtitleDropdown,
                            onDismissRequest = { showSubtitleDropdown = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // None option
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_none),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    trackSelector?.setParameters(
                                        trackSelector.buildUponParameters()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    )
                                    showSubtitleDropdown = false
                                }
                            )
                            
                            // Subtitle track options
                            textTrackGroups.forEachIndexed { groupIndex, trackGroup ->
                                for (i in 0 until trackGroup.length) {
                                    val format = trackGroup.getTrackFormat(i)
                                    val trackName = format.language?.let { 
                                        if (it.isNotEmpty()) it else format.label ?: "Subtitle ${groupIndex + 1}.${i + 1}"
                                    } ?: format.label ?: "Subtitle ${groupIndex + 1}.${i + 1}"
                                    
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = trackName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            trackSelector?.setParameters(
                                                trackSelector.buildUponParameters()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                    .setOverrideForType(
                                                        TrackSelectionOverride(trackGroup.mediaTrackGroup, i)
                                                    )
                                            )
                                            showSubtitleDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_no_subtitles_available),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.filmex.app.R.string.ui_close), color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

fun formatTime(milliseconds: Long): String {
    val seconds = (milliseconds / 1000).toInt()
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, remainingMinutes, remainingSeconds)
    } else {
        String.format("%02d:%02d", remainingMinutes, remainingSeconds)
    }
}
