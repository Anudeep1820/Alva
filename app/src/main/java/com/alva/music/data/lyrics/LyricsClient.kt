package com.alva.music.data.lyrics

import com.alva.music.data.model.LyricLine
import com.alva.music.data.model.Song
import com.alva.music.data.model.SongLyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class LyricsClient(
    baseClient: OkHttpClient = OkHttpClient()
) {
    private val client = baseClient.newBuilder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, SongLyrics>()
    private val lrcLineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
    private val noiseParenRegex = Regex("""\((?:Official|Lyric|Audio|Video|Music Video|HD|4K|Visualizer)[^)]*\)""", RegexOption.IGNORE_CASE)
    private val noiseBracketRegex = Regex("""\[(?:Official|Lyric|Audio|Video|Music Video|HD|4K|Visualizer)[^\]]*]""", RegexOption.IGNORE_CASE)

    suspend fun fetchLyrics(song: Song): SongLyrics? = withContext(Dispatchers.IO) {
        cache[song.id]?.let { return@withContext it }

        val cleanTitle = cleanTrackText(song.title)
        val cleanArtist = cleanTrackText(
            song.artist.substringBefore("•").substringBefore(",")
        )
        val durationSec = if (song.durationMs > 10_000L) (song.durationMs / 1000L).toInt() else null

        val exact = runCatching { fetchExact(cleanTitle, cleanArtist, durationSec) }.getOrNull()
        if (exact != null && exact.hasAny) {
            cache[song.id] = exact
            return@withContext exact
        }

        val searched = runCatching { fetchSearch(cleanTitle, cleanArtist) }.getOrNull()
        if (searched != null && searched.hasAny) {
            cache[song.id] = searched
            return@withContext searched
        }

        null
    }

    private fun fetchExact(title: String, artist: String, durationSec: Int?): SongLyrics? {
        if (title.isBlank()) return null
        val urlBuilder = "https://lrclib.net/api/get".toHttpUrlOrNull()?.newBuilder() ?: return null
        urlBuilder.addQueryParameter("track_name", title)
        if (artist.isNotBlank()) urlBuilder.addQueryParameter("artist_name", artist)
        if (durationSec != null) urlBuilder.addQueryParameter("duration", durationSec.toString())

        val req = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", "Alva/1.0 (Android)")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            return parseLyricsObject(JSONObject(body))
        }
    }

    private fun fetchSearch(title: String, artist: String): SongLyrics? {
        val query = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ").trim()
        if (query.isBlank()) return null
        val url = "https://lrclib.net/api/search".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", query)
            ?.build() ?: return null

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Alva/1.0 (Android)")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val arr = JSONArray(body)
            var bestPlain: SongLyrics? = null
            for (i in 0 until minOf(arr.length(), 8)) {
                val obj = arr.optJSONObject(i) ?: continue
                val parsed = parseLyricsObject(obj)
                if (parsed.hasSynced) return parsed
                if (bestPlain == null && parsed.hasAny) bestPlain = parsed
            }
            return bestPlain
        }
    }

    private fun parseLyricsObject(obj: JSONObject): SongLyrics {
        val syncedRaw = obj.optString("syncedLyrics", "")
        val plainRaw = obj.optString("plainLyrics", "").trim()
        return SongLyrics(
            syncedLines = parseLrc(syncedRaw),
            plainLyrics = plainRaw,
            sourceLabel = "LRCLIB"
        )
    }

    private fun parseLrc(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val lines = ArrayList<LyricLine>()
        for (rawLine in raw.lineSequence()) {
            val matches = lrcLineRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val lastBracket = rawLine.lastIndexOf(']')
            if (lastBracket < 0) continue
            val text = rawLine.substring(lastBracket + 1).trim()
            if (text.isEmpty()) continue

            for (m in matches) {
                val mins = m.groupValues[1].toLongOrNull() ?: 0L
                val secs = m.groupValues[2].toLongOrNull() ?: 0L
                val frac = m.groupValues.getOrNull(3).orEmpty()
                val fracVal = frac.toLongOrNull() ?: 0L
                val ms = when (frac.length) {
                    1 -> fracVal * 100L
                    2 -> fracVal * 10L
                    3 -> fracVal
                    else -> 0L
                }
                lines.add(LyricLine(mins * 60_000L + secs * 1_000L + ms, text))
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    private fun cleanTrackText(input: String): String {
        return input
            .replace(noiseParenRegex, "")
            .replace(noiseBracketRegex, "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
