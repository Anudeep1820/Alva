package com.alva.music.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alva.music.data.model.NavigationItem
import com.alva.music.data.model.UserPlaylist
import com.alva.music.ui.theme.AlvaTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SidebarView(
    selection: NavigationItem,
    searchText: String,
    playlists: List<UserPlaylist>,
    onSelect: (NavigationItem) -> Unit,
    onSearchTextChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(colors.sidebarBackground)
            .padding(top = 12.dp)
    ) {
        // Brand badge matching macOS feel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = "Alva",
                color = colors.primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp
            )
        }

        // Apple Music inline sidebar search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(colors.primaryText.copy(alpha = 0.08f))
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = colors.secondaryText,
                modifier = Modifier.size(15.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (searchText.isEmpty()) {
                    Text(
                        text = "Search",
                        color = colors.secondaryText,
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = searchText,
                    onValueChange = {
                        onSearchTextChange(it)
                        if (it.isNotEmpty() && selection != NavigationItem.Search) {
                            onSelect(NavigationItem.Search)
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.primaryText, fontSize = 13.sp),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSelect(NavigationItem.Search)
                            onSubmitSearch()
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchText.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = "Clear",
                    tint = colors.secondaryText,
                    modifier = Modifier
                        .size(15.dp)
                        .clickable { onSearchTextChange("") }
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            // Main section
            SidebarRow(
                icon = Icons.Rounded.Home,
                label = "Home",
                isSelected = selection == NavigationItem.Home,
                onClick = { onSelect(NavigationItem.Home) }
            )
            SidebarRow(
                icon = Icons.Rounded.GridView,
                label = "New",
                isSelected = selection == NavigationItem.Browse,
                onClick = { onSelect(NavigationItem.Browse) }
            )
            SidebarRow(
                icon = Icons.Rounded.Radio,
                label = "Radio",
                isSelected = selection == NavigationItem.Radio,
                onClick = { onSelect(NavigationItem.Radio) }
            )

            Spacer(Modifier.height(16.dp))
            SectionHeader("Library")
            SidebarRow(
                icon = Icons.Rounded.Schedule,
                label = "Recently Added",
                isSelected = selection == NavigationItem.RecentlyAdded,
                onClick = { onSelect(NavigationItem.RecentlyAdded) }
            )
            SidebarRow(
                icon = Icons.Rounded.Star,
                label = "Favorite Songs",
                isSelected = selection == NavigationItem.Favorites,
                onClick = { onSelect(NavigationItem.Favorites) }
            )
            SidebarRow(
                icon = Icons.Rounded.MusicNote,
                label = "Songs",
                isSelected = selection == NavigationItem.Songs,
                onClick = { onSelect(NavigationItem.Songs) }
            )
            SidebarRow(
                icon = Icons.Rounded.Album,
                label = "Albums",
                isSelected = selection == NavigationItem.Albums,
                onClick = { onSelect(NavigationItem.Albums) }
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("Playlists", modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        newPlaylistName = ""
                        showNewPlaylistDialog = true
                    },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New Playlist",
                        tint = colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (playlists.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            newPlaylistName = ""
                            showNewPlaylistDialog = true
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "New Playlist…",
                        color = colors.secondaryText,
                        fontSize = 13.sp
                    )
                }
            } else {
                playlists.forEach { playlist ->
                    var showMenu by remember { mutableStateOf(false) }
                    val item = NavigationItem.Playlist(playlist.id)
                    Box {
                        SidebarRow(
                            icon = Icons.Rounded.QueueMusic,
                            label = playlist.name,
                            isSelected = selection == item,
                            onClick = { onSelect(item) },
                            modifier = Modifier.combinedClickable(
                                onClick = { onSelect(item) },
                                onLongClick = { showMenu = true }
                            )
                        )
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Delete Playlist", color = colors.accent) },
                                onClick = {
                                    showMenu = false
                                    onDeletePlaylist(playlist.id)
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = colors.subtleDivider, thickness = 0.75.dp)
            Spacer(Modifier.height(10.dp))
            SidebarRow(
                icon = Icons.Rounded.Settings,
                label = "Settings",
                isSelected = selection == NavigationItem.Settings,
                onClick = { onSelect(NavigationItem.Settings) }
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showNewPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            containerColor = colors.sidebarBackground,
            title = { Text("New Playlist", color = colors.primaryText, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylist(newPlaylistName)
                        showNewPlaylistDialog = false
                    }
                ) {
                    Text("Create", color = colors.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        color = AlvaTheme.colors.secondaryText.copy(alpha = 0.85f),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
private fun SidebarRow(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AlvaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) colors.selectedSidebarRow else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = label,
            color = colors.primaryText,
            fontSize = 13.5.sp,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
