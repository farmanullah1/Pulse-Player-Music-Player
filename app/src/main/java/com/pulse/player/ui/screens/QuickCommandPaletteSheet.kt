package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.ListeningMode
import com.pulse.player.ui.util.CommandPaletteMatcher
import com.pulse.player.ui.util.PaletteCategory
import com.pulse.player.ui.util.PaletteEntry
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCommandPaletteSheet(vm: MainViewModel) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val playerState by vm.player.state.collectAsStateWithLifecycle()
    val haptics = rememberPulseHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val actions = remember(vm, albums, playerState.album) {
        listOf(
            PaletteEntry.Action(
                key = "cmd_commute_mix",
                title = "Commute Mix Builder",
                subtitle = "Blend two sources to fit your trip length",
                iconKey = "commute",
                searchTerms = "commute mix blend playlist trip duration drive",
                onInvoke = { vm.openCommuteMix() }
            ),
            PaletteEntry.Action(
                key = "cmd_song_journal",
                title = "Song Moments Journal",
                subtitle = "Browse timestamped notes & song memories",
                iconKey = "journal",
                searchTerms = "journal moments memories notes bookmarks diary",
                onInvoke = { vm.openJournal() }
            ),
            PaletteEntry.Action(
                key = "cmd_routines",
                title = "Wind-Down & Sunrise Routines",
                subtitle = "Gentle fade-out & sunrise wake timers",
                iconKey = "routine",
                searchTerms = "routine wind down sunrise alarm wake fade morning night",
                onInvoke = { vm.openRoutines() }
            ),
            PaletteEntry.Action(
                key = "cmd_random_album",
                title = "Jump to Random Album",
                subtitle = "Rediscover an album from your library",
                iconKey = "random_album",
                searchTerms = "random album dice surprise rediscover jump",
                onInvoke = {
                    if (albums.isNotEmpty()) {
                        val currentAlbum = playerState.album.trim().lowercase()
                        val candidates = if (albums.size > 1 && currentAlbum.isNotEmpty()) {
                            albums.filter { it.name.trim().lowercase() != currentAlbum }.ifEmpty { albums }
                        } else {
                            albums
                        }
                        vm.go(Screen.Detail("album", candidates.random().name))
                    } else {
                        vm.snackbarMessage.value = "No albums in library yet"
                    }
                }
            ),
            PaletteEntry.Action(
                key = "cmd_focus_timer",
                title = "Focus & Pomodoro Timer",
                subtitle = "Start 25/5 focus clock with chimes",
                iconKey = "timer",
                searchTerms = "focus pomodoro timer study break chime clock",
                onInvoke = { vm.openFocusTimer() }
            ),
            PaletteEntry.Action(
                key = "cmd_guess_song",
                title = "Guess the Song Quiz",
                subtitle = "Offline mini-game using your library",
                iconKey = "quiz",
                searchTerms = "guess song quiz game trivia play fun",
                onInvoke = { vm.openGuessSong() }
            ),
            PaletteEntry.Action(
                key = "cmd_wrapped",
                title = "Listening Recap & Calendar",
                subtitle = "12-week heatmap, trophies & wrapped replay",
                iconKey = "story",
                searchTerms = "wrapped story recap stats history replay calendar heatmap",
                onInvoke = { vm.go(Screen.Recap) }
            ),
            PaletteEntry.Action(
                key = "cmd_soundscapes",
                title = "Ambient Soundscapes Mixer",
                subtitle = "Rain, vinyl crackle, brown noise & ocean",
                iconKey = "spa",
                searchTerms = "ambient soundscape mixer rain vinyl noise ocean",
                onInvoke = { vm.openAmbientMixer() }
            ),
            PaletteEntry.Action(
                key = "cmd_bedside",
                title = "Bedside Visualizer Clock",
                subtitle = "Fullscreen OLED clock with live spectrum",
                iconKey = "bedside",
                searchTerms = "bedside visualizer oled clock night",
                onInvoke = { vm.openBedsideVisualizer() }
            ),
            PaletteEntry.Action(
                key = "cmd_quick_theme",
                title = "Quick Theme & Glass",
                subtitle = "Switch skins, dark mode & blur sliders",
                iconKey = "theme",
                searchTerms = "theme skin frosted glass blur dark mode colors",
                onInvoke = { vm.openQuickThemeSheet() }
            ),
            PaletteEntry.Action(
                key = "cmd_mode_sleep",
                title = "Toggle Sleep Mode",
                subtitle = "Soft rain, ocean surf & 30m fade timer",
                iconKey = "sleep",
                searchTerms = "sleep mode night bedtime fade",
                onInvoke = { vm.toggleListeningMode(ListeningMode.SLEEP) }
            ),
            PaletteEntry.Action(
                key = "cmd_mode_focus",
                title = "Toggle Focus Mode",
                subtitle = "Warm brown noise & calm crossfade",
                iconKey = "eq",
                searchTerms = "focus mode study work noise",
                onInvoke = { vm.toggleListeningMode(ListeningMode.FOCUS) }
            ),
            PaletteEntry.Action(
                key = "cmd_driving",
                title = "Driving Mode",
                subtitle = "Large distraction-free playback controls",
                iconKey = "car",
                searchTerms = "driving car mode big controls",
                onInvoke = { vm.openDrivingMode() }
            ),
            PaletteEntry.Action(
                key = "cmd_equalizer",
                title = "Equalizer & Auto-EQ",
                subtitle = "Tune bands, bass boost & output presets",
                iconKey = "eq",
                searchTerms = "equalizer eq bass audio sound preset",
                onInvoke = { vm.go(Screen.Equalizer) }
            ),
            PaletteEntry.Action(
                key = "cmd_settings",
                title = "Settings",
                subtitle = "Library, playback, gestures & backup",
                iconKey = "settings",
                searchTerms = "settings preferences backup scan",
                onInvoke = { vm.go(Screen.Settings) }
            )
        )
    }

    val results = remember(query, actions, playlists, tracks) {
        CommandPaletteMatcher.filter(
            query = query,
            actions = actions,
            playlists = playlists,
            tracks = tracks
        )
    }
    val grouped = remember(results) { results.groupBy { it.category } }

    ModalBottomSheet(
        onDismissRequest = vm::closeCommandPalette,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Command Palette",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = vm::closeCommandPalette,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("command_palette_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close command palette")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Jump to timer, quiz, mode, playlist, or song…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("command_palette_search_input")
            )

            if (results.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No matching commands or songs",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Try \"timer\", \"quiz\", \"rain\", or a track title.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaletteCategory.entries.forEach { category ->
                        val itemsForCat = grouped[category].orEmpty()
                        if (itemsForCat.isNotEmpty()) {
                            item(key = "cat_${category.name}") {
                                Text(
                                    text = category.label.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                                )
                            }
                            items(itemsForCat, key = { it.key }) { entry ->
                                val icon = when (entry) {
                                    is PaletteEntry.Action -> actionIcon(entry.iconKey)
                                    is PaletteEntry.Playlist -> Icons.AutoMirrored.Rounded.PlaylistPlay
                                    is PaletteEntry.Song -> Icons.Rounded.MusicNote
                                }
                                PaletteRow(
                                    icon = icon,
                                    title = entry.title,
                                    subtitle = entry.subtitle,
                                    testTag = "palette_item_${entry.key}",
                                    onClick = {
                                        haptics.confirm()
                                        vm.closeCommandPalette()
                                        when (entry) {
                                            is PaletteEntry.Action -> entry.onInvoke()
                                            is PaletteEntry.Playlist -> vm.go(Screen.Detail("playlist", entry.playlist.id.toString()))
                                            is PaletteEntry.Song -> vm.playQueue(listOf(entry.track), 0)
                                        }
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

@Composable
private fun PaletteRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun actionIcon(key: String): ImageVector = when (key) {
    "commute" -> Icons.Rounded.Commute
    "journal" -> Icons.Rounded.MenuBook
    "routine" -> Icons.Rounded.WbSunny
    "random_album" -> Icons.Rounded.Casino
    "timer" -> Icons.Rounded.Timer
    "quiz" -> Icons.Rounded.SportsEsports
    "story" -> Icons.Rounded.AutoAwesome
    "spa" -> Icons.Rounded.Spa
    "bedside" -> Icons.Rounded.Visibility
    "theme" -> Icons.Rounded.Palette
    "sleep" -> Icons.Rounded.Bedtime
    "car" -> Icons.Rounded.DirectionsCar
    "eq" -> Icons.Rounded.Equalizer
    "settings" -> Icons.Rounded.Settings
    else -> Icons.Rounded.GraphicEq
}
