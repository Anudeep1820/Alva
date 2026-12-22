package com.alva.music.data.library

import android.content.Context
import com.alva.music.data.model.Song
import com.alva.music.data.model.UserPlaylist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LibraryStore(context: Context) {

    private val storageFile = File(context.filesDir, "alva_library.json")

    private val _favorites = MutableStateFlow<List<Song>>(emptyList())
    val favorites: StateFlow<List<Song>> = _favorites.asStateFlow()

    private val _recentlyPlayed = MutableStateFlow<List<Song>>(emptyList())
    val recentlyPlayed: StateFlow<List<Song>> = _recentlyPlayed.asStateFlow()

    private val _playlists = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val playlists: StateFlow<List<UserPlaylist>> = _playlists.asStateFlow()

    init {
        load()
    }

    fun isFavorite(song: Song): Boolean = _favorites.value.any { it.id == song.id }

    fun toggleFavorite(song: Song) {
        val current = _favorites.value.toMutableList()
        val idx = current.indexOfFirst { it.id == song.id }
        if (idx >= 0) {
            current.removeAt(idx)
        } else {
            current.add(0, song)
        }
        _favorites.value = current
        save()
    }

    fun recordPlayed(song: Song) {
        val current = _recentlyPlayed.value.filterNot { it.id == song.id }.toMutableList()
        current.add(0, song)
        _recentlyPlayed.value = current.take(60)
        save()
    }

    fun createPlaylist(name: String, description: String = ""): UserPlaylist {
        val cleaned = name.trim().ifEmpty { "Untitled Playlist" }
        val playlist = UserPlaylist(name = cleaned, description = description)
        _playlists.value = _playlists.value + playlist
        save()
        return playlist
    }

    fun deletePlaylist(id: String) {
        _playlists.value = _playlists.value.filterNot { it.id == id }
        save()
    }

    fun addSong(song: Song, toPlaylistId: String) {
        _playlists.value = _playlists.value.map { playlist ->
            if (playlist.id == toPlaylistId && playlist.songs.none { it.id == song.id }) {
                playlist.copy(songs = playlist.songs + song)
            } else {
                playlist
            }
        }
        save()
    }

    fun removeSong(song: Song, fromPlaylistId: String) {
        _playlists.value = _playlists.value.map { playlist ->
            if (playlist.id == fromPlaylistId) {
                playlist.copy(songs = playlist.songs.filterNot { it.id == song.id })
            } else {
                playlist
            }
        }
        save()
    }

    fun allSavedSongs(): List<Song> {
        val seen = HashSet<String>()
        val combined = ArrayList<Song>()
        val all = _favorites.value + _recentlyPlayed.value + _playlists.value.flatMap { it.songs }
        for (song in all) {
            if (seen.add(song.id)) combined.add(song)
        }
        return combined
    }

    private fun load() {
        runCatching {
            if (!storageFile.exists()) return
            val root = JSONObject(storageFile.readText())
            _favorites.value = parseSongs(root.optJSONArray("favorites"))
            _recentlyPlayed.value = parseSongs(root.optJSONArray("recentlyPlayed"))
            _playlists.value = parsePlaylists(root.optJSONArray("playlists"))
        }
    }

    private fun save() {
        runCatching {
            val root = JSONObject().apply {
                put("favorites", encodeSongs(_favorites.value))
                put("recentlyPlayed", encodeSongs(_recentlyPlayed.value))
                put("playlists", encodePlaylists(_playlists.value))
            }
            val tmp = File(storageFile.parentFile, "alva_library.json.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(storageFile)) {
                storageFile.writeText(root.toString())
                tmp.delete()
            }
        }
    }

    private fun encodeSongs(songs: List<Song>): JSONArray = JSONArray().apply {
        songs.forEach { s ->
            put(
                JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("artist", s.artist)
                    put("album", s.album)
                    put("artworkUrl", s.artworkUrl ?: "")
                    put("durationText", s.durationText)
                    put("durationMs", s.durationMs)
                    put("videoId", s.videoId ?: "")
                }
            )
        }
    }

    private fun parseSongs(arr: JSONArray?): List<Song> {
        if (arr == null) return emptyList()
        val list = ArrayList<Song>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                Song(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    artist = o.optString("artist"),
                    album = o.optString("album"),
                    artworkUrl = o.optString("artworkUrl").takeIf { it.isNotBlank() },
                    durationText = o.optString("durationText"),
                    durationMs = o.optLong("durationMs", 0L),
                    videoId = o.optString("videoId").takeIf { it.isNotBlank() }
                )
            )
        }
        return list.filter { it.id.isNotBlank() }
    }

    private fun encodePlaylists(playlists: List<UserPlaylist>): JSONArray = JSONArray().apply {
        playlists.forEach { p ->
            put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("description", p.description)
                    put("createdAt", p.createdAt)
                    put("songs", encodeSongs(p.songs))
                }
            )
        }
    }

    private fun parsePlaylists(arr: JSONArray?): List<UserPlaylist> {
        if (arr == null) return emptyList()
        val list = ArrayList<UserPlaylist>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                UserPlaylist(
                    id = o.optString("id"),
                    name = o.optString("name", "Untitled Playlist"),
                    description = o.optString("description"),
                    songs = parseSongs(o.optJSONArray("songs")),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return list.filter { it.id.isNotBlank() }
    }
}
