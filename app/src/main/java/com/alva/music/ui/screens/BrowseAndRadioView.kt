package com.alva.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alva.music.data.model.HomeSection
import com.alva.music.data.model.Song
import com.alva.music.data.model.UserPlaylist
import com.alva.music.ui.components.ArtworkImage
import com.alva.music.ui.theme.AlvaTheme

@Composable
fun BrowseView(
    sections: List<HomeSection>,
    isLoading: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    favoritesIds: Set<String>,
    playlists: List<UserPlaylist>,
    bottomPadding: Dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.windowBackground),
        contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding + 32.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        item {
            Text(
                text = "New",
                color = colors.primaryText,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        if (isLoading && sections.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp)
                }
            }
        } else {
            val first = sections.firstOrNull()
            if (first != null && first.songs.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(first.songs.take(5), key = { it.id }) { song ->
                            Column(
                                modifier = Modifier
                                    .width(310.dp)
                                    .clickable { onPlaySong(song, first.songs) },
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "NEW RELEASE",
                                    color = colors.accent,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = song.title,
                                    color = colors.primaryText,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = song.artist,
                                    color = colors.secondaryText,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                ArtworkImage(
                                    url = song.highResArtworkUrl(720),
                                    cornerRadius = 10.dp,
                                    modifier = Modifier
                                        .width(310.dp)
                                        .height(176.dp)
                                        .shadow(10.dp, RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }
            }

            items(sections, key = { it.id }) { section ->
                AlbumShelf(
                    title = section.title,
                    subtitle = section.subtitle,
                    songs = section.songs,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                    favoritesIds = favoritesIds,
                    playlists = playlists,
                    onPlaySong = onPlaySong,
                    onTogglePlayPause = onTogglePlayPause,
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = onAddToPlaylist
                )
            }
        }
    }
}

private data class RadioStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val query: String,
    val colors: List<Color>,
    val icon: ImageVector
)

private val AlvaStations = listOf(
    RadioStation("hits", "Alva Hits", "The biggest songs right now", "top hits global 2026 official audio", listOf(Color(0xFFFA233B), Color(0xFFFF5E7E)), Icons.Rounded.LocalFireDepartment),
    RadioStation("chill", "Alva Chill", "Smooth & laid-back essentials", "chill vibes indie pop acoustic", listOf(Color(0xFF1A82F7), Color(0xFF2DC5E6)), Icons.Rounded.CloudQueue),
    RadioStation("lofi", "Focus & Lo-Fi", "Beats for coding & studying", "lofi hip hop chill beats", listOf(Color(0xFF5856D6), Color(0xFFA55EEA)), Icons.Rounded.Headphones),
    RadioStation("rnb", "Late Night R&B", "Velvet vocals after dark", "late night rnb soul songs", listOf(Color(0xFF8E2DE2), Color(0xFFE94057)), Icons.Rounded.NightsStay),
    RadioStation("hiphop", "Rap Life Radio", "Fresh drops & heavy hitters", "popular hip hop rap songs 2026", listOf(Color(0xFFFF6A00), Color(0xFFEE0979)), Icons.Rounded.Bolt),
    RadioStation("electronic", "Club & Dance", "High-energy electronic sets", "house electronic dance music hits", listOf(Color(0xFF00B4DB), Color(0xFF0083B0)), Icons.Rounded.GraphicEq)
)

@Composable
fun RadioView(
    loadingStationId: String?,
    bottomPadding: Dp,
    onPlayStation: (id: String, query: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.windowBackground)
            .padding(top = 18.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Text(
                text = "Radio",
                color = colors.primaryText,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp
            )
            Text(
                text = "Endless stations powered by YouTube Music.",
                color = colors.secondaryText,
                fontSize = 13.5.sp
            )
        }
        Spacer(Modifier.height(18.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 220.dp),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = bottomPadding + 32.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(AlvaStations, key = { it.id }) { station ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = station.colors.first().copy(alpha = 0.3f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(station.colors))
                        .clickable { onPlayStation(station.id, station.query) }
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = station.icon,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = station.title,
                                color = Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = station.subtitle,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (loadingStationId == station.id) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = "Play station",
                                tint = Color.White.copy(alpha = 0.95f),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
