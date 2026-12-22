package com.alva.music.data.youtube

import android.util.Log
import com.alva.music.data.model.HomeSection
import com.alva.music.data.model.ResolvedStream
import com.alva.music.data.model.Song
import com.alva.music.data.model.StreamCandidate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class YouTubeMusicClient {

    @Volatile
    var activeStreamUserAgent: String = IOS_USER_AGENT

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val mediaOkHttpClient: OkHttpClient = okHttpClient.newBuilder()
        .addInterceptor { chain ->
            val req = chain.request()
            val url = req.url.toString()
            if (url.contains("googlevideo.com")) {
                chain.proceed(
                    req.newBuilder()
                        .header("User-Agent", activeStreamUserAgent)
                        .build()
                )
            } else {
                chain.proceed(req)
            }
        }
        .build()

    private val probeClient: OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    private val streamCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, ResolvedStream>>()
    private val initialized = AtomicBoolean(false)
    private var cachedHome: List<HomeSection>? = null
    private var cachedBrowse: List<HomeSection>? = null

    init {
        ensureNewPipeInitialized()
    }

    private fun ensureNewPipeInitialized() {
        if (initialized.compareAndSet(false, true)) {
            runCatching {
                NewPipe.init(OkHttpNewPipeDownloader(okHttpClient))
            }.onFailure {
                initialized.set(false)
                Log.e(TAG, "Failed to initialize NewPipe", it)
            }
        }
    }

    suspend fun searchSongs(query: String): Result<List<Song>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())

        val innerTubeSongs = try {
            searchInnerTubeSongs(trimmed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "InnerTube search failed for '$trimmed'", e)
            emptyList()
        }

        if (innerTubeSongs.isNotEmpty()) {
            return@withContext Result.success(innerTubeSongs.distinctBy { it.id })
        }

        try {
            val fallback = searchWithNewPipe(trimmed).distinctBy { it.id }
            Result.success(fallback)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "NewPipe search fallback failed", e)
            Result.failure(e)
        }
    }

    suspend fun getHomeFeed(forceRefresh: Boolean = false): List<HomeSection> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) cachedHome?.let { return@withContext it }

            val shelves = listOf(
                Triple("Top Picks for You", "Hand-picked essentials right now", "top hits global 2026 official audio"),
                Triple("Pop Essentials", "Bright hooks & chart toppers", "popular pop songs official audio"),
                Triple("Chill & Lo-Fi", "Relaxed beats & soft vocals", "chill lofi beats study music"),
                Triple("Hip-Hop & R&B", "Fresh verses & late-night grooves", "popular hip hop rnb songs"),
                Triple("Telugu Hits", "Trending Tollywood soundtracks", "telugu hit songs 2026")
            )

            val loaded = fetchShelves(shelves)
            if (loaded.isNotEmpty()) cachedHome = loaded
            loaded
        }

    suspend fun getBrowseFeed(forceRefresh: Boolean = false): List<HomeSection> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) cachedBrowse?.let { return@withContext it }

            val shelves = listOf(
                Triple("New Releases", "Fresh drops across genres", "new music releases 2026 official audio"),
                Triple("Trending Worldwide", "What everyone is playing", "viral songs 2026 official audio"),
                Triple("Electronic & Dance", "Late-night club energy", "electronic dance hits 2026"),
                Triple("Acoustic Sessions", "Stripped-down & intimate", "acoustic cover songs chill")
            )

            val loaded = fetchShelves(shelves)
            if (loaded.isNotEmpty()) cachedBrowse = loaded
            loaded
        }

    suspend fun getRadioStation(query: String): List<Song> = withContext(Dispatchers.IO) {
        searchSongs(query).getOrDefault(emptyList()).take(20)
    }

    suspend fun getUpNextRadio(videoId: String): Result<List<Song>> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("context", buildWebRemixContext())
                put("videoId", videoId)
                put("playlistId", "RDAMVM$videoId")
                put("isAudioOnly", true)
            }
            val json = postInnerTube("/next", payload)
            Result.success(parseNextQueue(json, excludeVideoId = videoId).distinctBy { it.id })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun resolveStream(videoId: String): Result<ResolvedStream> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            streamCache[videoId]?.let { (ts, cached) ->
                if (now - ts < STREAM_CACHE_TTL_MS && cached.candidates.isNotEmpty()) {
                    Log.d(TAG, "Stream cache HIT for $videoId")
                    return@withContext Result.success(cached)
                }
            }

            val startTime = System.currentTimeMillis()
            val allCandidates = ArrayList<StreamCandidate>()
            var resolvedDurationMs = 0L
            var resolvedArtwork: String? = null

            data class ClientProfile(
                val clientName: String,
                val clientId: String,
                val version: String,
                val userAgent: String,
                val androidSdk: Int? = null,
                val deviceModel: String? = null,
                val deviceMake: String? = null,
                val osName: String? = null,
                val osVersion: String? = null
            )

            val profiles = listOf(
                ClientProfile(
                    clientName = "IOS",
                    clientId = "5",
                    version = "20.10.4",
                    userAgent = IOS_USER_AGENT,
                    deviceMake = "Apple",
                    deviceModel = "iPhone16,2",
                    osName = "iPhone",
                    osVersion = "18.3.2.22D82"
                ),
                ClientProfile(
                    clientName = "ANDROID",
                    clientId = "3",
                    version = "20.10.38",
                    userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
                    androidSdk = 34,
                    deviceMake = "Google",
                    deviceModel = "Pixel 8",
                    osName = "Android",
                    osVersion = "14"
                )
            )

            // Resolve IOS and ANDROID in parallel so we get the fastest working stream immediately!
            val parallelResults = coroutineScope {
                profiles.map { p ->
                    async {
                        val clientCandidates = ArrayList<StreamCandidate>()
                        var durMs = 0L
                        var art: String? = null
                        runCatching {
                            val clientObj = JSONObject().apply {
                                put("clientName", p.clientName)
                                put("clientVersion", p.version)
                                put("hl", "en")
                                put("gl", "US")
                                p.androidSdk?.let { put("androidSdkVersion", it) }
                                p.deviceMake?.let { put("deviceMake", it) }
                                p.deviceModel?.let { put("deviceModel", it) }
                                p.osName?.let { put("osName", it) }
                                p.osVersion?.let { put("osVersion", it) }
                            }
                            val payload = JSONObject().apply {
                                put("videoId", videoId)
                                put("contentCheckOk", true)
                                put("racyCheckOk", true)
                                put("context", JSONObject().put("client", clientObj))
                            }
                            val req = Request.Builder()
                                .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                                .header("Content-Type", "application/json")
                                .header("User-Agent", p.userAgent)
                                .header("X-YouTube-Client-Name", p.clientId)
                                .header("X-YouTube-Client-Version", p.version)
                                .build()

                            okHttpClient.newCall(req).execute().use { resp ->
                                if (!resp.isSuccessful) return@use
                                val body = resp.body?.string() ?: return@use
                                val json = JSONObject(body)
                                val streamingData = json.optJSONObject("streamingData") ?: return@use
                                val videoDetails = json.optJSONObject("videoDetails")
                                val durSec = videoDetails?.optString("lengthSeconds")?.toLongOrNull() ?: 0L
                                if (durSec > 0L) durMs = durSec * 1000L

                                val thumbs = videoDetails?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                                if (thumbs != null && thumbs.length() > 0) {
                                    art = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url")
                                }

                                val formats = streamingData.optJSONArray("adaptiveFormats") ?: return@use
                                for (i in 0 until formats.length()) {
                                    val f = formats.optJSONObject(i) ?: continue
                                    val mime = f.optString("mimeType", "")
                                    if (!mime.startsWith("audio/")) continue
                                    val url = f.optString("url", "")
                                    if (url.isBlank()) continue
                                    val bitrate = f.optInt("bitrate", 0) / 1000
                                    val codec = mime.substringAfter("codecs=\"").substringBefore("\"").ifBlank { "audio" }
                                    val len = f.optString("contentLength").toLongOrNull() ?: -1L
                                    clientCandidates.add(
                                        StreamCandidate(
                                            url = url,
                                            userAgent = p.userAgent,
                                            bitrateKbps = bitrate,
                                            codec = codec,
                                            mimeType = mime.substringBefore(";"),
                                            clientLabel = p.clientName,
                                            contentLength = len
                                        )
                                    )
                                }
                            }
                        }.onFailure {
                            Log.w(TAG, "InnerTube ${p.clientName} failed for $videoId: ${it.message}")
                        }
                        val sorted = clientCandidates.sortedByDescending {
                            val codecBonus = when {
                                it.mimeType.contains("mp4") || it.codec.contains("mp4a") -> 20
                                it.codec.contains("opus") -> 10
                                else -> 0
                            }
                            it.bitrateKbps + codecBonus
                        }.take(2)
                        Triple(sorted, durMs, art)
                    }
                }.map { it.await() }
            }

            for ((sorted, durMs, art) in parallelResults) {
                if (resolvedDurationMs == 0L && durMs > 0L) resolvedDurationMs = durMs
                if (resolvedArtwork == null && !art.isNullOrBlank()) resolvedArtwork = art
                allCandidates.addAll(sorted)
            }

            // Pick the first candidate that actually responds 2xx (avoid HTTP 403)
            val working = allCandidates.firstOrNull { isStreamReachable(it) }
            if (working != null) {
                val ordered = listOf(working) + allCandidates.filterNot { it.url == working.url }.take(2)
                val resolved = ResolvedStream(ordered, resolvedDurationMs, resolvedArtwork)
                streamCache[videoId] = System.currentTimeMillis() to resolved
                Log.d(TAG, "Resolved ${working.clientLabel} working stream for $videoId in ${System.currentTimeMillis() - startTime}ms")
                return@withContext Result.success(resolved)
            }

            // Fallback to NewPipeExtractor ONLY if all direct InnerTube clients failed probe
            runCatching {
                ensureNewPipeInitialized()
                val url = "https://www.youtube.com/watch?v=$videoId"
                val info = ServiceList.YouTube.getStreamExtractor(url).apply { fetchPage() }
                if (info.length > 0 && resolvedDurationMs == 0L) {
                    resolvedDurationMs = info.length * 1000L
                }
                if (resolvedArtwork == null) {
                    resolvedArtwork = info.thumbnails.maxByOrNull { it.width }?.url
                }
                info.audioStreams
                    .filter { !it.content.isNullOrBlank() }
                    .sortedByDescending { it.averageBitrate }
                    .take(2)
                    .forEach { stream ->
                        allCandidates.add(
                            StreamCandidate(
                                url = stream.content,
                                userAgent = OkHttpNewPipeDownloader.DEFAULT_USER_AGENT,
                                bitrateKbps = stream.averageBitrate,
                                codec = stream.codec ?: "audio",
                                mimeType = stream.format?.mimeType ?: "audio/mp4",
                                clientLabel = "NewPipe"
                            )
                        )
                    }
            }.onFailure {
                Log.w(TAG, "NewPipe stream fallback failed for $videoId", it)
            }

            val deduped = allCandidates.distinctBy { it.url }.take(4)
            if (deduped.isEmpty()) {
                Result.failure(IllegalStateException("Could not extract audio stream for $videoId"))
            } else {
                val resolved = ResolvedStream(deduped, resolvedDurationMs, resolvedArtwork)
                streamCache[videoId] = System.currentTimeMillis() to resolved
                Log.d(TAG, "Resolved ${deduped.size} fallback candidate(s) for $videoId in ${System.currentTimeMillis() - startTime}ms")
                Result.success(resolved)
            }
        }

    private fun isStreamReachable(candidate: StreamCandidate): Boolean {
        val status = runCatching {
            val req = Request.Builder()
                .url(candidate.url)
                .header("User-Agent", candidate.userAgent)
                .header("Range", "bytes=0-16383")
                .build()
            probeClient.newCall(req).execute().use { it.code }
        }.getOrDefault(-1)
        Log.d(TAG, "Probe ${candidate.clientLabel} ${candidate.bitrateKbps}kbps -> HTTP $status")
        return status in 200..299
    }

    private suspend fun fetchShelves(
        shelves: List<Triple<String, String, String>>
    ): List<HomeSection> = coroutineScope {
        shelves.map { (title, subtitle, query) ->
            async {
                val songs = searchSongs(query).getOrDefault(emptyList()).take(12)
                if (songs.isNotEmpty()) HomeSection(title, subtitle, songs) else null
            }
        }.mapNotNull { it.await() }
    }

    private fun searchInnerTubeSongs(query: String): List<Song> {
        val payload = JSONObject().apply {
            put("context", buildWebRemixContext())
            put("query", query)
            put("params", "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")
        }
        val json = postInnerTube("/search", payload)
        return parseSearchSongs(json)
    }

    private fun searchWithNewPipe(query: String): List<Song> {
        ensureNewPipeInitialized()
        val handler = ServiceList.YouTube.searchQHFactory.fromQuery(
            query,
            listOf(YoutubeSearchQueryHandlerFactory.VIDEOS),
            ""
        )
        val extractor = ServiceList.YouTube.getSearchExtractor(handler)
        extractor.fetchPage()
        return extractor.initialPage.items
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { item ->
                val videoId = extractVideoId(item.url) ?: return@mapNotNull null
                val durMs = if (item.duration > 0) item.duration * 1000L else 0L
                val thumb = item.thumbnails.maxByOrNull { it.width }?.url
                Song(
                    id = videoId,
                    title = item.name,
                    artist = item.uploaderName.orEmpty().ifBlank { "YouTube Music" },
                    artworkUrl = thumb,
                    durationMs = durMs,
                    videoId = videoId
                )
            }
    }

    private fun postInnerTube(path: String, payload: JSONObject): JSONObject {
        val req = Request.Builder()
            .url("https://music.youtube.com/youtubei/v1$path?prettyPrint=false")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Content-Type", "application/json")
            .header("Origin", "https://music.youtube.com")
            .header("Referer", "https://music.youtube.com/")
            .header("User-Agent", WEB_USER_AGENT)
            .header("X-YouTube-Client-Name", "67")
            .header("X-YouTube-Client-Version", WEB_REMIX_VERSION)
            .build()

        okHttpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: throw IllegalStateException("Empty InnerTube response")
            if (!resp.isSuccessful) {
                throw IllegalStateException("InnerTube HTTP ${resp.code}")
            }
            return JSONObject(body)
        }
    }

    private fun buildWebRemixContext(): JSONObject = JSONObject().apply {
        put("client", JSONObject().apply {
            put("clientName", "WEB_REMIX")
            put("clientVersion", WEB_REMIX_VERSION)
            put("hl", "en")
            put("gl", "US")
        })
    }

    private fun parseSearchSongs(root: JSONObject): List<Song> {
        val found = ArrayList<Song>()
        collectMusicResponsiveItems(root, found)
        return found.distinctBy { it.id }
    }

    private fun collectMusicResponsiveItems(node: Any?, out: MutableList<Song>) {
        when (node) {
            is JSONObject -> {
                val renderer = node.optJSONObject("musicResponsiveListItemRenderer")
                if (renderer != null) {
                    parseResponsiveItem(renderer)?.let { out.add(it) }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    collectMusicResponsiveItems(node.opt(keys.next()), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectMusicResponsiveItems(node.opt(i), out)
                }
            }
        }
    }

    private fun parseResponsiveItem(item: JSONObject): Song? {
        val videoId = item.optJSONObject("playlistItemData")?.optString("videoId")
            ?.takeIf { it.isNotBlank() }
            ?: item.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: item.optJSONObject("overlay")
                ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
                ?.optJSONObject("watchEndpoint")
                ?.optString("videoId")
                ?.takeIf { it.isNotBlank() }
            ?: return null

        val flexColumns = item.optJSONArray("flexColumns") ?: return null
        val title = readRunsText(
            flexColumns.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")
        ).ifBlank { return null }

        val metaRuns = flexColumns.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")
            ?.optJSONArray("runs")

        val metaParts = ArrayList<String>()
        if (metaRuns != null) {
            for (i in 0 until metaRuns.length()) {
                val t = metaRuns.optJSONObject(i)?.optString("text")?.trim().orEmpty()
                if (t.isNotBlank() && t != "•" && t != "Song" && t != "Video" && t != "Single" && t != "EP") {
                    metaParts.add(t)
                }
            }
        }

        val durationText = metaParts.lastOrNull { DURATION_REGEX.matches(it) }.orEmpty()
        val nonDuration = metaParts.filterNot { DURATION_REGEX.matches(it) }
        val artist = nonDuration.firstOrNull().orEmpty().ifBlank { "YouTube Music" }
        val album = if (nonDuration.size >= 2) nonDuration[1] else ""

        val thumbs = item.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
        val art = thumbs?.optJSONObject(thumbs.length() - 1)?.optString("url")?.takeIf { it.isNotBlank() }

        return Song(
            id = videoId,
            title = title,
            artist = artist,
            album = album,
            artworkUrl = art,
            durationText = durationText,
            durationMs = parseDurationMs(durationText),
            videoId = videoId
        )
    }

    private fun parseNextQueue(root: JSONObject, excludeVideoId: String): List<Song> {
        val found = ArrayList<Song>()
        collectPlaylistPanelRenderers(root, excludeVideoId, found)
        return found
    }

    private fun collectPlaylistPanelRenderers(node: Any?, excludeId: String, out: MutableList<Song>) {
        when (node) {
            is JSONObject -> {
                val r = node.optJSONObject("playlistPanelVideoRenderer")
                if (r != null) {
                    val vid = r.optString("videoId", "")
                    if (vid.isNotBlank() && vid != excludeId) {
                        val title = readRunsText(r.optJSONObject("title"))
                        val byline = readRunsText(r.optJSONObject("shortBylineText"))
                        val artist = byline.substringBefore("•").trim().ifBlank { "YouTube Music" }
                        val durText = readRunsText(r.optJSONObject("lengthText"))
                        val thumbs = r.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                        val art = thumbs?.optJSONObject(thumbs.length() - 1)?.optString("url")
                        if (title.isNotBlank()) {
                            out.add(
                                Song(
                                    id = vid,
                                    title = title,
                                    artist = artist,
                                    artworkUrl = art,
                                    durationText = durText,
                                    durationMs = parseDurationMs(durText),
                                    videoId = vid
                                )
                            )
                        }
                    }
                    return
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    collectPlaylistPanelRenderers(node.opt(keys.next()), excludeId, out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectPlaylistPanelRenderers(node.opt(i), excludeId, out)
                }
            }
        }
    }

    private fun readRunsText(obj: JSONObject?): String {
        if (obj == null) return ""
        obj.optString("simpleText").takeIf { it.isNotBlank() }?.let { return it }
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim()
    }

    private fun parseDurationMs(text: String): Long {
        if (text.isBlank()) return 0L
        val parts = text.split(":").mapNotNull { it.trim().toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60L + parts[1]) * 1000L
            3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
            else -> 0L
        }
    }

    private fun extractVideoId(url: String): String? {
        val vIdx = url.indexOf("v=")
        if (vIdx >= 0) {
            return url.substring(vIdx + 2).substringBefore("&").takeIf { it.isNotBlank() }
        }
        return url.substringAfterLast("/").substringBefore("?").takeIf { it.length == 11 }
    }

    companion object {
        private const val TAG = "AlvaYTM"
        private const val WEB_REMIX_VERSION = "1.20250120.01.00"
        private const val STREAM_CACHE_TTL_MS = 30L * 60L * 1000L
        private const val IOS_USER_AGENT =
            "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"
        private const val WEB_USER_AGENT =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val DURATION_REGEX = Regex("""^\d{1,2}:\d{2}(?::\d{2})?$""")
    }
}
