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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
fun HomeView(
    sections: List<HomeSection>,
    recentlyPlayed: List<Song>,
    isLoading: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    favoritesIds: Set<String>,
    playlists: List<UserPlaylist>,
    bottomPadding: Dp,
    onRefresh: () -> Unit,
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Home",
                    color = colors.primaryText,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = colors.secondaryText
                    )
                }
            }
        }

        if (isLoading && sections.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Loading your music…",
                        color = colors.secondaryText,
                        fontSize = 13.5.sp
                    )
                }
            }
        } else {
            val topSection = sections.firstOrNull()
            if (topSection != null && topSection.songs.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = topSection.title,
                            color = colors.primaryText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(topSection.songs.take(8), key = { it.id }) { song ->
                                TopPickCard(
                                    song = song,
                                    queue = topSection.songs,
                                    isCurrent = currentSong?.id == song.id,
                                    isPlaying = isPlaying,
                                    isFavorite = song.id in favoritesIds,
                                    playlists = playlists,
                                    onPlay = { onPlaySong(song, topSection.songs) },
                                    onPlayNext = { onPlayNext(song) },
                                    onAddToQueue = { onAddToQueue(song) },
                                    onToggleFavorite = { onToggleFavorite(song) },
                                    onAddToPlaylist = { pid -> onAddToPlaylist(song, pid) }
                                )
                            }
                        }
                    }
                }
            }

            if (recentlyPlayed.isNotEmpty()) {
                item {
                    AlbumShelf(
                        title = "Recently Played",
                        subtitle = "",
                        songs = recentlyPlayed.take(12),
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

            items(sections.drop(1), key = { it.id }) { section ->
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

@Composable
fun TopPickCard(
    song: Song,
    queue: List<Song>,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playlists: List<UserPlaylist>,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (String) -> Unit
) {
    val colors = AlvaTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .width(236.dp)
            .clickable(onClick = onPlay),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = song.album.ifBlank { "FEATURED TRACK" }.uppercase(),
            color = colors.secondaryText,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .size(236.dp)
                .shadow(10.dp, RoundedCornerShape(10.dp), ambientColor = Color.Black.copy(alpha = 0.25f))
                .clip(RoundedCornerShape(10.dp))
        ) {
            ArtworkImage(
                url = song.highResArtworkUrl(640),
                cornerRadius = 10.dp,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.22f),
                                Color.Black.copy(alpha = 0.84f)
                            )
                        )
                    )
            )
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "More",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                SongOverflowMenu(
                    expanded = menuExpanded,
                    isFavorite = isFavorite,
                    playlists = playlists,
                    onDismiss = { menuExpanded = false },
                    onPlay = onPlay,
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = onAddToPlaylist
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) colors.accent else Color.White.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AlbumShelf(
    title: String,
    subtitle: String,
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    favoritesIds: Set<String>,
    playlists: List<UserPlaylist>,
    cardSize: Dp = 162.dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit
) {
    val colors = AlvaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Text(
                text = title,
                color = colors.primaryText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = colors.secondaryText,
                    fontSize = 13.sp
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(songs, key = { it.id }) { song ->
                SquareTrackCard(
                    song = song,
                    cardSize = cardSize,
                    isCurrent = currentSong?.id == song.id,
                    isPlaying = isPlaying,
                    isFavorite = song.id in favoritesIds,
                    playlists = playlists,
                    onPlay = {
                        if (currentSong?.id == song.id) onTogglePlayPause()
                        else onPlaySong(song, songs)
                    },
                    onPlayNext = { onPlayNext(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onAddToPlaylist = { pid -> onAddToPlaylist(song, pid) }
                )
            }
        }
    }
}

@Composable
fun SquareTrackCard(
    song: Song,
    cardSize: Dp = 162.dp,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playlists: List<UserPlaylist>,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (String) -> Unit
) {
    val colors = AlvaTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .width(cardSize)
            .clickable(onClick = onPlay),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(cardSize)
                .shadow(6.dp, RoundedCornerShape(8.dp), ambientColor = Color.Black.copy(alpha = 0.2f))
                .clip(RoundedCornerShape(8.dp))
        ) {
            ArtworkImage(
                url = song.highResArtworkUrl(512),
                cornerRadius = 8.dp,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "More",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                SongOverflowMenu(
                    expanded = menuExpanded,
                    isFavorite = isFavorite,
                    playlists = playlists,
                    onDismiss = { menuExpanded = false },
                    onPlay = onPlay,
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = onAddToPlaylist
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = song.title,
                color = if (isCurrent) colors.accent else colors.primaryText,
                fontSize = 13.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                color = colors.secondaryText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SongOverflowMenu(
    expanded: Boolean,
    isFavorite: Boolean,
    playlists: List<UserPlaylist>,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    val colors = AlvaTheme.colors
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Play") }, onClick = { onDismiss(); onPlay() })
        DropdownMenuItem(text = { Text("Play Next") }, onClick = { onDismiss(); onPlayNext() })
        DropdownMenuItem(text = { Text("Add to Queue") }, onClick = { onDismiss(); onAddToQueue() })
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(if (isFavorite) "Remove from Favorites" else "Favorite") },
            onClick = { onDismiss(); onToggleFavorite() }
        )
        if (playlists.isNotEmpty()) {
            HorizontalDivider()
            playlists.forEach { playlist ->
                DropdownMenuItem(
                    text = { Text("Add to ${playlist.name}") },
                    onClick = { onDismiss(); onAddToPlaylist(playlist.id) }
                )
            }
        }
        if (onRemoveFromPlaylist != null) {
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Remove from Playlist", color = colors.accent) },
                onClick = { onDismiss(); onRemoveFromPlaylist() }
            )
        }
    }
}
