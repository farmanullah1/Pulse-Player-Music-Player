package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.R
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.AsyncDrawableBanner
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.components.glassBorderBrush
import com.pulse.player.ui.components.glassTopSheen
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.components.pulseCardStyleSpec
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.BookmarkSearchMatch
import com.pulse.player.ui.util.LyricSearchMatch
import com.pulse.player.ui.util.TrackNoteSearchMatch

internal data class PinnedSearchShortcut(
    val type: String,
    val arg: String,
    val label: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchRecentOrPromptView(
    recentSearches: List<String>,
    pinnedShortcuts: List<PinnedSearchShortcut> = emptyList(),
    onOpenPinned: (PinnedSearchShortcut) -> Unit = {},
    onSelectRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    if (recentSearches.isNotEmpty() || pinnedShortcuts.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (pinnedShortcuts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Pinned Shortcuts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pinnedShortcuts.forEach { shortcut ->
                            val icon = when (shortcut.type) {
                                "album" -> Icons.Rounded.Album
                                "artist" -> Icons.Rounded.Person
                                "folder" -> Icons.Rounded.Folder
                                else -> Icons.AutoMirrored.Rounded.PlaylistPlay
                            }
                            AssistChip(
                                onClick = { onOpenPinned(shortcut) },
                                label = { Text(shortcut.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                                ),
                                border = AssistChipDefaults.assistChipBorder(
                                    enabled = true,
                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("search_pinned_${shortcut.type}_${shortcut.arg}")
                            )
                        }
                    }
                }
            }
            if (recentSearches.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Recent Searches",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("search_clear_history")
                ) {
                    Text("Clear all")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                recentSearches.forEach { term ->
                    InputChip(
                        selected = false,
                        onClick = { onSelectRecent(term) },
                        label = { Text(term, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onRemoveRecent(term) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove $term",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        colors = InputChipDefaults.inputChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    )
                }
            }
            }
            }
        }
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.dp,
                        brush = glassBorderBrush(accent = MaterialTheme.colorScheme.primary, accentWeight = 0.38f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .glassTopSheen(strength = 0.8f)
            ) {
                AsyncDrawableBanner(
                    resId = R.drawable.img_search_discovery_1798278982886,
                    contentDescription = "Music discovery illustration",
                    targetPx = 512,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                "Find any track",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Search multi-word titles, artists, albums, lyrics, notes, or folders, or tap Favourites above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun SearchEmptyResultsView(query: String) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Icon(
            Icons.Rounded.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = if (query.isBlank()) "No favourite tracks yet" else "No results for \"$query\"",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            "Try switching the filter chip above or adjusting your keywords.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

internal fun LazyListScope.searchAlbumMatchesSection(
    albumMatches: List<AlbumItem>,
    onOpenAlbum: (String) -> Unit
) {
    item(key = "albums_section") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Albums (${albumMatches.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(albumMatches, key = { idx, album -> "${idx}_${album.name}" }) { _, album ->
                    val cardSpec = pulseCardStyleSpec()
                    Column(
                        modifier = Modifier
                            .width(114.dp)
                            .pressScale()
                            .clip(MaterialTheme.shapes.large)
                            .background(cardSpec.containerColor)
                            .let { m -> cardSpec.border?.let { m.border(it, MaterialTheme.shapes.large) } ?: m }
                            .clickable { onOpenAlbum(album.name) }
                            .padding(7.dp)
                    ) {
                        Artwork(album.artUri, 100.dp, radius = 12.dp, px = 256)
                        Text(
                            album.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            "${album.count} songs",
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.searchArtistMatchesSection(
    artistMatches: List<ArtistItem>,
    onOpenArtist: (String) -> Unit
) {
    item(key = "artists_section") {
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Artists (${artistMatches.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(artistMatches, key = { idx, artist -> "${idx}_${artist.name}" }) { _, artist ->
                    val cardSpec = pulseCardStyleSpec()
                    Row(
                        modifier = Modifier
                            .pressScale()
                            .clip(MaterialTheme.shapes.large)
                            .background(cardSpec.containerColor)
                            .let { m -> cardSpec.border?.let { m.border(it, MaterialTheme.shapes.large) } ?: m }
                            .clickable { onOpenArtist(artist.name) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                artist.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 180.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("${artist.trackCount} songs", style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.searchFolderMatchesSection(
    folderMatches: List<FolderItem>,
    onOpenFolder: (String) -> Unit
) {
    item(key = "folders_section") {
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Folders (${folderMatches.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(folderMatches, key = { idx, folder -> "${idx}_${folder.path}" }) { _, folder ->
                    val cardSpec = pulseCardStyleSpec()
                    Row(
                        modifier = Modifier
                            .pressScale()
                            .clip(MaterialTheme.shapes.large)
                            .background(cardSpec.containerColor)
                            .let { m -> cardSpec.border?.let { m.border(it, MaterialTheme.shapes.large) } ?: m }
                            .clickable { onOpenFolder(folder.path) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                folder.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 180.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text("${folder.count} songs", style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchSongsHeaderRow(
    resultCount: Int,
    selectMode: Boolean,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onToggleSelectMode: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Songs ($resultCount)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistChip(
                onClick = onPlayAll,
                label = { Text("Play All") },
                leadingIcon = {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("search_play_all")
            )
            AssistChip(
                onClick = onShuffleAll,
                label = { Text("Shuffle") },
                leadingIcon = {
                    Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(16.dp))
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("search_shuffle_all")
            )
            IconButton(
                onClick = onToggleSelectMode,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("search_select_mode_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Checklist,
                    contentDescription = "Select matching songs",
                    tint = if (selectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

internal fun LazyListScope.searchBookmarkMatchesSection(
    matches: List<BookmarkSearchMatch>,
    onJump: (BookmarkSearchMatch) -> Unit
) {
    item(key = "bookmarks_section") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Bookmark Notes (${matches.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(matches, key = { _, m -> "bm_${m.bookmarkId}" }) { _, match ->
                    val cardSpec = pulseCardStyleSpec()
                    Row(
                        modifier = Modifier
                            .widthIn(min = 180.dp, max = 260.dp)
                            .pressScale()
                            .clip(MaterialTheme.shapes.large)
                            .background(cardSpec.containerColor)
                            .let { m -> cardSpec.border?.let { m.border(it, MaterialTheme.shapes.large) } ?: m }
                            .clickable { onJump(match) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("search_bookmark_match_${match.bookmarkId}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = match.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatTime(match.positionMs)} · ${match.track.title}",
                                style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.searchLyricMatchesSection(
    matches: List<LyricSearchMatch>,
    onJump: (LyricSearchMatch) -> Unit
) {
    item(key = "lyrics_section") {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Lyrics Matches (${matches.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            val cardSpec = pulseCardStyleSpec()
            matches.forEach { match ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale()
                        .clip(MaterialTheme.shapes.large)
                        .background(cardSpec.containerColor)
                        .let { m -> cardSpec.border?.let { m.border(it, MaterialTheme.shapes.large) } ?: m }
                        .clickable { onJump(match) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("search_lyric_match_${match.track.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "“${match.snippet}”",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val tsSuffix = match.positionMs?.let { " · ${formatTime(it)}" }.orEmpty()
                        Text(
                            text = "${match.track.title} — ${match.track.artist}$tsSuffix",
                            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.searchTrackNoteMatchesSection(
    matches: List<TrackNoteSearchMatch>,
    onOpenNote: (TrackNoteSearchMatch) -> Unit
) {
    item(key = "track_notes_section") {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Personal Notes (${matches.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            val cardSpec = pulseCardStyleSpec()
            matches.forEach { match ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale()
                        .clip(MaterialTheme.shapes.large)
                        .background(cardSpec.containerColor)
                        .border(cardSpec.border?.width ?: 1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.38f), MaterialTheme.shapes.large)
                        .clickable { onOpenNote(match) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("search_note_match_${match.track.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = match.note,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${match.track.title} — ${match.track.artist}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
