package com.alva.music.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.alva.music.AlvaApplication
import com.alva.music.MainActivity
import com.alva.music.R
import com.alva.music.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground playback service with a native Android MediaSession so Alva shows album artwork,
 * titles, live progress bars, and controls reliably on the Lock Screen and Control Center.
 */
class AlvaPlaybackService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stateJob: Job? = null
    private var artworkJob: Job? = null
    private var mediaSession: MediaSession? = null

    private var requestedArtworkUrl: String? = null
    private var loadedArtworkUrl: String? = null
    private var loadedArtworkBitmap: Bitmap? = null

    private var lastSongId: String? = null
    private var lastPlaying: Boolean? = null
    private var lastArtUrl: String? = null
    private var lastDurationMs: Long = -1L

    private data class Snapshot(
        val song: Song?,
        val isPlaying: Boolean,
        val isBuffering: Boolean,
        val positionMs: Long,
        val durationMs: Long
    )

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val app = application as AlvaApplication
        val controller = app.playerController

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession(this, "AlvaMediaSession").apply {
            @Suppress("DEPRECATION")
            setFlags(
                MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setSessionActivity(openAppIntent)
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    if (!controller.isPlaying.value) controller.togglePlayPause()
                }

                override fun onPause() {
                    if (controller.isPlaying.value) controller.togglePlayPause()
                }

                override fun onSkipToNext() {
                    controller.nextTrack()
                }

                override fun onSkipToPrevious() {
                    controller.previousTrack()
                }

                override fun onSeekTo(pos: Long) {
                    controller.seekTo(pos / 1000.0)
                }

                override fun onStop() {
                    if (controller.isPlaying.value) controller.togglePlayPause()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            })
            isActive = true
        }

        val initial = currentSnapshot(controller)
        updateMediaSession(initial, null)
        promoteToForeground(buildNotification(initial, null))

        stateJob = scope.launch {
            combine(
                controller.currentSong,
                controller.isPlaying,
                controller.isLoading,
                controller.currentTimeSec,
                controller.durationSec
            ) { song, isPlaying, isLoading, posSec, durSec ->
                Snapshot(
                    song = song,
                    isPlaying = isPlaying,
                    isBuffering = isLoading,
                    positionMs = (posSec * 1000.0).toLong().coerceAtLeast(0L),
                    durationMs = (durSec * 1000.0).toLong().coerceAtLeast(0L)
                )
            }.collect { snap ->
                val artUrl = snap.song?.highResArtworkUrl(512)?.takeIf { it.isNotBlank() }
                    ?: snap.song?.artworkUrl?.takeIf { it.isNotBlank() }

                if (artUrl != null && artUrl != requestedArtworkUrl) {
                    startArtworkLoad(artUrl, snap.song?.artworkUrl, controller)
                } else if (artUrl == null && loadedArtworkBitmap != null) {
                    requestedArtworkUrl = null
                    loadedArtworkUrl = null
                    loadedArtworkBitmap = null
                }

                val currentArt = loadedArtworkBitmap.takeIf { artUrl != null && artUrl == loadedArtworkUrl }
                updatePlaybackState(snap)

                val shouldUpdateMeta = snap.song?.id != lastSongId ||
                    snap.isPlaying != lastPlaying ||
                    loadedArtworkUrl != lastArtUrl ||
                    snap.durationMs != lastDurationMs

                if (shouldUpdateMeta) {
                    lastSongId = snap.song?.id
                    lastPlaying = snap.isPlaying
                    lastArtUrl = loadedArtworkUrl
                    lastDurationMs = snap.durationMs
                    updateMetadata(snap, currentArt)
                    getSystemService(NotificationManager::class.java)
                        ?.notify(NOTIFICATION_ID, buildNotification(snap, currentArt))
                }
            }
        }
    }

    private fun currentSnapshot(controller: AudioPlayerController): Snapshot = Snapshot(
        song = controller.currentSong.value,
        isPlaying = controller.isPlaying.value,
        isBuffering = controller.isLoading.value,
        positionMs = (controller.currentTimeSec.value * 1000.0).toLong().coerceAtLeast(0L),
        durationMs = (controller.durationSec.value * 1000.0).toLong().coerceAtLeast(0L)
    )

    private fun startArtworkLoad(
        primaryUrl: String,
        fallbackUrl: String?,
        controller: AudioPlayerController
    ) {
        requestedArtworkUrl = primaryUrl
        artworkJob?.cancel()
        artworkJob = scope.launch {
            val bitmap = loadArtworkBitmap(primaryUrl)
                ?: fallbackUrl?.takeIf { it.isNotBlank() && it != primaryUrl }?.let { loadArtworkBitmap(it) }
            if (requestedArtworkUrl != primaryUrl) return@launch
            if (bitmap != null) {
                loadedArtworkUrl = primaryUrl
                loadedArtworkBitmap = bitmap
                val latest = currentSnapshot(controller)
                lastArtUrl = primaryUrl
                updateMetadata(latest, bitmap)
                getSystemService(NotificationManager::class.java)
                    ?.notify(NOTIFICATION_ID, buildNotification(latest, bitmap))
            } else {
                requestedArtworkUrl = null
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val controller = (application as AlvaApplication).playerController
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> controller.togglePlayPause()
            ACTION_NEXT -> controller.nextTrack()
            ACTION_PREV -> controller.previousTrack()
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        val snap = currentSnapshot(controller)
        val art = loadedArtworkBitmap.takeIf { loadedArtworkUrl == snap.song?.highResArtworkUrl(512) }
        updateMediaSession(snap, art)
        promoteToForeground(buildNotification(snap, art))
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        val controller = (application as AlvaApplication).playerController
        if (!controller.isPlaying.value) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        stateJob?.cancel()
        artworkJob?.cancel()
        scope.cancel()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun updateMediaSession(snap: Snapshot, artwork: Bitmap?) {
        updatePlaybackState(snap)
        updateMetadata(snap, artwork)
    }

    private fun updatePlaybackState(snap: Snapshot) {
        val session = mediaSession ?: return
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP

        val stateCode = when {
            snap.isBuffering -> PlaybackState.STATE_BUFFERING
            snap.isPlaying -> PlaybackState.STATE_PLAYING
            snap.song != null -> PlaybackState.STATE_PAUSED
            else -> PlaybackState.STATE_NONE
        }

        val state = PlaybackState.Builder()
            .setActions(actions)
            .setState(stateCode, snap.positionMs, if (snap.isPlaying) 1f else 0f)
            .build()
        session.setPlaybackState(state)
    }

    private fun updateMetadata(snap: Snapshot, artwork: Bitmap?) {
        val session = mediaSession ?: return
        val song = snap.song ?: return
        val safeArt = artwork?.takeIf { !it.isRecycled }
        val meta = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, song.id)
            .putString(MediaMetadata.METADATA_KEY_TITLE, song.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, song.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, song.album)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, snap.durationMs)
            .apply {
                if (safeArt != null) {
                    putBitmap(MediaMetadata.METADATA_KEY_ART, safeArt)
                    putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, safeArt)
                    putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, safeArt)
                }
            }
            .build()
        session.setMetadata(meta)
    }

    private fun promoteToForeground(notification: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun buildNotification(snap: Snapshot, artwork: Bitmap?): Notification {
        val song = snap.song
        val safeArt = artwork?.takeIf { !it.isRecycled }
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_media_previous),
            "Previous",
            serviceActionIntent(ACTION_PREV, 1)
        ).build()

        val playPauseIcon = if (snap.isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(this, playPauseIcon),
            if (snap.isPlaying) "Pause" else "Play",
            serviceActionIntent(ACTION_PLAY_PAUSE, 2)
        ).build()

        val nextAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_media_next),
            "Next",
            serviceActionIntent(ACTION_NEXT, 3)
        ).build()

        val style = Notification.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
            .setMediaSession(mediaSession?.sessionToken)

        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_music)
            .setColor(0xFFFA233B.toInt())
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setContentTitle(song?.title ?: "Alva")
            .setContentText(song?.artist ?: "Music Player")
            .setLargeIcon(safeArt)
            .setContentIntent(contentIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .setStyle(style)
            .build()
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, AlvaPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private suspend fun loadArtworkBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val request = ImageRequest.Builder(this@AlvaPlaybackService)
                .data(url)
                .allowHardware(false)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .size(512)
                .build()
            val result = Coil.imageLoader(this@AlvaPlaybackService).execute(request)
            val raw = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                ?: return@runCatching null
            raw.copy(Bitmap.Config.ARGB_8888, false)
        }.getOrNull()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Alva Playback",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Lock screen and Control Center media player controls"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "alva_playback_v2"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_PLAY_PAUSE = "com.alva.music.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.alva.music.ACTION_NEXT"
        const val ACTION_PREV = "com.alva.music.ACTION_PREV"
        const val ACTION_STOP = "com.alva.music.ACTION_STOP"
    }
}
