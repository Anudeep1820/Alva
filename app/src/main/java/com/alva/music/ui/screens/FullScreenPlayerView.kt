package com.alva.music.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alva.music.data.model.RepeatMode
import com.alva.music.data.model.RightPanelTab
import com.alva.music.data.model.SleepTimerOption
import com.alva.music.data.model.Song
import com.alva.music.data.model.SongLyrics
import com.alva.music.data.model.formatTimeSeconds
import com.alva.music.ui.components.ArtworkImage
import com.alva.music.ui.theme.AlvaAccent
import com.alva.music.ui.theme.liquidGlass

@Composable
fun FullScreenPlayerView(
    currentSong: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    isFavorite: Boolean,
    currentTimeSec: Double,
    durationSec: Double,
    isShuffle: Boolean,
    repeatMode: RepeatMode,
    volume: Float,
    isMuted: Boolean,
    qualityLabel: String,
    sleepTimer: SleepTimerOption,
    lyrics: SongLyrics?,
    isLoadingLyrics: Boolean,
    activeLyricIndex: Int,
    queue: List<Song>,
    currentIndex: Int,
    onClose: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeek: (Double) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(RightPanelTab.LYRICS) }
    var showPhoneOverlayTab by remember { mutableStateOf(false) }
    var showSleepMenu by remember { mutableStateOf(false) }

    // Consume all background taps so clicks to the left/right of the poster NEVER leak through to songs behind!
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures { }
            }
    ) {
        // Blurred ambient artwork backdrop
        if (currentSong != null) {
            ArtworkImage(
                url = currentSong.highResArtworkUrl(640),
                cornerRadius = 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.25f)
                    .blur(72.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.50f))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF28121A), Color.Black)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top bar matching macOS FullScreenPlayerView
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = CircleShape,
                            fallbackColor = Color.White.copy(alpha = 0.14f),
                            darkOverlay = true
                        )
                        .clickable(onClick = onClose)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = "Exit Full Screen",
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Exit Full Screen",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.weight(1f))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                fallbackColor = if (sleepTimer != SleepTimerOption.Off) AlvaAccent.copy(alpha = 0.7f)
                                else Color.White.copy(alpha = 0.14f),
                                darkOverlay = true
                            )
                            .clickable { showSleepMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Sleep Timer",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    PillTabButton(
                        icon = Icons.Rounded.FormatQuote,
                        active = activeTab == RightPanelTab.LYRICS && showPhoneOverlayTab,
                        onClick = {
                            if (activeTab == RightPanelTab.LYRICS && showPhoneOverlayTab) {
                                showPhoneOverlayTab = false
                            } else {
                                activeTab = RightPanelTab.LYRICS
                                showPhoneOverlayTab = true
                            }
                        }
                    )
                    PillTabButton(
                        icon = Icons.Rounded.QueueMusic,
                        active = activeTab == RightPanelTab.QUEUE && showPhoneOverlayTab,
                        onClick = {
                            if (activeTab == RightPanelTab.QUEUE && showPhoneOverlayTab) {
                                showPhoneOverlayTab = false
                            } else {
                                activeTab = RightPanelTab.QUEUE
                                showPhoneOverlayTab = true
                            }
                        }
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                val isWide = maxWidth >= 700.dp
                if (isWide) {
                    // Exact macOS 2-column stage
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerControlsColumn(
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            isLoading = isLoading,
                            isFavorite = isFavorite,
                            currentTimeSec = currentTimeSec,
                            durationSec = durationSec,
                            isShuffle = isShuffle,
                            repeatMode = repeatMode,
                            volume = volume,
                            isMuted = isMuted,
                            qualityLabel = qualityLabel,
                            onToggleShuffle = onToggleShuffle,
                            onPrevious = onPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onCycleRepeat = onCycleRepeat,
                            onSeek = onSeek,
                            onVolumeChange = onVolumeChange,
                            onToggleMute = onToggleMute,
                            onToggleFavorite = onToggleFavorite,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        Box(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
                            if (activeTab == RightPanelTab.LYRICS) {
                                FullScreenLyricsView(
                                    lyrics = lyrics,
                                    isLoading = isLoadingLyrics,
                                    activeIndex = activeLyricIndex,
                                    onSeekToSec = onSeek
                                )
                            } else {
                                FullScreenQueueView(
                                    queue = queue,
                                    currentIndex = currentIndex,
                                    onJumpToIndex = onJumpToQueueIndex
                                )
                            }
                        }
                    }
                } else {
                    // Phone stage: Artwork + Controls, or toggled Synced Lyrics / Queue
                    if (showPhoneOverlayTab) {
                        if (activeTab == RightPanelTab.LYRICS) {
                            FullScreenLyricsView(
                                lyrics = lyrics,
                                isLoading = isLoadingLyrics,
                                activeIndex = activeLyricIndex,
                                onSeekToSec = onSeek
                            )
                        } else {
                            FullScreenQueueView(
                                queue = queue,
                                currentIndex = currentIndex,
                                onJumpToIndex = onJumpToQueueIndex
                            )
                        }
                    } else {
                        PlayerControlsColumn(
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            isLoading = isLoading,
                            isFavorite = isFavorite,
                            currentTimeSec = currentTimeSec,
                            durationSec = durationSec,
                            isShuffle = isShuffle,
                            repeatMode = repeatMode,
                            volume = volume,
                            isMuted = isMuted,
                            qualityLabel = qualityLabel,
                            onToggleShuffle = onToggleShuffle,
                            onPrevious = onPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onCycleRepeat = onCycleRepeat,
                            onSeek = onSeek,
                            onVolumeChange = onVolumeChange,
                            onToggleMute = onToggleMute,
                            onToggleFavorite = onToggleFavorite,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // In-tree Sleep Timer modal card (avoids PopupWindow crash/exit on Android 15/16 & ColorOS)
        if (showSleepMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { showSleepMenu = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .fillMaxWidth(0.84f)
                        .liquidGlass(
                            shape = RoundedCornerShape(20.dp),
                            fallbackColor = Color(0xFF242428),
                            darkOverlay = true
                        )
                        .clickable(enabled = false) {}
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "Sleep Timer",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    SleepTimerOption.presets.forEach { option ->
                        val selected = sleepTimer == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetSleepTimer(option)
                                    showSleepMenu = false
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option.label,
                                color = if (selected) AlvaAccent else Color.White.copy(alpha = 0.92f),
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AlvaAccent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillTabButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .liquidGlass(
                shape = CircleShape,
                fallbackColor = if (active) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
                darkOverlay = true
            )
            .background(if (active) Color.White.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun PlayerControlsColumn(
    currentSong: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    isFavorite: Boolean,
    currentTimeSec: Double,
    durationSec: Double,
    isShuffle: Boolean,
    repeatMode: RepeatMode,
    volume: Float,
    isMuted: Boolean,
    qualityLabel: String,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeek: (Double) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "artScale"
    )
    val maxDur = durationSec.coerceAtLeast(1.0)
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "posterDragX"
    )

    Column(
        modifier = modifier.padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ArtworkImage(
            url = currentSong?.highResArtworkUrl(720),
            cornerRadius = 16.dp,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(0.86f)
                .aspectRatio(1f)
                .graphicsLayer {
                    translationX = animatedOffsetX
                }
                .scale(artScale)
                .shadow(28.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.6f))
                .pointerInput(currentSong?.id) {
                    detectTapGestures(
                        onTap = { onTogglePlayPause() }
                    )
                }
                .pointerInput(currentSong?.id) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragOffsetX = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetX = (dragOffsetX + dragAmount).coerceIn(-220f, 220f)
                        },
                        onDragCancel = { dragOffsetX = 0f },
                        onDragEnd = {
                            when {
                                dragOffsetX < -90f -> onNext()
                                dragOffsetX > 90f -> onPrevious()
                            }
                            dragOffsetX = 0f
                        }
                    )
                }
        )

        Spacer(Modifier.height(26.dp))

        Row(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentSong?.title ?: "Nothing Playing",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        currentSong?.artist?.takeIf { it.isNotBlank() },
                        qualityLabel.takeIf { it.isNotBlank() && currentSong != null }
                    ).joinToString("  •  "),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (currentSong != null) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) AlvaAccent else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Progress scrubber
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
        ) {
            Slider(
                value = (currentTimeSec / maxDur).toFloat().coerceIn(0f, 1f),
                onValueChange = { onSeek(it * maxDur) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                )
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = formatTimeSeconds(currentTimeSec),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.5.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "-${formatTimeSeconds((maxDur - currentTimeSec).coerceAtLeast(0.0))}",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.5.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Transport buttons
        Row(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffle) AlvaAccent else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable(onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            IconButton(onClick = onCycleRepeat) {
                Icon(
                    imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (repeatMode != RepeatMode.OFF) AlvaAccent else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Volume bar
        Row(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onToggleMute, modifier = Modifier.size(28.dp)) {
                val icon = when {
                    isMuted || volume <= 0.01f -> Icons.Rounded.VolumeOff
                    volume < 0.5f -> Icons.Rounded.VolumeDown
                    else -> Icons.Rounded.VolumeUp
                }
                Icon(
                    imageVector = icon,
                    contentDescription = "Mute",
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Slider(
                value = if (isMuted) 0f else volume,
                onValueChange = onVolumeChange,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White.copy(alpha = 0.85f),
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
            Icon(
                imageVector = Icons.Rounded.VolumeUp,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FullScreenLyricsView(
    lyrics: SongLyrics?,
    isLoading: Boolean,
    activeIndex: Int,
    onSeekToSec: (Double) -> Unit
) {
    when {
        isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
        }
        lyrics != null && lyrics.hasSynced -> {
            val listState = rememberLazyListState()
            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                }
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(lyrics.syncedLines, key = { idx, l -> "${l.id}-$idx" }) { idx, line ->
                    val isActive = idx == activeIndex
                    val isPast = activeIndex >= 0 && idx < activeIndex
                    Text(
                        text = line.text,
                        color = when {
                            isActive -> Color.White
                            isPast -> Color.White.copy(alpha = 0.34f)
                            else -> Color.White.copy(alpha = 0.52f)
                        },
                        fontSize = if (isActive) 28.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = if (isActive) 34.sp else 30.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSeekToSec(line.timeMs / 1000.0) }
                    )
                }
                item {
                    Text(
                        text = "Lyrics provided by ${lyrics.sourceLabel}",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 48.dp)
                    )
                }
            }
        }
        lyrics != null && lyrics.plainLyrics.isNotBlank() -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = lyrics.plainLyrics,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 32.sp
                )
                Text(
                    text = "Lyrics provided by ${lyrics.sourceLabel}",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 12.sp
                )
            }
        }
        else -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Lyrics Not Available",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun FullScreenQueueView(
    queue: List<Song>,
    currentIndex: Int,
    onJumpToIndex: (Int) -> Unit
) {
    val upcoming = queue.mapIndexedNotNull { idx, s -> if (idx > currentIndex) idx to s else null }
    LazyColumn(
        contentPadding = PaddingValues(vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Playing Next",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        if (upcoming.isEmpty()) {
            item {
                Text(
                    text = "No upcoming tracks queued.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 14.sp
                )
            }
        } else {
            itemsIndexed(upcoming, key = { i, pair -> "${pair.second.id}-${pair.first}-$i" }) { _, (offset, song) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onJumpToIndex(offset) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(
                        url = song.highResArtworkUrl(140),
                        cornerRadius = 7.dp,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song.artist,
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = song.formattedDuration,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
