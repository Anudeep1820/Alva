package com.alva.music.playback

import android.content.Context
import android.util.Log
import com.alva.music.data.library.LibraryStore
import com.alva.music.data.lyrics.LyricsClient
import com.alva.music.data.model.RepeatMode
import com.alva.music.data.model.SleepTimerOption
import com.alva.music.data.model.Song
import com.alva.music.data.model.SongLyrics
import com.alva.music.data.youtube.YouTubeMusicClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Primary instant playback controller powered by [AlvaWebPlayerHost] (official YouTube IFrame API),
 * avoiding HTTP 403 / PO-token blocks and 5-15s InnerTube/NewPipe stalls.
 * Mirrors the exact architecture of REFEL-macOS.
 */
class AudioPlayerController(
    context: Context,
    private val youtubeClient: YouTubeMusicClient,
    private val lyricsClient: LyricsClient,
    private val libraryStore: LibraryStore
) : AlvaWebPlayerHost.Listener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val webPlayerHost: AlvaWebPlayerHost by lazy {
        AlvaWebPlayerHost(appContext, this)
    }

    private var queueJob: Job? = null
    private var lyricsJob: Job? = null
    private var sleepJob: Job? = null
    private var pendingEndOfSongSleep = false

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _currentTimeSec = MutableStateFlow(0.0)
    val currentTimeSec: StateFlow<Double> = _currentTimeSec.asStateFlow()

    private val _durationSec = MutableStateFlow(0.0)
    val durationSec: StateFlow<Double> = _durationSec.asStateFlow()

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _currentLyrics = MutableStateFlow<SongLyrics?>(null)
    val currentLyrics: StateFlow<SongLyrics?> = _currentLyrics.asStateFlow()

    private val _isLoadingLyrics = MutableStateFlow(false)
    val isLoadingLyrics: StateFlow<Boolean> = _isLoadingLyrics.asStateFlow()

    private val _activeLyricIndex = MutableStateFlow(-1)
    val activeLyricIndex: StateFlow<Int> = _activeLyricIndex.asStateFlow()

    private val _sleepTimer = MutableStateFlow<SleepTimerOption>(SleepTimerOption.Off)
    val sleepTimer: StateFlow<SleepTimerOption> = _sleepTimer.asStateFlow()

    private val _qualityLabel = MutableStateFlow("AAC")
    val qualityLabel: StateFlow<String> = _qualityLabel.asStateFlow()

    // === AlvaWebPlayerHost.Listener ===

    override fun onWebPlayerReady() {
        Log.d(TAG, "YouTube IFrame player ready")
        webPlayerHost.setVolume(if (_isMuted.value) 0 else (_volume.value * 100).toInt())
    }

    override fun onWebPlayerStateChanged(isPlaying: Boolean, isBuffering: Boolean, isEnded: Boolean) {
        _isPlaying.value = isPlaying
        _isLoading.value = isBuffering
        if (isEnded) {
            handleTrackEnded()
        }
    }

    override fun onWebPlayerProgress(positionMs: Long, durationMs: Long) {
        _currentTimeSec.value = positionMs / 1000.0
        if (durationMs > 0L) {
            _durationSec.value = durationMs / 1000.0
        }
        updateActiveLyricIndex(positionMs)
    }

    override fun onWebPlayerError(errorCode: Int, message: String) {
        Log.w(TAG, "WebPlayer error $errorCode: $message")
        _isLoading.value = false
        _isPlaying.value = false
    }

    // === Public Controls ===

    fun play(song: Song, inQueue: List<Song>? = null) {
        if (inQueue != null && inQueue.isNotEmpty()) {
            _queue.value = inQueue
            val idx = inQueue.indexOfFirst { it.id == song.id }
            _currentIndex.value = if (idx >= 0) idx else 0
        } else if (_queue.value.isEmpty()) {
            _queue.value = listOf(song)
            _currentIndex.value = 0
        } else {
            val idx = _queue.value.indexOfFirst { it.id == song.id }
            if (idx >= 0) {
                _currentIndex.value = idx
            } else {
                val updated = _queue.value.toMutableList()
                val insertAt = (_currentIndex.value + 1).coerceIn(0, updated.size)
                updated.add(insertAt, song)
                _queue.value = updated
                _currentIndex.value = insertAt
            }
        }

        _currentSong.value = song
        _currentTimeSec.value = 0.0
        _durationSec.value = if (song.durationMs > 0L) song.durationMs / 1000.0 else 0.0
        _isLoading.value = true
        _isPlaying.value = false
        _qualityLabel.value = "HQ"

        libraryStore.recordPlayed(song)
        loadLyricsFor(song)

        val videoId = song.videoId ?: song.id
        webPlayerHost.setVolume(if (_isMuted.value) 0 else (_volume.value * 100).toInt())
        webPlayerHost.loadVideo(videoId)

        // Start foreground MediaSession service for Lock Screen & Control Center controls
        runCatching {
            val intent = android.content.Intent(appContext, AlvaPlaybackService::class.java)
            androidx.core.content.ContextCompat.startForegroundService(appContext, intent)
        }.onFailure {
            Log.w(TAG, "Could not start AlvaPlaybackService", it)
        }

        // Auto-fill Up Next queue when running low
        if (_queue.value.size - 1 <= _currentIndex.value) {
            queueJob?.cancel()
            queueJob = scope.launch {
                youtubeClient.getUpNextRadio(videoId).onSuccess { related ->
                    val existingIds = _queue.value.map { it.id }.toSet()
                    val fresh = related.filterNot { it.id in existingIds }.take(15)
                    if (fresh.isNotEmpty()) {
                        _queue.value = _queue.value + fresh
                    }
                }
            }
        }
    }

    private fun updateActiveLyricIndex(positionMs: Long) {
        val lines = _currentLyrics.value?.syncedLines ?: return
        if (lines.isEmpty()) {
            _activeLyricIndex.value = -1
            return
        }
        var active = -1
        for (i in lines.indices) {
            if (positionMs >= lines[i].timeMs - 150L) {
                active = i
            } else {
                break
            }
        }
        if (_activeLyricIndex.value != active) {
            _activeLyricIndex.value = active
        }
    }

    private fun loadLyricsFor(song: Song) {
        lyricsJob?.cancel()
        _currentLyrics.value = null
        _activeLyricIndex.value = -1
        _isLoadingLyrics.value = true
        lyricsJob = scope.launch {
            val lyrics = lyricsClient.fetchLyrics(song)
            _currentLyrics.value = lyrics
            _isLoadingLyrics.value = false
        }
    }

    fun togglePlayPause() {
        if (_currentSong.value == null) return
        if (_isPlaying.value) {
            webPlayerHost.pause()
            _isPlaying.value = false
        } else {
            webPlayerHost.play()
            runCatching {
                val intent = android.content.Intent(appContext, AlvaPlaybackService::class.java)
                androidx.core.content.ContextCompat.startForegroundService(appContext, intent)
            }
        }
    }

    fun seekTo(seconds: Double) {
        val ms = (seconds * 1000.0).toLong().coerceAtLeast(0L)
        webPlayerHost.seekTo(ms)
        _currentTimeSec.value = seconds
        updateActiveLyricIndex(ms)
    }

    fun nextTrack() {
        val q = _queue.value
        if (q.isEmpty()) return
        val nextIdx = if (_isShuffle.value && q.size > 1) {
            q.indices.filter { it != _currentIndex.value }.random()
        } else {
            val candidate = _currentIndex.value + 1
            if (candidate < q.size) candidate else if (_repeatMode.value == RepeatMode.ALL) 0 else return
        }
        _currentIndex.value = nextIdx
        play(q[nextIdx])
    }

    fun previousTrack() {
        if (_currentTimeSec.value > 3.0) {
            seekTo(0.0)
            return
        }
        val q = _queue.value
        if (q.isEmpty()) return
        val prevIdx = if (_currentIndex.value > 0) _currentIndex.value - 1 else q.lastIndex
        _currentIndex.value = prevIdx
        play(q[prevIdx])
    }

    private fun handleTrackEnded() {
        if (pendingEndOfSongSleep) {
            pendingEndOfSongSleep = false
            _sleepTimer.value = SleepTimerOption.Off
            webPlayerHost.pause()
            return
        }
        when (_repeatMode.value) {
            RepeatMode.ONE -> {
                seekTo(0.0)
                webPlayerHost.play()
            }
            RepeatMode.ALL, RepeatMode.OFF -> nextTrack()
        }
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
    }

    fun cycleRepeatMode() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
    }

    fun setVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _volume.value = clamped
        _isMuted.value = false
        webPlayerHost.setVolume((clamped * 100).toInt())
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        webPlayerHost.setVolume(if (next) 0 else (_volume.value * 100).toInt())
    }

    fun playNext(song: Song) {
        val updated = _queue.value.toMutableList()
        val insertAt = (_currentIndex.value + 1).coerceIn(0, updated.size)
        updated.add(insertAt, song)
        _queue.value = updated
    }

    fun addToQueue(song: Song) {
        _queue.value = _queue.value + song
    }

    fun removeFromQueue(index: Int) {
        val updated = _queue.value.toMutableList()
        if (index in updated.indices && index != _currentIndex.value) {
            updated.removeAt(index)
            _queue.value = updated
            if (index < _currentIndex.value) {
                _currentIndex.value = _currentIndex.value - 1
            }
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val q = _queue.value
        if (index in q.indices) {
            _currentIndex.value = index
            play(q[index])
        }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepJob?.cancel()
        pendingEndOfSongSleep = false
        _sleepTimer.value = option

        when (option) {
            is SleepTimerOption.Off -> Unit
            is SleepTimerOption.EndOfSong -> pendingEndOfSongSleep = true
            is SleepTimerOption.Minutes -> {
                sleepJob = scope.launch {
                    delay(option.minutes * 60_000L)
                    webPlayerHost.pause()
                    _sleepTimer.value = SleepTimerOption.Off
                }
            }
        }
    }

    companion object {
        private const val TAG = "AlvaPlayer"
    }
}
