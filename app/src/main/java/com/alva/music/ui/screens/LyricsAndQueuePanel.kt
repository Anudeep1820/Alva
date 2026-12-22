package com.alva.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alva.music.data.model.RightPanelTab
import com.alva.music.data.model.Song
import com.alva.music.data.model.SongLyrics
import com.alva.music.ui.components.ArtworkImage
import com.alva.music.ui.theme.AlvaTheme

@Composable
fun LyricsAndQueuePanel(
    tab: RightPanelTab,
    currentSong: Song?,
    lyrics: SongLyrics?,
    isLoadingLyrics: Boolean,
    activeLyricIndex: Int,
    queue: List<Song>,
    currentIndex: Int,
    onSelectTab: (RightPanelTab) -> Unit,
    onSeekToSec: (Double) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    Row(
        modifier = modifier
            .width(310.dp)
            .fillMaxHeight()
            .background(colors.sidebarBackground)
    ) {
        VerticalDivider(color = colors.subtleDivider, thickness = 0.75.dp)
        Column(modifier = Modifier.fillMaxSize()) {
            // Segmented picker matching macOS Apple Music right drawer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.primaryText.copy(alpha = 0.08f))
                    .padding(3.dp)
            ) {
                RightPanelTab.entries.forEach { item ->
                    val selected = tab == item
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) colors.windowBackground else Color.Transparent)
                            .clickable { onSelectTab(item) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.label,
                            color = if (selected) colors.primaryText else colors.secondaryText,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.subtleDivider, thickness = 0.75.dp)

            if (tab == RightPanelTab.LYRICS) {
                LyricsDrawerBody(
                    currentSong = currentSong,
                    lyrics = lyrics,
                    isLoading = isLoadingLyrics,
                    activeIndex = activeLyricIndex,
                    onSeekToSec = onSeekToSec
                )
            } else {
                QueueDrawerBody(
                    queue = queue,
                    currentIndex = currentIndex,
                    onJumpToIndex = onJumpToQueueIndex,
                    onRemoveAt = onRemoveFromQueue
                )
            }
        }
    }
}

@Composable
private fun LyricsDrawerBody(
    currentSong: Song?,
    lyrics: SongLyrics?,
    isLoading: Boolean,
    activeIndex: Int,
    onSeekToSec: (Double) -> Unit
) {
    val colors = AlvaTheme.colors
    when {
        currentSong == null -> PanelEmptyState(
            icon = Icons.Rounded.FormatQuote,
            title = "No Song Playing",
            subtitle = "Play a song to see live time-synced lyrics."
        )
        isLoading -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(10.dp))
            Text("Finding lyrics…", color = colors.secondaryText, fontSize = 13.sp)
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
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(lyrics.syncedLines, key = { idx, l -> "${l.id}-$idx" }) { idx, line ->
                    val isActive = idx == activeIndex
                    val isPast = activeIndex >= 0 && idx < activeIndex
                    Text(
                        text = line.text,
                        color = when {
                            isActive -> colors.primaryText
                            isPast -> colors.secondaryText.copy(alpha = 0.36f)
                            else -> colors.secondaryText.copy(alpha = 0.58f)
                        },
                        fontSize = if (isActive) 21.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = if (isActive) 27.sp else 24.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSeekToSec(line.timeMs / 1000.0) }
                            .padding(vertical = 2.dp)
                    )
                }
                item {
                    Text(
                        text = "Lyrics provided by ${lyrics.sourceLabel}",
                        color = colors.secondaryText.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
                    )
                }
            }
        }
        lyrics != null && lyrics.plainLyrics.isNotBlank() -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = lyrics.plainLyrics,
                    color = colors.primaryText.copy(alpha = 0.9f),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 25.sp
                )
                Text(
                    text = "Lyrics provided by ${lyrics.sourceLabel}",
                    color = colors.secondaryText.copy(alpha = 0.6f),
                    fontSize = 11.sp
                )
            }
        }
        else -> PanelEmptyState(
            icon = Icons.Rounded.FormatQuote,
            title = "Lyrics Not Available",
            subtitle = "No synced lyrics were found for this track."
        )
    }
}

@Composable
private fun QueueDrawerBody(
    queue: List<Song>,
    currentIndex: Int,
    onJumpToIndex: (Int) -> Unit,
    onRemoveAt: (Int) -> Unit
) {
    val colors = AlvaTheme.colors
    val upcoming = queue.mapIndexedNotNull { idx, s -> if (idx > currentIndex) idx to s else null }

    if (upcoming.isEmpty()) {
        PanelEmptyState(
            icon = Icons.Rounded.QueueMusic,
            title = "Playing Next is Empty",
            subtitle = "Start playing a song and Alva will queue matching tracks automatically."
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(vertical = 10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Text(
                    text = "Playing Next",
                    color = colors.secondaryText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            itemsIndexed(upcoming, key = { i, pair -> "${pair.second.id}-${pair.first}-$i" }) { _, (offset, song) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToIndex(offset) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(
                        url = song.highResArtworkUrl(120),
                        cornerRadius = 5.dp,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            color = colors.primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song.artist,
                            color = colors.secondaryText,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onRemoveAt(offset) }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.RemoveCircleOutline,
                            contentDescription = "Remove",
                            tint = colors.secondaryText.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val colors = AlvaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.secondaryText.copy(alpha = 0.55f),
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            color = colors.secondaryText,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}
