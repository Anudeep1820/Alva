package com.alva.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alva.music.data.model.Song
import com.alva.music.data.model.UserPlaylist
import com.alva.music.ui.components.ArtworkImage
import com.alva.music.ui.theme.AlvaTheme

private data class BrowseCategory(
    val title: String,
    val color: Color,
    val query: String
)

private val SearchCategories = listOf(
    BrowseCategory("Pop", Color(0xFFF53D6B), "popular pop songs 2026"),
    BrowseCategory("Hip-Hop", Color(0xFFF57324), "hip hop hits 2026"),
    BrowseCategory("Chill", Color(0xFF338FEB), "chill indie music"),
    BrowseCategory("Spatial & Lo-Fi", Color(0xFF6B57E0), "lofi study beats"),
    BrowseCategory("R&B", Color(0xFFAD42C7), "rnb soul hits 2026"),
    BrowseCategory("Rock", Color(0xFFD62E3D), "best rock songs"),
    BrowseCategory("Electronic", Color(0xFF14ADAD), "electronic dance hits"),
    BrowseCategory("Bollywood", Color(0xFFEB5747), "bollywood hits 2026"),
    BrowseCategory("Telugu", Color(0xFFE08F1F), "telugu hit songs 2026"),
    BrowseCategory("Acoustic", Color(0xFF52A361), "acoustic chill songs")
)

@Composable
fun SearchView(
    query: String,
    results: List<Song>,
    isSearching: Boolean,
    currentSong: Song?,
    isPlaying: Boolean,
    favoritesIds: Set<String>,
    playlists: List<UserPlaylist>,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Search",
                    color = colors.primaryText,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    modifier = Modifier.weight(1f)
                )
                if (isSearching) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Large Apple Music search field
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.primaryText.copy(alpha = 0.06f))
                    .border(1.dp, colors.subtleDivider, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Artists, Songs, Lyrics, and More",
                            color = colors.secondaryText,
                            fontSize = 15.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = colors.primaryText, fontSize = 15.sp),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = "Clear",
                        tint = colors.secondaryText,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onQueryChange("") }
                    )
                }
            }
        }

        if (query.isBlank()) {
            item {
                Text(
                    text = "Browse Categories",
                    color = colors.primaryText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
            val pairs = SearchCategories.chunked(2)
            items(pairs.size) { rowIdx ->
                val pair = pairs[rowIdx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    pair.forEach { cat ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(cat.color, cat.color.copy(alpha = 0.74f))
                                    )
                                )
                                .clickable {
                                    onQueryChange(cat.title)
                                    onSearch(cat.query)
                                }
                                .padding(14.dp)
                        ) {
                            Text(
                                text = cat.title,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else if (results.isEmpty() && !isSearching) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.secondaryText.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "No Results for \"$query\"",
                        color = colors.primaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Try searching for another song, artist, or album.",
                        color = colors.secondaryText,
                        fontSize = 13.sp
                    )
                }
            }
        } else if (results.isNotEmpty()) {
            val top = results.first()
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Top Result",
                        color = colors.primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.subtleCard)
                            .clickable { onPlaySong(top, results) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            url = top.highResArtworkUrl(300),
                            cornerRadius = 10.dp,
                            modifier = Modifier
                                .size(76.dp)
                                .shadow(6.dp, RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = top.title,
                                color = colors.primaryText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Song • ${top.artist}",
                                color = colors.secondaryText,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (top.album.isNotBlank()) {
                                Text(
                                    text = top.album,
                                    color = colors.secondaryText.copy(alpha = 0.78f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = "Play",
                            tint = colors.accent,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Songs",
                    color = colors.primaryText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            itemsIndexed(results, key = { idx, s -> "${s.id}-$idx" }) { index, song ->
                SongTableRow(
                    index = index,
                    song = song,
                    isCurrent = currentSong?.id == song.id,
                    isPlaying = isPlaying,
                    isFavorite = song.id in favoritesIds,
                    playlists = playlists,
                    onPlay = { onPlaySong(song, results) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onAddToPlaylist = { pid -> onAddToPlaylist(song, pid) }
                )
            }
        }
    }
}
