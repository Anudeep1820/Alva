package com.alva.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alva.music.data.model.RepeatMode
import com.alva.music.data.model.RightPanelTab
import com.alva.music.data.model.SleepTimerOption
import com.alva.music.data.model.Song
import com.alva.music.ui.theme.AlvaTheme

/**
 * Iconic Apple Music macOS unified top transport bar (used on wide/tablet/landscape screens).
 */
@Composable
fun TopTransportBar(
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
    sleepTimer: SleepTimerOption,
    showRightPanel: Boolean,
    rightPanelTab: RightPanelTab,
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
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onToggleRightPanel: (RightPanelTab) -> Unit,
    onOpenFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    var showSleepMenu by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth().background(colors.transportBarBackground)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left playback controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffle) colors.accent else colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.FastRewind,
                        contentDescription = "Previous",
                        tint = colors.primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(38.dp)) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = colors.primaryText,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = "Next",
                        tint = colors.primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != RepeatMode.OFF) colors.accent else colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Center Apple Music LCD display
            TransportLcdDisplay(
                currentSong = currentSong,
                isFavorite = isFavorite,
                currentTimeSec = currentTimeSec,
                durationSec = durationSec,
                qualityLabel = qualityLabel,
                onSeek = onSeek,
                onToggleFavorite = onToggleFavorite,
                onOpenFullScreen = onOpenFullScreen,
                modifier = Modifier
                    .widthIn(min = 240.dp, max = 500.dp)
                    .weight(2.2f)
                    .height(44.dp)
            )

            Spacer(Modifier.weight(1f))

            // Right volume + drawer toggles
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onToggleMute, modifier = Modifier.size(28.dp)) {
                    val icon = when {
                        isMuted || volume <= 0.01f -> Icons.Rounded.VolumeOff
                        volume < 0.5f -> Icons.Rounded.VolumeDown
                        else -> Icons.Rounded.VolumeUp
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Volume",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Slider(
                    value = if (isMuted) 0f else volume,
                    onValueChange = onVolumeChange,
                    modifier = Modifier.width(80.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primaryText,
                        activeTrackColor = colors.secondaryText,
                        inactiveTrackColor = colors.subtleDivider
                    )
                )

                Box {
                    IconButton(onClick = { showSleepMenu = true }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Sleep Timer",
                            tint = if (sleepTimer != SleepTimerOption.Off) colors.accent else colors.secondaryText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showSleepMenu,
                        onDismissRequest = { showSleepMenu = false }
                    ) {
                        SleepTimerOption.presets.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        color = if (sleepTimer == option) colors.accent else colors.primaryText,
                                        fontWeight = if (sleepTimer == option) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onSetSleepTimer(option)
                                    showSleepMenu = false
                                }
                            )
                        }
                    }
                }

                PanelToggleButton(
                    icon = Icons.Rounded.FormatQuote,
                    contentDescription = "Lyrics",
                    active = showRightPanel && rightPanelTab == RightPanelTab.LYRICS,
                    onClick = { onToggleRightPanel(RightPanelTab.LYRICS) }
                )
                PanelToggleButton(
                    icon = Icons.Rounded.QueueMusic,
                    contentDescription = "Playing Next",
                    active = showRightPanel && rightPanelTab == RightPanelTab.QUEUE,
                    onClick = { onToggleRightPanel(RightPanelTab.QUEUE) }
                )
            }
        }
        HorizontalDivider(color = colors.subtleDivider, thickness = 0.75.dp)
    }
}

@Composable
private fun PanelToggleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = AlvaTheme.colors
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) colors.accentSoft else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) colors.accent else colors.secondaryText,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun TransportLcdDisplay(
    currentSong: Song?,
    isFavorite: Boolean,
    currentTimeSec: Double,
    durationSec: Double,
    qualityLabel: String,
    onSeek: (Double) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    var widthPx by remember { mutableFloatStateOf(1f) }
    val maxDur = durationSec.coerceAtLeast(1.0)
    val fraction = (currentTimeSec / maxDur).toFloat().coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(colors.lcdBackground)
            .border(0.75.dp, colors.subtleDivider, RoundedCornerShape(7.dp))
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
    ) {
        if (currentSong != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clickable(onClick = onOpenFullScreen)
                    .padding(bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkImage(
                    url = currentSong.highResArtworkUrl(160),
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .padding(start = 5.dp)
                        .size(34.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = currentSong.title,
                        color = colors.primaryText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            currentSong.artist.takeIf { it.isNotBlank() },
                            qualityLabel.takeIf { it.isNotBlank() }
                        ).joinToString("  •  "),
                        color = colors.secondaryText,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenFullScreen, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Full Screen Player",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) colors.accent else colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Slim bottom crimson scrubber bar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(6.dp)
                    .pointerInput(maxDur) {
                        detectTapGestures { offset ->
                            val pct = (offset.x / widthPx).coerceIn(0f, 1f)
                            onSeek(pct * maxDur)
                        }
                    }
                    .pointerInput(maxDur) {
                        detectHorizontalDragGestures { change, _ ->
                            val pct = (change.position.x / widthPx).coerceIn(0f, 1f)
                            onSeek(pct * maxDur)
                        }
                    },
                contentAlignment = Alignment.BottomStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(colors.primaryText.copy(alpha = 0.1f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(3.dp)
                        .background(colors.accent)
                )
            }
        } else {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = colors.accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ALVA",
                    color = colors.secondaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp
                )
            }
        }
    }
}

/**
 * Floating frosted macOS LCD mini-player capsule used on compact portrait phones.
 */
@Composable
fun CompactMiniPlayerBar(
    currentSong: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    isFavorite: Boolean,
    currentTimeSec: Double,
    durationSec: Double,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    val maxDur = durationSec.coerceAtLeast(1.0)
    val fraction = (currentTimeSec / maxDur).toFloat().coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color.Black.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(14.dp))
            .background(colors.lcdBackground.copy(alpha = 0.96f))
            .border(0.75.dp, colors.subtleDivider, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenFullScreen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 6.dp, top = 7.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                url = currentSong.highResArtworkUrl(160),
                cornerRadius = 8.dp,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentSong.title,
                    color = colors.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currentSong.artist,
                    color = colors.secondaryText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) colors.accent else colors.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(38.dp)) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = colors.primaryText,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = colors.primaryText,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        // Slim crimson progress track
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(2.5.dp)
                .background(colors.primaryText.copy(alpha = 0.08f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(fraction)
                .height(2.5.dp)
                .background(colors.accent)
        )
    }
}
