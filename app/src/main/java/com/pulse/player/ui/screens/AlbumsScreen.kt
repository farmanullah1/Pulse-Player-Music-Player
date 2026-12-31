package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.AlbumsLayoutStyle
import com.pulse.player.data.settings.ArtworkRadiusMode
import com.pulse.player.library.AlbumJourneyCalc
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.UnifiedFilterBar
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.theme.LocalAlbumGridColumns
import com.pulse.player.ui.theme.LocalScreenLayoutConfig
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.computeAlbumStatsMap
import com.pulse.player.ui.util.formatTotalDurationCompact
import com.pulse.player.ui.util.sortWithPinnedPaths
import com.pulse.player.ui.viewmodel.MainViewModel

@Immutable
data class AlbumItem(val name: String, val artist: String, val artUri: String?, val count: Int)

@Composable
fun AlbumsScreen(vm: MainViewModel) {
    val albums by vm.albums.collectAsStateWithLifecycle()
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val pinnedAlbums by vm.pinnedAlbums.collectAsStateWithLifecycle()
    val neverPlayed by vm.neverPlayed.collectAsStateWithLifecycle()
    val currentAlbumName by remember(vm) {
        vm.player.state
    }.collectAsStateWithLifecycle()
    val preferredCols = LocalAlbumGridColumns.current
    val screenLayout = LocalScreenLayoutConfig.current
    val bottomPad = LocalBottomOverlayPadding.current
    var filterQuery by rememberSaveable { mutableStateOf("") }

    val statsMap = remember(allTracks, trackRatings) {
        computeAlbumStatsMap(allTracks, trackRatings)
    }
    val albumCompletionMap = remember(allTracks, neverPlayed) {
        val unplayedIds = neverPlayed.mapTo(HashSet()) { it.id }
        allTracks.groupBy { it.album.trim().ifBlank { "Unknown Album" }.lowercase() }
            .mapValues { (_, list) -> AlbumJourneyCalc.completionFraction(list.map { it.id }, unplayedIds) }
    }

    val displayedAlbums = remember(albums, filterQuery, pinnedAlbums) {
        val q = filterQuery.trim().lowercase()
        val filtered = if (q.isEmpty()) albums else {
            albums.filter {
                it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
            }
        }
        sortWithPinnedPaths(filtered, pinnedAlbums) { it.name.trim().lowercase() }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1120.dp)
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (filterQuery.isBlank()) "${albums.size} Albums" else "${displayedAlbums.size} of ${albums.size} Albums",
                    style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = {
                        val pool = displayedAlbums.ifEmpty { albums }
                        if (pool.isNotEmpty()) {
                            val activeKey = currentAlbumName.album.trim().lowercase()
                            val candidates = if (pool.size > 1 && activeKey.isNotEmpty()) {
                                pool.filter { it.name.trim().lowercase() != activeKey }.ifEmpty { pool }
                            } else {
                                pool
                            }
                            vm.go(Screen.Detail("album", candidates.random().name))
                        }
                    },
                    enabled = displayedAlbums.isNotEmpty() || albums.isNotEmpty(),
                    modifier = Modifier.testTag("random_album_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = "Jump to a random album",
                        tint = if (displayedAlbums.isNotEmpty() || albums.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        }
                    )
                }
            }
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter albums or artists…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (filterQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { filterQuery = "" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear album filter")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("albums_filter_input")
            )
            UnifiedFilterBar(vm = vm, isTrackTab = false)
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isListMode = screenLayout.albumsLayoutStyle == AlbumsLayoutStyle.LIST
            val effectiveCols = when {
                isListMode -> 1
                maxWidth >= 600.dp -> (preferredCols + 2).coerceAtMost(6)
                else -> preferredCols.coerceIn(2, 4)
            }
            val artCornerDp = when (screenLayout.artworkRadiusMode) {
                ArtworkRadiusMode.MATCH_GLOBAL -> 14.dp
                ArtworkRadiusMode.SHARP -> 4.dp
                ArtworkRadiusMode.ROUNDED -> 18.dp
                ArtworkRadiusMode.CIRCLE -> 999.dp
            }

            LazyVerticalGrid(
                state = vm.lazyGridStateFor("albums"),
                columns = GridCells.Fixed(effectiveCols),
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPad),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (displayedAlbums.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, contentType = "empty") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Album,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                "No albums match",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Adjust your filter or scan your library from For You.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(displayedAlbums, key = { it.name.lowercase() }, contentType = { "album" }) { album ->
                        var menuOpen by remember(album.name) { mutableStateOf(false) }
                        val albumKey = album.name.trim().lowercase()
                        val isPinned = albumKey in pinnedAlbums
                        val stats = statsMap[albumKey]
                        val metaLine = remember(album.count, stats) {
                            val parts = buildList {
                                if (stats != null && stats.latestYear in 1900..2100) add(stats.latestYear.toString())
                                else add("${album.count} ${if (album.count == 1) "song" else "songs"}")
                                if (stats != null && stats.totalDurationMs > 0L) {
                                    add(formatTotalDurationCompact(stats.totalDurationMs))
                                }
                            }
                            parts.joinToString(" · ")
                        }

                        val cardSpec = com.pulse.player.ui.components.pulseCardStyleSpec(isPinned = isPinned)
                        val cardShape = MaterialTheme.shapes.large
                        Surface(
                            shape = cardShape,
                            color = cardSpec.containerColor,
                            border = cardSpec.border,
                            tonalElevation = cardSpec.elevation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressScale()
                                .clip(cardShape)
                                .clickable { vm.go(Screen.Detail("album", album.name)) }
                        ) {
                            Box(
                                modifier = Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = if (isPinned) 0.1f else 0.05f),
                                            Color.Transparent
                                        )
                                    )
                                )
                            ) {
                                if (isListMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Artwork(
                                            uri = album.artUri,
                                            size = 64.dp,
                                            radius = artCornerDp.coerceAtMost(32.dp),
                                            px = 256
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text(album.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            if (screenLayout.albumsShowMetadata) {
                                                Text(album.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(metaLine, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { vm.playAlbum(album.name, shuffle = false) },
                                                modifier = Modifier.size(48.dp).testTag("album_play_${album.name}")
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${album.name}", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(
                                                onClick = { vm.togglePinnedAlbum(album.name) },
                                                modifier = Modifier.size(48.dp).testTag("album_pin_${album.name}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                    contentDescription = if (isPinned) "Unpin ${album.name}" else "Pin ${album.name}",
                                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Box {
                                                IconButton(
                                                    onClick = { menuOpen = true },
                                                    modifier = Modifier.size(48.dp).testTag("album_menu_${album.name}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreVert,
                                                        contentDescription = "Album options for ${album.name}",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                AlbumOverflowMenu(
                                                    expanded = menuOpen,
                                                    onDismiss = { menuOpen = false },
                                                    albumName = album.name,
                                                    isPinned = isPinned,
                                                    vm = vm
                                                )
                                            }
                                        }
                                    }
                                } else Column(modifier = Modifier.padding(10.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Artwork(
                                            uri = album.artUri,
                                            size = 150.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                                    RoundedCornerShape(artCornerDp.coerceAtMost(24.dp))
                                                ),
                                            radius = artCornerDp.coerceAtMost(75.dp),
                                            px = 384
                                        )
                                        if (screenLayout.albumsLayoutStyle == AlbumsLayoutStyle.OVERLAY) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .clip(RoundedCornerShape(artCornerDp.coerceAtMost(24.dp)))
                                                    .background(
                                                        Brush.verticalGradient(
                                                            0f to Color.Transparent,
                                                            0.52f to Color.Transparent,
                                                            1f to Color.Black.copy(alpha = 0.78f)
                                                        )
                                                    )
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(start = 10.dp, end = 42.dp, bottom = 8.dp)
                                            ) {
                                                Text(album.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                                if (screenLayout.albumsShowMetadata) {
                                                    Text(album.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                                }
                                            }
                                        }
                                        if (isPinned) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.PushPin,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "Pinned",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.62f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = "${album.count}",
                                                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (screenLayout.albumsLayoutStyle != AlbumsLayoutStyle.OVERLAY) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = album.name,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (screenLayout.albumsShowMetadata) {
                                            Text(
                                                text = album.artist,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = metaLine,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    val completion = albumCompletionMap[albumKey] ?: 0f
                                    Spacer(Modifier.height(5.dp))
                                    LinearProgressIndicator(
                                        progress = { completion },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .testTag("album_progress_${album.name}"),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        gapSize = 0.dp,
                                        drawStopIndicator = {}
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { vm.playAlbum(album.name, shuffle = false) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("album_play_${album.name}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Play ${album.name}",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { vm.togglePinnedAlbum(album.name) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("album_pin_${album.name}")
                                        ) {
                                            Icon(
                                                imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = if (isPinned) "Unpin ${album.name}" else "Pin ${album.name}",
                                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Box {
                                            IconButton(
                                                onClick = { menuOpen = true },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("album_menu_${album.name}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MoreVert,
                                                    contentDescription = "Album options for ${album.name}",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            AlbumOverflowMenu(
                                                expanded = menuOpen,
                                                onDismiss = { menuOpen = false },
                                                albumName = album.name,
                                                isPinned = isPinned,
                                                vm = vm
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    albumName: String,
    isPinned: Boolean,
    vm: MainViewModel
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("Play Album") },
            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
            onClick = {
                onDismiss()
                vm.playAlbum(albumName, shuffle = false)
            }
        )
        DropdownMenuItem(
            text = { Text("Shuffle Album") },
            leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
            onClick = {
                onDismiss()
                vm.playAlbum(albumName, shuffle = true)
            }
        )
        DropdownMenuItem(
            text = { Text("Queue Next") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null) },
            onClick = {
                onDismiss()
                vm.queueAlbumNext(albumName)
            }
        )
        DropdownMenuItem(
            text = { Text(if (isPinned) "Unpin Album" else "Pin Album") },
            leadingIcon = {
                Icon(if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin, null)
            },
            onClick = {
                onDismiss()
                vm.togglePinnedAlbum(albumName)
            }
        )
    }
}
