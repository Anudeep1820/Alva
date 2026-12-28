package com.alva.music.data.model

import java.util.UUID

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String? = null,
    val durationText: String = "",
    val durationMs: Long = 0L,
    val videoId: String? = null
) {
    fun highResArtworkUrl(size: Int = 640): String? {
        val raw = artworkUrl?.takeIf { it.isNotBlank() } ?: return null
        return when {
            raw.contains("googleusercontent.com") -> {
                val base = raw.substringBefore("=")
                "$base=w$size-h$size-l90-rj"
            }
            raw.contains("i.ytimg.com") -> {
                raw.replace("hqdefault", "sddefault")
            }
            else -> raw
        }
    }

    val formattedDuration: String
        get() {
            if (durationText.isNotBlank()) return durationText
            if (durationMs <= 0L) return "--:--"
            val totalSeconds = (durationMs / 1000L).toInt()
            return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
        }
}

data class HomeSection(
    val title: String,
    val subtitle: String = "",
    val songs: List<Song>
) {
    val id: String get() = title
}

data class UserPlaylist(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val songs: List<Song> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val coverSong: Song? get() = songs.firstOrNull()
}

data class LyricLine(
    val timeMs: Long,
    val text: String
) {
    val id: String get() = "$timeMs-${text.take(16)}"
}

data class SongLyrics(
    val syncedLines: List<LyricLine>,
    val plainLyrics: String,
    val sourceLabel: String = "LRCLIB"
) {
    val hasSynced: Boolean get() = syncedLines.isNotEmpty()
    val hasAny: Boolean get() = syncedLines.isNotEmpty() || plainLyrics.isNotBlank()
}

data class StreamCandidate(
    val url: String,
    val userAgent: String,
    val bitrateKbps: Int,
    val codec: String,
    val mimeType: String,
    val clientLabel: String,
    val contentLength: Long = -1L
)

data class ResolvedStream(
    val candidates: List<StreamCandidate>,
    val durationMs: Long,
    val artworkUrl: String?
)

enum class RepeatMode {
    OFF, ALL, ONE
}

sealed class SleepTimerOption(val id: String, val label: String) {
    data object Off : SleepTimerOption("off", "Off")
    data class Minutes(val minutes: Int) : SleepTimerOption("min-$minutes", "$minutes min")
    data object EndOfSong : SleepTimerOption("end", "End of Current Song")

    companion object {
        val presets: List<SleepTimerOption>
            get() = listOf(
                Off,
                Minutes(5),
                Minutes(15),
                Minutes(30),
                Minutes(45),
                Minutes(60),
                EndOfSong
            )
    }
}

enum class RightPanelTab(val label: String) {
    LYRICS("Lyrics"),
    QUEUE("Playing Next")
}

sealed class NavigationItem(val id: String, val title: String) {
    data object Home : NavigationItem("home", "Home")
    data object Browse : NavigationItem("browse", "New")
    data object Radio : NavigationItem("radio", "Radio")
    data object Search : NavigationItem("search", "Search")
    data object RecentlyAdded : NavigationItem("recentlyAdded", "Recently Added")
    data object Favorites : NavigationItem("favorites", "Favorite Songs")
    data object Songs : NavigationItem("songs", "Songs")
    data object Albums : NavigationItem("albums", "Albums")
    data object Settings : NavigationItem("settings", "Settings")
    data class Playlist(val playlistId: String) : NavigationItem("playlist-$playlistId", "Playlist")
}

fun formatTimeSeconds(seconds: Double): String {
    if (!seconds.isFinite() || seconds < 0.0) return "0:00"
    val total = seconds.toLong()
    val mins = total / 60L
    val secs = total % 60L
    return "%d:%02d".format(mins, secs)
}

fun formatTimeMs(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}
