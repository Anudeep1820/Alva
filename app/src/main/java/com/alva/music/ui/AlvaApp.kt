package com.alva.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alva.music.AlvaApplication
import com.alva.music.data.model.HomeSection
import com.alva.music.data.model.NavigationItem
import com.alva.music.data.model.RightPanelTab
import com.alva.music.data.model.Song
import com.alva.music.data.update.AppUpdateChecker
import com.alva.music.data.update.AppUpdateInfo
import com.alva.music.data.update.InAppUpdateState
import com.alva.music.data.update.InAppUpdater
import com.alva.music.data.update.UpdateCheckResult
import com.alva.music.playback.AlvaHiddenWebHost
import com.alva.music.ui.components.CompactMiniPlayerBar
import com.alva.music.ui.components.SidebarView
import com.alva.music.ui.components.TopTransportBar
import com.alva.music.ui.screens.BrowseView
import com.alva.music.ui.screens.FullScreenPlayerView
import com.alva.music.ui.screens.HomeView
import com.alva.music.ui.screens.LibraryAlbumsView
import com.alva.music.ui.screens.LibrarySongsView
import com.alva.music.ui.screens.LyricsAndQueuePanel
import com.alva.music.ui.screens.RadioView
import com.alva.music.ui.screens.SearchView
import com.alva.music.ui.screens.SettingsView
import com.alva.music.ui.theme.AlvaTheme
import com.alva.music.ui.theme.LocalLiquidGlass
import com.alva.music.ui.theme.liquidGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AlvaApp(app: AlvaApplication) {
    val player = app.playerController
    val library = app.libraryStore
    val settings = app.settingsStore
    val enhancer = app.audioEnhancer
    val ytm = app.youtubeClient
    val scope = rememberCoroutineScope()

    val liquidGlassConfig by settings.liquidGlass.collectAsState()
    val soundProfile by settings.soundProfile.collectAsState()

    val currentSong by player.currentSong.collectAsState()
    val queue by player.queue.collectAsState()
    val currentIndex by player.currentIndex.collectAsState()
    val isPlaying by player.isPlaying.collectAsState()
    val isLoading by player.isLoading.collectAsState()
    val currentTimeSec by player.currentTimeSec.collectAsState()
    val durationSec by player.durationSec.collectAsState()
    val isShuffle by player.isShuffle.collectAsState()
    val repeatMode by player.repeatMode.collectAsState()
    val volume by player.volume.collectAsState()
    val isMuted by player.isMuted.collectAsState()
    val lyrics by player.currentLyrics.collectAsState()
    val isLoadingLyrics by player.isLoadingLyrics.collectAsState()
    val activeLyricIndex by player.activeLyricIndex.collectAsState()
    val sleepTimer by player.sleepTimer.collectAsState()
    val qualityLabel by player.qualityLabel.collectAsState()

    val favorites by library.favorites.collectAsState()
    val recentlyPlayed by library.recentlyPlayed.collectAsState()
    val playlists by library.playlists.collectAsState()
    val favoritesIds = remember(favorites) { favorites.map { it.id }.toSet() }

    var selection by remember { mutableStateOf<NavigationItem>(NavigationItem.Home) }
    var searchText by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Song>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    var homeSections by remember { mutableStateOf<List<HomeSection>>(emptyList()) }
    var isLoadingHome by remember { mutableStateOf(false) }
    var browseSections by remember { mutableStateOf<List<HomeSection>>(emptyList()) }
    var isLoadingBrowse by remember { mutableStateOf(false) }
    var loadingStationId by remember { mutableStateOf<String?>(null) }

    var showRightPanel by remember { mutableStateOf(false) }
    var rightPanelTab by remember { mutableStateOf(RightPanelTab.LYRICS) }
    var showFullScreenPlayer by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var inAppUpdateState by remember { mutableStateOf<InAppUpdateState>(InAppUpdateState.Idle) }
    var updateDownloadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val installedVersion = remember { AppUpdateChecker.getInstalledVersion(context) }

    fun loadHome(force: Boolean) {
        scope.launch {
            isLoadingHome = true
            homeSections = ytm.getHomeFeed(force)
            isLoadingHome = false
        }
    }

    fun loadBrowse(force: Boolean) {
        scope.launch {
            isLoadingBrowse = true
            browseSections = ytm.getBrowseFeed(force)
            isLoadingBrowse = false
        }
    }

    fun runSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            searchResults = emptyList()
            isSearching = false
            return
        }
        scope.launch {
            isSearching = true
            searchResults = ytm.searchSongs(trimmed).getOrDefault(emptyList())
            isSearching = false
        }
    }

    LaunchedEffect(Unit) {
        loadHome(false)
        loadBrowse(false)
        launch {
            when (val res = AppUpdateChecker.checkForUpdate(context, ytm.okHttpClient)) {
                is UpdateCheckResult.UpdateAvailable -> availableUpdate = res.info
                else -> Unit
            }
        }
    }

    LaunchedEffect(searchText) {
        val trimmed = searchText.trim()
        if (trimmed.isEmpty()) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(320L)
        runSearch(trimmed)
    }

    BackHandler(enabled = showFullScreenPlayer) {
        showFullScreenPlayer = false
    }

    val colors = AlvaTheme.colors

    val detailContent: @Composable (Dp) -> Unit = { bottomPad ->
        when (val nav = selection) {
            NavigationItem.Home -> HomeView(
                sections = homeSections,
                recentlyPlayed = recentlyPlayed,
                isLoading = isLoadingHome,
                currentSong = currentSong,
                isPlaying = isPlaying,
                favoritesIds = favoritesIds,
                playlists = playlists,
                bottomPadding = bottomPad,
                onRefresh = { loadHome(true) },
                onPlaySong = { song, q -> player.play(song, q) },
                onTogglePlayPause = { player.togglePlayPause() },
                onPlayNext = { player.playNext(it) },
                onAddToQueue = { player.addToQueue(it) },
                onToggleFavorite = { library.toggleFavorite(it) },
                onAddToPlaylist = { song, pid -> library.addSong(song, pid) }
            )
            NavigationItem.Browse -> BrowseView(
                sections = browseSections,
                isLoading = isLoadingBrowse,
                currentSong = currentSong,
                isPlaying = isPlaying,
                favoritesIds = favoritesIds,
                playlists = playlists,
                bottomPadding = bottomPad,
                onPlaySong = { song, q -> player.play(song, q) },
                onTogglePlayPause = { player.togglePlayPause() },
                onPlayNext = { player.playNext(it) },
                onAddToQueue = { player.addToQueue(it) },
                onToggleFavorite = { library.toggleFavorite(it) },
                onAddToPlaylist = { song, pid -> library.addSong(song, pid) }
            )
            NavigationItem.Radio -> RadioView(
                loadingStationId = loadingStationId,
                bottomPadding = bottomPad,
                onPlayStation = { id, query ->
                    loadingStationId = id
                    scope.launch {
                        val songs = ytm.getRadioStation(query)
                        if (songs.isNotEmpty()) {
                            val shuffled = songs.shuffled()
                            player.play(shuffled.first(), shuffled)
                        }
                        loadingStationId = null
                    }
                }
            )
            NavigationItem.Search -> SearchView(
                query = searchText,
                results = searchResults,
                isSearching = isSearching,
                currentSong = currentSong,
                isPlaying = isPlaying,
                favoritesIds = favoritesIds,
                playlists = playlists,
                bottomPadding = bottomPad,
                onQueryChange = { searchText = it },
                onSearch = { runSearch(it) },
                onPlaySong = { song, q -> player.play(song, q) },
                onPlayNext = { player.playNext(it) },
                onAddToQueue = { player.addToQueue(it) },
                onToggleFavorite = { library.toggleFavorite(it) },
                onAddToPlaylist = { song, pid -> library.addSong(song, pid) }
            )
            NavigationItem.RecentlyAdded -> LibrarySongsView(
                title = "Recently Added",
                subtitle = "Songs you played recently",
                songs = recentlyPlayed,
                currentSong = currentSong,
                isPlaying = isPlaying,
                favoritesIds = favoritesIds,
                playlists = playlists,
                bottomPadding = bottomPad,
                onPlaySong = { song, q -> player.play(song, q) },
                onPlayAll = { list -> if (list.isNotEmpty()) player.play(list.first(), list) },
                onShuffleAll = { list ->
                    val s = list.shuffled()
                    if (s.isNotEmpty()) player.play(s.first(), s)
                },
                onPlayNext = { player.playNext(it) },
                onAddToQueue = { player.addToQueue(it) },
                onToggleFavorite = { library.toggleFavorite(it) },
                onAddToPlaylist = { song, pid -> library.addSong(song, pid) }
            )
            NavigationItem.Favorites -> LibrarySongsView(
                title = "Favorite Songs",
                subtitle = "Your starred collection",
                songs = favorites,
                currentSong = currentSong,
                isPlaying = isPlaying,
                favoritesIds = favoritesIds,
                playlists = playlists,
                bottomPadding = bottomPad,
                onPlaySong = { song, q -> player.play(song, q) },
                onPlayAll = { list -> if (list.isNotEmpty()) player.play(list.first(), list) },
                onShuffleAll = { list ->
                    val s = list.shuffled()
                    if (s.isNotEmpty()) player.play(s.first(), s)
                },
                onPlayNext = { player.playNext(it) },
                onAddToQueue = { player.addToQueue(it) },
                onToggleFavorite = { library.toggleFavorite(it) },
                onAddToPlaylist = { song, pid -> library.addSong(song, pid) }
            )
            NavigationItem.Songs -> LibrarySongsView(
                title = "Songs",
                subtitle = "All tracks saved & recently played",
                songs = library.allSavedSongs(),
                currentSong = currentSong,
                isPlaying = isPlaying,
                favoritesIds = favoritesIds,
                playlists = playlists,
                bottomPadding = bottomPad,
                onPlaySong = { song, q -> player.play(song, q) },
                onPlayAll = { list -> if (list.isNotEmpty()) player.play(list.first(), list) },
                onShuffleAll = { list ->
                    val s = list.shuffled()
                    if (s.isNotEmpty()) player.play(s.first(), s)
                },
                onPlayNext = { player.playNext(it) },
                onAddToQueue = { player.addToQueue(it) },
                onToggleFavorite = { library.toggleFavorite(it) },
                onAddToPlaylist = { song, pid -> library.addSong(song, pid) }
            )
            NavigationItem.Albums -> LibraryAlbumsView(
                songs = library.allSavedSongs(),
                currentSong = currentSong,
                isPlaying = isPlaying,
                favoritesIds = favoritesIds,
                playlists = playlists,
                bottomPadding = bottomPad,
                onPlaySong = { song, q -> player.play(song, q) },
                onPlayNext = { player.playNext(it) },
                onAddToQueue = { player.addToQueue(it) },
                onToggleFavorite = { library.toggleFavorite(it) },
                onAddToPlaylist = { song, pid -> library.addSong(song, pid) }
            )
            NavigationItem.Settings -> SettingsView(
                config = liquidGlassConfig,
                soundProfile = soundProfile,
                installedVersion = installedVersion,
                isCheckingUpdate = isCheckingUpdate,
                updateStatusMessage = updateStatusMessage,
                bottomPadding = bottomPad,
                onToggleEnabled = { settings.setEnabled(it) },
                onIntensityChange = { settings.setIntensity(it) },
                onBorderGlowChange = { settings.setBorderGlow(it) },
                onTintChange = { settings.setTint(it) },
                onSoundProfileChange = { profile ->
                    settings.setSoundProfile(profile)
                    enhancer.applyProfile(profile)
                },
                onOpenSystemDolby = {
                    com.alva.music.playback.AudioEnhancerController.openSystemDolbyPanel(context)
                },
                onResetDefaults = { settings.resetDefaults() },
                onCheckForUpdate = {
                    scope.launch {
                        isCheckingUpdate = true
                        updateStatusMessage = "Checking GitHub Releases…"
                        when (val res = AppUpdateChecker.checkForUpdate(context, ytm.okHttpClient)) {
                            is UpdateCheckResult.UpdateAvailable -> {
                                availableUpdate = res.info
                                updateStatusMessage = "Update available: v${res.info.latestVersion}"
                            }
                            is UpdateCheckResult.UpToDate -> {
                                updateStatusMessage = "You're up to date (v${res.currentVersion})"
                            }
                            is UpdateCheckResult.Error -> {
                                updateStatusMessage = "Could not check: ${res.message}"
                            }
                        }
                        isCheckingUpdate = false
                    }
                }
            )
            is NavigationItem.Playlist -> {
                val playlist = playlists.firstOrNull { it.id == nav.playlistId }
                if (playlist != null) {
                    LibrarySongsView(
                        title = playlist.name,
                        subtitle = "${playlist.songs.size} ${if (playlist.songs.size == 1) "song" else "songs"}",
                        songs = playlist.songs,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        favoritesIds = favoritesIds,
                        playlists = playlists,
                        playlistId = playlist.id,
                        bottomPadding = bottomPad,
                        onPlaySong = { song, q -> player.play(song, q) },
                        onPlayAll = { list -> if (list.isNotEmpty()) player.play(list.first(), list) },
                        onShuffleAll = { list ->
                            val s = list.shuffled()
                            if (s.isNotEmpty()) player.play(s.first(), s)
                        },
                        onPlayNext = { player.playNext(it) },
                        onAddToQueue = { player.addToQueue(it) },
                        onToggleFavorite = { library.toggleFavorite(it) },
                        onAddToPlaylist = { song, pid -> library.addSong(song, pid) },
                        onRemoveFromPlaylist = { song, pid -> library.removeSong(song, pid) }
                    )
                }
            }
        }
    }

    CompositionLocalProvider(LocalLiquidGlass provides liquidGlassConfig) {
    Box(modifier = Modifier.fillMaxSize().background(colors.windowBackground)) {
        // Keep the YouTube IFrame WebView mounted at minimal opacity so audio plays instantly
        // without HTTP 403 / PO-token blocks across all views (matching REFEL-macOS).
        AlvaHiddenWebHost(
            host = player.webPlayerHost,
            modifier = Modifier
                .width(240.dp)
                .height(135.dp)
                .alpha(0.01f)
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp
            if (isWide) {
                // Exact macOS NavigationSplitView 3-pane layout
                Row(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    SidebarView(
                        selection = selection,
                        searchText = searchText,
                        playlists = playlists,
                        onSelect = { selection = it },
                        onSearchTextChange = { searchText = it },
                        onSubmitSearch = { runSearch(searchText) },
                        onCreatePlaylist = { name ->
                            val created = library.createPlaylist(name)
                            selection = NavigationItem.Playlist(created.id)
                        },
                        onDeletePlaylist = { id ->
                            if (selection == NavigationItem.Playlist(id)) selection = NavigationItem.Home
                            library.deletePlaylist(id)
                        },
                        modifier = Modifier.width(232.dp)
                    )
                    VerticalDivider(color = colors.subtleDivider, thickness = 0.75.dp)

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        TopTransportBar(
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            isLoading = isLoading,
                            isFavorite = currentSong?.id in favoritesIds,
                            currentTimeSec = currentTimeSec,
                            durationSec = durationSec,
                            isShuffle = isShuffle,
                            repeatMode = repeatMode,
                            volume = volume,
                            isMuted = isMuted,
                            sleepTimer = sleepTimer,
                            showRightPanel = showRightPanel,
                            rightPanelTab = rightPanelTab,
                            qualityLabel = qualityLabel,
                            onToggleShuffle = { player.toggleShuffle() },
                            onPrevious = { player.previousTrack() },
                            onTogglePlayPause = { player.togglePlayPause() },
                            onNext = { player.nextTrack() },
                            onCycleRepeat = { player.cycleRepeatMode() },
                            onSeek = { player.seekTo(it) },
                            onVolumeChange = { player.setVolume(it) },
                            onToggleMute = { player.toggleMute() },
                            onToggleFavorite = { currentSong?.let { library.toggleFavorite(it) } },
                            onSetSleepTimer = { player.setSleepTimer(it) },
                            onToggleRightPanel = { tab ->
                                if (showRightPanel && rightPanelTab == tab) {
                                    showRightPanel = false
                                } else {
                                    rightPanelTab = tab
                                    showRightPanel = true
                                }
                            },
                            onOpenFullScreen = { showFullScreenPlayer = true }
                        )

                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                detailContent(0.dp)
                            }
                            AnimatedVisibility(
                                visible = showRightPanel,
                                enter = slideInHorizontally(initialOffsetX = { it }),
                                exit = slideOutHorizontally(targetOffsetX = { it })
                            ) {
                                LyricsAndQueuePanel(
                                    tab = rightPanelTab,
                                    currentSong = currentSong,
                                    lyrics = lyrics,
                                    isLoadingLyrics = isLoadingLyrics,
                                    activeLyricIndex = activeLyricIndex,
                                    queue = queue,
                                    currentIndex = currentIndex,
                                    onSelectTab = { rightPanelTab = it },
                                    onSeekToSec = { player.seekTo(it) },
                                    onJumpToQueueIndex = { player.jumpToQueueIndex(it) },
                                    onRemoveFromQueue = { player.removeFromQueue(it) }
                                )
                            }
                        }
                    }
                }
            } else {
                // Compact phone layout: frosted macOS sidebar drawer + compact top bar + floating LCD mini-player + bottom bar
                val drawerState = rememberDrawerState(DrawerValue.Closed)
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = colors.sidebarBackground,
                            modifier = Modifier.width(268.dp)
                        ) {
                            SidebarView(
                                selection = selection,
                                searchText = searchText,
                                playlists = playlists,
                                onSelect = {
                                    selection = it
                                    scope.launch { drawerState.close() }
                                },
                                onSearchTextChange = { searchText = it },
                                onSubmitSearch = {
                                    runSearch(searchText)
                                    scope.launch { drawerState.close() }
                                },
                                onCreatePlaylist = { name ->
                                    val created = library.createPlaylist(name)
                                    selection = NavigationItem.Playlist(created.id)
                                    scope.launch { drawerState.close() }
                                },
                                onDeletePlaylist = { id ->
                                    if (selection == NavigationItem.Playlist(id)) selection = NavigationItem.Home
                                    library.deletePlaylist(id)
                                }
                            )
                        }
                    }
                ) {
                    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Subtle macOS-style window header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.transportBarBackground)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Sidebar",
                                        tint = colors.accent
                                    )
                                }
                                Text(
                                    text = "Alva",
                                    color = colors.primaryText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { selection = NavigationItem.Search }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search",
                                        tint = colors.secondaryText
                                    )
                                }
                            }
                            HorizontalDivider(color = colors.subtleDivider, thickness = 0.75.dp)

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                detailContent(if (currentSong != null) 128.dp else 64.dp)
                            }
                        }

                        // Docked frosted mini LCD player + bottom nav bar
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            currentSong?.let { song ->
                                CompactMiniPlayerBar(
                                    currentSong = song,
                                    isPlaying = isPlaying,
                                    isLoading = isLoading,
                                    isFavorite = song.id in favoritesIds,
                                    currentTimeSec = currentTimeSec,
                                    durationSec = durationSec,
                                    onTogglePlayPause = { player.togglePlayPause() },
                                    onNext = { player.nextTrack() },
                                    onToggleFavorite = { library.toggleFavorite(song) },
                                    onOpenFullScreen = { showFullScreenPlayer = true }
                                )
                            }
                            CompactBottomBar(
                                selection = selection,
                                onSelect = { selection = it }
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen Player overlay
        AnimatedVisibility(
            visible = showFullScreenPlayer,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 })
        ) {
            FullScreenPlayerView(
                currentSong = currentSong,
                isPlaying = isPlaying,
                isLoading = isLoading,
                isFavorite = currentSong?.id in favoritesIds,
                currentTimeSec = currentTimeSec,
                durationSec = durationSec,
                isShuffle = isShuffle,
                repeatMode = repeatMode,
                volume = volume,
                isMuted = isMuted,
                qualityLabel = qualityLabel,
                sleepTimer = sleepTimer,
                lyrics = lyrics,
                isLoadingLyrics = isLoadingLyrics,
                activeLyricIndex = activeLyricIndex,
                queue = queue,
                currentIndex = currentIndex,
                onClose = { showFullScreenPlayer = false },
                onToggleShuffle = { player.toggleShuffle() },
                onPrevious = { player.previousTrack() },
                onTogglePlayPause = { player.togglePlayPause() },
                onNext = { player.nextTrack() },
                onCycleRepeat = { player.cycleRepeatMode() },
                onSeek = { player.seekTo(it) },
                onVolumeChange = { player.setVolume(it) },
                onToggleMute = { player.toggleMute() },
                onToggleFavorite = { currentSong?.let { library.toggleFavorite(it) } },
                onSetSleepTimer = { player.setSleepTimer(it) },
                onJumpToQueueIndex = { player.jumpToQueueIndex(it) }
            )
        }

        // Automatic In-App Update popup (downloads right inside Alva with live progress)
        availableUpdate?.let { update ->
            val currentUpdateState = inAppUpdateState
            val startDownload: () -> Unit = {
                updateDownloadJob?.cancel()
                inAppUpdateState = InAppUpdateState.Downloading(0L, -1L, 0f)
                updateDownloadJob = scope.launch {
                    val result = InAppUpdater.downloadApk(
                        context = context,
                        okHttpClient = ytm.okHttpClient,
                        url = update.downloadUrl,
                        onProgress = { progress -> inAppUpdateState = progress }
                    )
                    result.onSuccess { apkFile ->
                        inAppUpdateState = InAppUpdateState.ReadyToInstall(apkFile)
                        InAppUpdater.launchInstaller(context, apkFile)
                    }.onFailure { err ->
                        inAppUpdateState = InAppUpdateState.Failed(
                            err.localizedMessage ?: "Could not download update."
                        )
                    }
                }
            }

            AlertDialog(
                onDismissRequest = {
                    if (currentUpdateState !is InAppUpdateState.Downloading) {
                        availableUpdate = null
                        inAppUpdateState = InAppUpdateState.Idle
                    }
                },
                containerColor = colors.sidebarBackground,
                title = {
                    Text(
                        text = when (currentUpdateState) {
                            is InAppUpdateState.Downloading -> "Updating Alva…"
                            is InAppUpdateState.ReadyToInstall -> "Update Ready"
                            is InAppUpdateState.Failed -> "Update Failed"
                            InAppUpdateState.Idle -> "Update Available"
                        },
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${update.title}  (v${update.currentVersion} → v${update.latestVersion})",
                            color = colors.accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        when (currentUpdateState) {
                            is InAppUpdateState.Idle -> {
                                Text(
                                    text = update.releaseNotes.ifBlank { "A newer version of Alva is ready to download inside the app." },
                                    color = colors.secondaryText,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                            is InAppUpdateState.Downloading -> {
                                val mbRead = currentUpdateState.bytesRead / (1024f * 1024f)
                                val statusText = if (currentUpdateState.totalBytes > 0L) {
                                    val mbTotal = currentUpdateState.totalBytes / (1024f * 1024f)
                                    val pct = (currentUpdateState.progress * 100).toInt().coerceIn(0, 100)
                                    "$pct%  •  %.1f / %.1f MB".format(mbRead, mbTotal)
                                } else {
                                    "Downloading…  %.1f MB".format(mbRead)
                                }
                                Text(
                                    text = statusText,
                                    color = colors.primaryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                if (currentUpdateState.progress >= 0f) {
                                    androidx.compose.material3.LinearProgressIndicator(
                                        progress = { currentUpdateState.progress.coerceIn(0f, 1f) },
                                        color = colors.accent,
                                        trackColor = colors.subtleDivider,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    androidx.compose.material3.LinearProgressIndicator(
                                        color = colors.accent,
                                        trackColor = colors.subtleDivider,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            is InAppUpdateState.ReadyToInstall -> {
                                Text(
                                    text = "Download complete! Tap Install Update below to finish updating Alva, then open it to use v${update.latestVersion}.",
                                    color = colors.secondaryText,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                            is InAppUpdateState.Failed -> {
                                Text(
                                    text = currentUpdateState.message,
                                    color = colors.secondaryText,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    when (currentUpdateState) {
                        is InAppUpdateState.Idle -> {
                            TextButton(onClick = startDownload) {
                                Text(text = "Update Now", color = colors.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                        is InAppUpdateState.Downloading -> {
                            TextButton(
                                onClick = {
                                    updateDownloadJob?.cancel()
                                    inAppUpdateState = InAppUpdateState.Idle
                                }
                            ) {
                                Text(text = "Cancel", color = colors.secondaryText)
                            }
                        }
                        is InAppUpdateState.ReadyToInstall -> {
                            TextButton(
                                onClick = {
                                    InAppUpdater.launchInstaller(context, currentUpdateState.apkFile)
                                }
                            ) {
                                Text(text = "Install Update", color = colors.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                        is InAppUpdateState.Failed -> {
                            TextButton(onClick = startDownload) {
                                Text(text = "Retry", color = colors.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
                dismissButton = {
                    when (currentUpdateState) {
                        is InAppUpdateState.Idle,
                        is InAppUpdateState.ReadyToInstall -> {
                            TextButton(
                                onClick = {
                                    availableUpdate = null
                                    inAppUpdateState = InAppUpdateState.Idle
                                }
                            ) {
                                Text(text = "Later", color = colors.secondaryText)
                            }
                        }
                        is InAppUpdateState.Failed -> {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        val intent = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse(update.downloadUrl)
                                        )
                                        context.startActivity(intent)
                                    }
                                    availableUpdate = null
                                    inAppUpdateState = InAppUpdateState.Idle
                                }
                            ) {
                                Text(text = "Open Browser", color = colors.secondaryText)
                            }
                        }
                        is InAppUpdateState.Downloading -> Unit
                    }
                }
            )
        }
    }
    }
}

@Composable
private fun CompactBottomBar(
    selection: NavigationItem,
    onSelect: (NavigationItem) -> Unit
) {
    val colors = AlvaTheme.colors
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current

    data class TabSpec(val icon: ImageVector, val label: String, val target: NavigationItem)
    val tabs = remember {
        listOf(
            TabSpec(Icons.Rounded.Home, "Home", NavigationItem.Home),
            TabSpec(Icons.Rounded.GridView, "New", NavigationItem.Browse),
            TabSpec(Icons.Rounded.Radio, "Radio", NavigationItem.Radio),
            TabSpec(Icons.Rounded.LibraryMusic, "Library", NavigationItem.Favorites),
            TabSpec(Icons.Rounded.Search, "Search", NavigationItem.Search)
        )
    }

    val selectedIndex = when (selection) {
        NavigationItem.Home -> 0
        NavigationItem.Browse -> 1
        NavigationItem.Radio -> 2
        NavigationItem.Favorites,
        NavigationItem.RecentlyAdded,
        NavigationItem.Songs,
        NavigationItem.Albums,
        is NavigationItem.Playlist -> 3
        NavigationItem.Search -> 4
        NavigationItem.Settings -> -1
    }

    var rowWidthPx by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var isDragging by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var dragFingerX by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var lastHapticIndex by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(-1) }

    val tabWidthPx = if (rowWidthPx > 0f) rowWidthPx / tabs.size else 0f
    val activeDragIndex = if (isDragging && tabWidthPx > 0f) {
        (dragFingerX / tabWidthPx).toInt().coerceIn(0, tabs.lastIndex)
    } else {
        selectedIndex
    }

    val targetPillX = when {
        tabWidthPx <= 0f -> 0f
        isDragging -> (dragFingerX - tabWidthPx / 2f).coerceIn(0f, (rowWidthPx - tabWidthPx).coerceAtLeast(0f))
        selectedIndex >= 0 -> selectedIndex * tabWidthPx
        else -> 0f
    }

    val animatedPillX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetPillX,
        animationSpec = if (isDragging) {
            androidx.compose.animation.core.spring(
                dampingRatio = 0.85f,
                stiffness = androidx.compose.animation.core.Spring.StiffnessHigh
            )
        } else {
            androidx.compose.animation.core.spring(
                dampingRatio = 0.78f,
                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
            )
        },
        label = "pillX"
    )

    val pillScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isDragging) 1.08f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.72f,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "pillScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                shape = androidx.compose.ui.graphics.RectangleShape,
                fallbackColor = colors.transportBarBackground,
                borderWidth = 0.5.dp
            )
    ) {
        HorizontalDivider(color = colors.subtleDivider, thickness = 0.75.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .onSizeChanged { rowWidthPx = it.width.toFloat() }
                .pointerInput(tabs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFingerX = offset.x
                            if (rowWidthPx > 0f) {
                                val idx = (offset.x / (rowWidthPx / tabs.size)).toInt().coerceIn(0, tabs.lastIndex)
                                lastHapticIndex = idx
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFingerX = change.position.x.coerceIn(0f, rowWidthPx)
                            if (rowWidthPx > 0f) {
                                val idx = (dragFingerX / (rowWidthPx / tabs.size)).toInt().coerceIn(0, tabs.lastIndex)
                                if (idx != lastHapticIndex) {
                                    lastHapticIndex = idx
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                }
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            lastHapticIndex = -1
                        },
                        onDragEnd = {
                            if (rowWidthPx > 0f) {
                                val idx = (dragFingerX / (rowWidthPx / tabs.size)).toInt().coerceIn(0, tabs.lastIndex)
                                onSelect(tabs[idx].target)
                            }
                            isDragging = false
                            lastHapticIndex = -1
                        }
                    )
                }
        ) {
            // Sliding interactive Liquid Glass pill behind active / dragged tab
            if (tabWidthPx > 0f && (selectedIndex >= 0 || isDragging)) {
                val pillWidthDp = with(density) { (tabWidthPx - 8f).coerceAtLeast(36f).toDp() }
                Box(
                    modifier = Modifier
                        .offset {
                            androidx.compose.ui.unit.IntOffset((animatedPillX + 4f).toInt(), 0)
                        }
                        .width(pillWidthDp)
                        .height(48.dp)
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .liquidGlass(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                            fallbackColor = colors.accentSoft,
                            borderWidth = 1.dp
                        )
                        .background(colors.accent.copy(alpha = if (isDragging) 0.16f else 0.11f))
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, tab ->
                    BottomTabItem(
                        icon = tab.icon,
                        label = tab.label,
                        selected = idx == activeDragIndex,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onSelect(tab.target)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AlvaTheme.colors
    val tint by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) colors.accent else colors.secondaryText,
        label = "tabTint"
    )
    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
