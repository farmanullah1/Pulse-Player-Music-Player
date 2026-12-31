package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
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
import com.pulse.player.data.settings.ArtistsLayoutStyle
import com.pulse.player.library.AlbumJourneyCalc
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.UnifiedFilterBar
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.theme.LocalScreenLayoutConfig
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.computeArtistStatsMap
import com.pulse.player.ui.util.formatTotalDurationCompact
import com.pulse.player.ui.util.sortWithPinnedPaths
import com.pulse.player.ui.viewmodel.MainViewModel
import java.util.Locale

@Immutable
data class ArtistItem(val name: String, val trackCount: Int, val albumCount: Int)

@Composable
fun ArtistsScreen(vm: MainViewModel) {
    val artists by vm.artists.collectAsStateWithLifecycle()
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val trackRatings by vm.trackRatings.collectAsStateWithLifecycle()
    val pinnedArtists by vm.pinnedArtists.collectAsStateWithLifecycle()
    val neverPlayed by vm.neverPlayed.collectAsStateWithLifecycle()
    val bottomPad = LocalBottomOverlayPadding.current
    val screenLayout = LocalScreenLayoutConfig.current
    var filterQuery by rememberSaveable { mutableStateOf("") }

    val statsMap = remember(allTracks, trackRatings) {
        computeArtistStatsMap(allTracks, trackRatings)
    }
    val artistCompletionMap = remember(allTracks, neverPlayed) {
        val unplayedIds = neverPlayed.mapTo(HashSet()) { it.id }
        allTracks.groupBy { it.artist.trim().ifBlank { "Unknown Artist" }.lowercase() }
            .mapValues { (_, list) -> AlbumJourneyCalc.completionFraction(list.map { it.id }, unplayedIds) }
    }

    val displayedArtists = remember(artists, filterQuery, pinnedArtists) {
        val q = filterQuery.trim().lowercase()
        val filtered = if (q.isEmpty()) artists else {
            artists.filter { it.name.lowercase().contains(q) }
        }
        sortWithPinnedPaths(filtered, pinnedArtists) { it.name.trim().lowercase() }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = vm.lazyListStateFor("artists"),
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(contentType = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (filterQuery.isBlank()) "${artists.size} Artists" else "${displayedArtists.size} of ${artists.size} Artists",
                        style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = { Text("Filter artists…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = if (filterQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { filterQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear artist filter")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("artists_filter_input")
                    )
                    UnifiedFilterBar(vm = vm, isTrackTab = false)
                }
            }

            if (displayedArtists.isEmpty()) {
                item(contentType = "empty") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            "No artists match",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Adjust your filter or add audio tracks to your library.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (screenLayout.artistsLayoutStyle != ArtistsLayoutStyle.LIST) {
                val cols = screenLayout.artistsGridColumns.coerceIn(2, 4)
                val rows = displayedArtists.chunked(cols)
                val circleStyle = screenLayout.artistsLayoutStyle == ArtistsLayoutStyle.CIRCLE_GRID
                items(rows.size, key = { idx -> "artist_row_$idx" }, contentType = { "artist_grid_row" }) { rowIdx ->
                    val rowItems = rows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { artist ->
                            val initial = artist.name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: '?'
                            val gridSpec = com.pulse.player.ui.components.pulseCardStyleSpec(isPinned = artist.name.trim().lowercase() in pinnedArtists)
                            val gridShape = MaterialTheme.shapes.large
                            val avatarSize = if (cols >= 4) 48.dp else 64.dp
                            val avatarShape = if (circleStyle) CircleShape else RoundedCornerShape(
                                com.pulse.player.ui.components.resolveArtworkRadiusDp(14.dp, avatarSize)
                            )
                            Surface(
                                shape = gridShape,
                                color = gridSpec.containerColor,
                                border = gridSpec.border,
                                tonalElevation = gridSpec.elevation,
                                modifier = Modifier
                                    .weight(1f)
                                    .pressScale()
                                    .clip(gridShape)
                                    .clickable { vm.go(Screen.Detail("artist", artist.name)) }
                                    .testTag("artist_grid_card_${artist.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(avatarSize)
                                            .clip(avatarShape)
                                            .background(Brush.linearGradient(listOf(Pulse.Violet, Pulse.Magenta))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initial.toString(),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "${artist.trackCount} songs",
                                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(displayedArtists, key = { it.name.lowercase() }, contentType = { "artist" }) { artist ->
                    var menuOpen by remember(artist.name) { mutableStateOf(false) }
                    val artistKey = artist.name.trim().lowercase()
                    val isPinned = artistKey in pinnedArtists
                    val stats = statsMap[artistKey]
                    val subtitle = remember(artist.trackCount, artist.albumCount, stats) {
                        buildString {
                            append("${artist.trackCount} songs · ${artist.albumCount} albums")
                            if (stats != null && stats.totalDurationMs > 0L) {
                                append(" · ")
                                append(formatTotalDurationCompact(stats.totalDurationMs))
                            }
                            if (stats != null && stats.averageRating > 0f) {
                                append(" · ★")
                                append(String.format(Locale.US, "%.1f", stats.averageRating))
                            }
                        }
                    }

                    val artistSpec = com.pulse.player.ui.components.pulseCardStyleSpec(isPinned = isPinned)
                    val artistShape = MaterialTheme.shapes.large
                    Surface(
                        shape = artistShape,
                        color = artistSpec.containerColor,
                        border = artistSpec.border,
                        tonalElevation = artistSpec.elevation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .pressScale()
                            .clip(artistShape)
                            .clickable { vm.go(Screen.Detail("artist", artist.name)) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val initial = artist.name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: '?'
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Pulse.Violet, Pulse.Magenta)))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initial.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isPinned) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "Pinned",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val completion = artistCompletionMap[artistKey] ?: 0f
                                Spacer(Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { completion },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .testTag("artist_progress_${artist.name}"),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                            }
                            IconButton(
                                onClick = { vm.playArtist(artist.name, shuffle = false) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("artist_play_${artist.name}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play ${artist.name}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { vm.togglePinnedArtist(artist.name) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("artist_pin_${artist.name}")
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (isPinned) "Unpin ${artist.name}" else "Pin ${artist.name}",
                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { menuOpen = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("artist_menu_${artist.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Artist options for ${artist.name}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Play All") },
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                        onClick = {
                                            menuOpen = false
                                            vm.playArtist(artist.name, shuffle = false)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Shuffle All") },
                                        leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                                        onClick = {
                                            menuOpen = false
                                            vm.playArtist(artist.name, shuffle = true)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Queue Next") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null) },
                                        onClick = {
                                            menuOpen = false
                                            vm.queueArtistNext(artist.name)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isPinned) "Unpin Artist" else "Pin Artist") },
                                        leadingIcon = {
                                            Icon(if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin, null)
                                        },
                                        onClick = {
                                            menuOpen = false
                                            vm.togglePinnedArtist(artist.name)
                                        }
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
