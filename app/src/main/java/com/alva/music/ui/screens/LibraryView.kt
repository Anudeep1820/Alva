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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alva.music.data.model.Song
import com.alva.music.data.model.UserPlaylist
import com.alva.music.ui.components.ArtworkImage
import com.alva.music.ui.theme.AlvaTheme

@Composable
fun LibrarySongsView(
    title: String,
    subtitle: String,
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    favoritesIds: Set<String>,
    playlists: List<UserPlaylist>,
    playlistId: String? = null,
    bottomPadding: Dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onShuffleAll: (List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit,
    onRemoveFromPlaylist: ((Song, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.windowBackground),
        contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding + 32.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (playlistId != null && songs.isNotEmpty()) {
                    ArtworkImage(
                        url = songs.first().highResArtworkUrl(400),
                        cornerRadius = 10.dp,
                        modifier = Modifier
                            .size(116.dp)
                            .shadow(10.dp, RoundedCornerShape(10.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = colors.primaryText,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    )
                    Text(
                        text = subtitle.ifBlank { "${songs.size} ${if (songs.size == 1) "song" else "songs"}" },
                        color = colors.secondaryText,
                        fontSize = 13.5.sp
                    )
                    if (songs.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.accent)
                                    .clickable { onPlayAll(songs) }
                                    .padding(horizontal = 18.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Play",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.primaryText.copy(alpha = 0.08f))
                                    .clickable { onShuffleAll(songs) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Shuffle",
                                    color = colors.accent,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        if (songs.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colors.secondaryText.copy(alpha = 0.5f),
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "No songs here yet",
                        color = colors.primaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Star songs or add them from Search to build your library.",
                        color = colors.secondaryText,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            item {
                HorizontalDivider(
                    color = colors.subtleDivider,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                )
            }
            itemsIndexed(songs, key = { idx, s -> "${s.id}-$idx" }) { index, song ->
                SongTableRow(
                    index = index,
                    song = song,
                    isCurrent = currentSong?.id == song.id,
                    isPlaying = isPlaying,
                    isFavorite = song.id in favoritesIds,
                    playlists = playlists,
                    onPlay = { onPlaySong(song, songs) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onAddToPlaylist = { pid -> onAddToPlaylist(song, pid) },
                    onRemoveFromPlaylist = if (playlistId != null && onRemoveFromPlaylist != null) {
                        { onRemoveFromPlaylist(song, playlistId) }
                    } else null
                )
            }
        }
    }
}

@Composable
fun LibraryAlbumsView(
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    favoritesIds: Set<String>,
    playlists: List<UserPlaylist>,
    bottomPadding: Dp,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Song, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    val grouped = remember(songs) {
        songs.distinctBy { it.album.ifBlank { it.title } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.windowBackground)
            .padding(top = 18.dp)
    ) {
        Text(
            text = "Albums",
            color = colors.primaryText,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(Modifier.height(16.dp))
        if (grouped.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Album,
                    contentDescription = null,
                    tint = colors.secondaryText.copy(alpha = 0.5f),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "No albums yet",
                    color = colors.primaryText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Songs you play and favorite will appear here.",
                    color = colors.secondaryText,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = bottomPadding + 32.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(grouped, key = { it.id }) { song ->
                    SquareTrackCard(
                        song = song,
                        cardSize = 156.dp,
                        isCurrent = currentSong?.id == song.id,
                        isPlaying = isPlaying,
                        isFavorite = song.id in favoritesIds,
                        playlists = playlists,
                        onPlay = { onPlaySong(song, songs) },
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

@Composable
fun SongTableRow(
    index: Int,
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playlists: List<UserPlaylist>,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    val colors = AlvaTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val rowBg = when {
        isCurrent -> colors.accentSoft
        index % 2 == 1 -> colors.primaryText.copy(alpha = 0.024f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(rowBg)
            .clickable(onClick = onPlay)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(42.dp)) {
            ArtworkImage(
                url = song.highResArtworkUrl(160),
                cornerRadius = 6.dp,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = if (isCurrent) colors.accent else colors.primaryText,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    song.artist.takeIf { it.isNotBlank() },
                    song.album.takeIf { it.isNotBlank() }
                ).joinToString(" • "),
                color = colors.secondaryText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = "Favorite",
                tint = if (isFavorite) colors.accent else colors.secondaryText.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = song.formattedDuration,
            color = colors.secondaryText,
            fontSize = 12.sp,
            modifier = Modifier.padding(end = 4.dp)
        )
        Box {
            IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "More",
                    tint = colors.secondaryText,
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
                onAddToPlaylist = onAddToPlaylist,
                onRemoveFromPlaylist = onRemoveFromPlaylist
            )
        }
    }
}
