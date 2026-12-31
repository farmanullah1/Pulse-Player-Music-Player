package com.pulse.player.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.BuildConfig
import com.pulse.player.data.scan.PartialReason
import com.pulse.player.data.scan.ScanState
import com.pulse.player.data.scan.audioPermission
import com.pulse.player.ui.components.ErrorBannerCard
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PillButton
import com.pulse.player.ui.components.SectionHeader
import com.pulse.player.ui.components.SquareCard
import com.pulse.player.ui.components.WidgetTile
import com.pulse.player.ui.components.formatTime
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.util.formatSleepStatusShort
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun ForYouScreen(vm: MainViewModel) {
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val totalLibraryMs by vm.totalLibraryMs.collectAsStateWithLifecycle()
    val sleepStatusLabel by remember(vm) {
        vm.player.state.map {
            formatSleepStatusShort(
                remainingMs = it.sleepRemainingMs,
                endOfTrack = it.sleepEndOfTrack,
                remainingTracks = it.sleepRemainingTracks,
                endOfQueue = it.sleepEndOfQueue,
                formatRemaining = ::formatTime
            )
        }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val today by vm.todayMinutes.collectAsStateWithLifecycle()
    val streak by vm.streakDays.collectAsStateWithLifecycle()
    val favCount by vm.favoriteCount.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle(initialValue = false)
    val scanProgress by vm.scanProgress.collectAsStateWithLifecycle(initialValue = 0)
    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val audioPermissionDenied by vm.audioPermissionDenied.collectAsStateWithLifecycle()
    val scanWarningDismissed by vm.scanWarningDismissed.collectAsStateWithLifecycle()
    val recent by vm.recentTracks.collectAsStateWithLifecycle()
    val top by vm.topPicks.collectAsStateWithLifecycle()
    val resumeTrack by vm.resume.collectAsStateWithLifecycle()
    val sectionOrder by vm.forYouSectionOrder.collectAsStateWithLifecycle()
    val hiddenSections by vm.hiddenForYouSections.collectAsStateWithLifecycle()
    val discoveryBundle by vm.discoveryBundle.collectAsStateWithLifecycle()
    val missingCount by vm.missingCount.collectAsStateWithLifecycle()
    val errorLogEntries by vm.errorLogEntries.collectAsStateWithLifecycle()
    val unresolvedErrorCount = remember(errorLogEntries) {
        errorLogEntries.count { !it.isFatal && it.status.isUnresolved }
    }
    val unresolvedFatalCount = remember(errorLogEntries) {
        errorLogEntries.count { it.isFatal && it.status.isUnresolved }
    }
    val excludedFolders by vm.excludedFolders.collectAsStateWithLifecycle()
    val hiddenFavorites by vm.hiddenFavorites.collectAsStateWithLifecycle()
    val offlineOnlyMode by vm.offlineOnlyMode.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val pinnedPlaylists by vm.pinnedPlaylists.collectAsStateWithLifecycle()
    val pinnedAlbums by vm.pinnedAlbums.collectAsStateWithLifecycle()
    val pinnedArtists by vm.pinnedArtists.collectAsStateWithLifecycle()
    val pinnedFolders by vm.pinnedFolders.collectAsStateWithLifecycle()
    val pinnedShortcuts = remember(pinnedPlaylists, pinnedAlbums, pinnedArtists, pinnedFolders, playlists, tracks) {
        buildList {
            pinnedPlaylists.forEach { pid ->
                val p = playlists.firstOrNull { it.id.toString() == pid }
                if (p != null) add(PinnedSearchShortcut("playlist", p.id.toString(), p.name))
            }
            pinnedAlbums.forEach { key ->
                val display = tracks.firstOrNull { it.album.trim().lowercase() == key }?.album ?: key
                add(PinnedSearchShortcut("album", display, display))
            }
            pinnedArtists.forEach { key ->
                val display = tracks.firstOrNull { it.artist.trim().lowercase() == key }?.artist ?: key
                add(PinnedSearchShortcut("artist", display, display))
            }
            pinnedFolders.forEach { path ->
                val display = path.substringAfterLast('/').ifBlank { path }
                add(PinnedSearchShortcut("folder", path, display))
            }
        }
    }
    val bottomPad = LocalBottomOverlayPadding.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        vm.setAudioPermissionDenied(!isGranted)
        if (isGranted) vm.scan()
    }

    if (tracks.isEmpty()) {
        EmptyLibraryCard(
            vm = vm,
            scanning = scanning,
            foundCount = scanProgress,
            audioPermissionDenied = audioPermissionDenied,
            onRequestPermission = { permissionLauncher.launch(audioPermission()) },
            bottomPad = bottomPad
        )
        return
    }

    val visibleSections = remember(sectionOrder, hiddenSections) {
        val merged = sectionOrder + com.pulse.player.data.settings.SettingsStore.DEFAULT_FOR_YOU_SECTIONS.filter { it !in sectionOrder }
        merged.filter { it !in hiddenSections }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 680.dp
        val isExtraWide = maxWidth >= 840.dp
        val showResumeInHero = isWide && resumeTrack != null && ("resume" in visibleSections)

        LazyColumn(
            state = vm.lazyListStateFor("for_you"),
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(com.pulse.player.ui.theme.LocalTypographyComfort.current.spacingScale.sectionGapDp.dp)
        ) {
            if (audioPermissionDenied) {
                item(key = "perm_banner") {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        ErrorBannerCard(
                            icon = Icons.Rounded.LockOpen,
                            title = "Audio access needed",
                            message = "Grant media audio permission so Pulse Music Player can keep your library updated.",
                            primaryLabel = "Grant Access",
                            onPrimary = { permissionLauncher.launch(audioPermission()) }
                        )
                    }
                }
            } else if (scanState is ScanState.Failed) {
                val err = scanState as ScanState.Failed
                item(key = "scan_err_banner") {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        ErrorBannerCard(
                            icon = Icons.Rounded.ErrorOutline,
                            title = "Library scan issue",
                            message = err.message,
                            primaryLabel = "Retry Scan",
                            onPrimary = { vm.scan() },
                            secondaryLabel = "Diagnostics",
                            onSecondary = { vm.openDiagnostics() }
                        )
                    }
                }
            } else if (scanState is ScanState.Partial && !scanWarningDismissed) {
                val partial = scanState as ScanState.Partial
                val partialMessage = when (partial.reason) {
                    PartialReason.PermissionRevoked -> "Audio permission was revoked mid-scan. Grant permission and retry."
                    PartialReason.Cancelled -> "The scan was interrupted before completing."
                    PartialReason.QueryFailed -> "MediaStore returned an incomplete response. Previous index was kept."
                    PartialReason.EmptyResultSuspicious -> "MediaStore returned no tracks unexpectedly; previous library was preserved."
                    PartialReason.StorageUnavailable -> "External or SAF folder storage was temporarily unavailable."
                }
                item(key = "scan_partial_banner") {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        ErrorBannerCard(
                            isError = false,
                            icon = Icons.Rounded.Warning,
                            title = "Library scan partially completed",
                            message = partialMessage,
                            primaryLabel = "Retry",
                            onPrimary = { vm.scan() },
                            secondaryLabel = "Dismiss",
                            onSecondary = { vm.dismissScanWarning() }
                        )
                    }
                }
            }

            if (tracks.isNotEmpty()) {
                item(key = "time_of_day_hero") {
                    val favoriteTracks = remember(tracks) { tracks.filter { it.isFavorite } }
                    TimeOfDayHeroBanner(
                        tracks = tracks,
                        favorites = favoriteTracks,
                        recentOrTop = recent.ifEmpty { top },
                        onPlayMix = { label, queue ->
                            vm.snackbarMessage.value = "Playing $label (${queue.size} songs)"
                            vm.playQueue(queue, 0)
                        },
                        onPlayThrowback = { tb ->
                            vm.snackbarMessage.value = "Playing throwback: ${tb.title}"
                            vm.playQueue(listOf(tb), 0)
                        }
                    )
                }
            }

            item(key = "library_stats_summary") {
                if (showResumeInHero) {
                    val activeResume = resumeTrack!!
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(Modifier.weight(1.25f)) {
                            LibraryStatsSummaryCard(
                                trackCount = tracks.size,
                                totalDurationMs = totalLibraryMs,
                                favoriteCount = favCount,
                                todayMinutes = today,
                                streakDays = streak,
                                crashCount = unresolvedFatalCount,
                                errorCount = unresolvedErrorCount,
                                missingCount = missingCount,
                                excludedCount = excludedFolders.size,
                                hiddenFavCount = hiddenFavorites.size,
                                onOpenCrashLogs = { vm.openCrashLogs() },
                                onOpenDiagnostics = { vm.openErrorLog() },
                                onOpenMissing = {
                                    vm.showMissing.value = true
                                    vm.selectHomeTab("Songs")
                                },
                                onOpenExcluded = { vm.go(Screen.ExcludedFolders) }
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            ResumeBanner(activeResume) { vm.playQueue(listOf(activeResume), 0) }
                        }
                    }
                } else {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        LibraryStatsSummaryCard(
                            trackCount = tracks.size,
                            totalDurationMs = totalLibraryMs,
                            favoriteCount = favCount,
                            todayMinutes = today,
                            streakDays = streak,
                            crashCount = unresolvedFatalCount,
                            errorCount = unresolvedErrorCount,
                            missingCount = missingCount,
                            excludedCount = excludedFolders.size,
                            hiddenFavCount = hiddenFavorites.size,
                            onOpenCrashLogs = { vm.openCrashLogs() },
                            onOpenDiagnostics = { vm.openErrorLog() },
                            onOpenMissing = {
                                vm.showMissing.value = true
                                vm.selectHomeTab("Songs")
                            },
                            onOpenExcluded = { vm.go(Screen.ExcludedFolders) }
                        )
                    }
                }
            }

            visibleSections.forEach { key ->
                when (key) {
                    "resume" -> if (!showResumeInHero) {
                        resumeTrack?.let { r ->
                            item(key = "sec_resume") {
                                Box(Modifier.padding(horizontal = 16.dp)) {
                                    ResumeBanner(r) { vm.playQueue(listOf(r), 0) }
                                }
                            }
                        }
                    }
                "actions" -> {
                    item(key = "sec_actions") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PillButton(
                                    text = "Play All",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = {
                                        if (tracks.isNotEmpty()) {
                                            vm.playQueue(tracks, 0)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("for_you_play_all_button")
                                )
                                Button(
                                    onClick = { vm.shuffleAll() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .pressScale()
                                        .testTag("for_you_shuffle_all_button"),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Shuffle All", fontWeight = FontWeight.Bold)
                                }
                            }
                            QuickShuffleShortcutsRow(vm)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("Top Rated", Icons.Rounded.Star) { vm.go(Screen.Detail("system", "top_rated")) },
                                    Triple("Fresh Finds", Icons.Rounded.AutoAwesome) { vm.go(Screen.Detail("system", "fresh_finds")) },
                                    Triple("Forgotten Favs", Icons.Rounded.Favorite) { vm.go(Screen.Detail("system", "forgotten_favorites")) },
                                    Triple("Never Played", Icons.Rounded.PlayArrow) { vm.go(Screen.Detail("system", "never_played")) },
                                    Triple("Genres & Health", Icons.Rounded.Category) { vm.go(Screen.GenresAndMetadata) }
                                ).forEach { (label, icon, onClick) ->
                                    AssistChip(
                                        onClick = onClick,
                                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                            labelColor = MaterialTheme.colorScheme.onSurface,
                                            leadingIconContentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        border = AssistChipDefaults.assistChipBorder(
                                            enabled = true,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("for_you_mix_${label.lowercase().replace(" ", "_").replace("&", "and")}")
                                    )
                                }
                            }
                            if (pinnedShortcuts.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            "Pinned Favorites",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pinnedShortcuts.forEach { shortcut ->
                                            val icon = when (shortcut.type) {
                                                "album" -> Icons.Rounded.Album
                                                "artist" -> Icons.Rounded.Person
                                                "folder" -> Icons.Rounded.Folder
                                                else -> Icons.AutoMirrored.Rounded.PlaylistPlay
                                            }
                                            AssistChip(
                                                onClick = { vm.go(Screen.Detail(shortcut.type, shortcut.arg)) },
                                                label = { Text(shortcut.label, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                colors = AssistChipDefaults.assistChipColors(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("for_you_pinned_${shortcut.type}_${shortcut.arg}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "sec_mood_mixes") {
                        MoodQuickMixRow(
                            tracks = tracks,
                            onPlayMood = { kind, queue ->
                                vm.snackbarMessage.value = "Playing ${kind.title} mix (${queue.size} songs)"
                                vm.playQueue(queue, 0)
                            }
                        )
                    }
                    item(key = "sec_listening_modes") {
                        ListeningModesAndShortcutsSection(vm)
                    }
                }
                "widgets" -> item(key = "sec_widgets") {
                    val widgetItems = buildList {
                        add(
                            ForYouWidgetSpec(
                                title = "Today",
                                value = "$today min",
                                subtitle = if (streak > 0) "$streak day streak" else "Listening recap",
                                icon = Icons.Rounded.Headphones,
                                colors = listOf(Pulse.Violet, Pulse.Magenta),
                                onClick = { vm.go(Screen.Recap) }
                            )
                        )
                        add(
                            ForYouWidgetSpec(
                                title = "Favourites",
                                value = "$favCount songs",
                                subtitle = "Liked tracks",
                                icon = Icons.Rounded.Favorite,
                                colors = listOf(Pulse.Cyan, Pulse.Violet),
                                onClick = { vm.go(Screen.Detail("system", "favorites")) }
                            )
                        )
                        add(
                            ForYouWidgetSpec(
                                title = "Sleep timer",
                                value = sleepStatusLabel ?: "Off",
                                subtitle = if (sleepStatusLabel != null) "Active" else "Set countdown",
                                icon = Icons.Rounded.Bedtime,
                                colors = listOf(Pulse.Coral, Pulse.Pink),
                                onClick = { vm.openSleepSheet() }
                            )
                        )
                        add(
                            ForYouWidgetSpec(
                                title = "Equalizer",
                                value = "Tune sound",
                                subtitle = "5-band EQ & bass",
                                icon = Icons.Rounded.Equalizer,
                                colors = listOf(Pulse.Mint, Pulse.Cyan),
                                onClick = { vm.go(Screen.Equalizer) }
                            )
                        )
                        if (BuildConfig.NETWORK_FEATURES_INCLUDED && !offlineOnlyMode) {
                            add(
                                ForYouWidgetSpec(
                                    title = "Voice & Lyrics",
                                    value = "Transcribe",
                                    subtitle = "Audio to synced text",
                                    icon = Icons.Rounded.Mic,
                                    colors = listOf(Pulse.Coral, Pulse.Magenta),
                                    onClick = { vm.go(Screen.Transcribe) }
                                )
                            )
                            add(
                                ForYouWidgetSpec(
                                    title = "Music Studio",
                                    value = "Create Track",
                                    subtitle = "Original audio ideas",
                                    icon = Icons.Rounded.AutoAwesome,
                                    colors = listOf(Pulse.Cyan, Pulse.Violet),
                                    onClick = { vm.go(Screen.GenerateMusic) }
                                )
                            )
                        }
                    }
                    val cols = when {
                        isExtraWide && widgetItems.size == 4 -> 4
                        isWide && widgetItems.size >= 6 -> 3
                        else -> 2
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        widgetItems.chunked(cols).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                rowItems.forEach { spec ->
                                    WidgetTile(
                                        title = spec.title,
                                        value = spec.value,
                                        subtitle = spec.subtitle,
                                        icon = spec.icon,
                                        colors = spec.colors,
                                        modifier = Modifier.weight(1f),
                                        onClick = spec.onClick
                                    )
                                }
                                repeat(cols - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                "smart_tracks" -> if (discoveryBundle.smartTracks.isNotEmpty()) {
                    item(key = "sec_smart_tracks") {
                        DiscoveryCarouselSection(
                            title = "Smart Tracks",
                            badge = "Co-listen",
                            testTagPrefix = "for_you_smart_tracks",
                            items = discoveryBundle.smartTracks,
                            onPlayItem = { idx -> vm.playRecommendationQueue(discoveryBundle.smartTracks, idx, "Smart Tracks") },
                            onPlayAll = { vm.playRecommendationQueue(discoveryBundle.smartTracks, 0, "Smart Tracks") },
                            onExplain = vm::explainRecommendation
                        )
                    }
                }
                "daily_mix" -> if (discoveryBundle.dailyMix.isNotEmpty()) {
                    item(key = "sec_daily_mix") {
                        DiscoveryCarouselSection(
                            title = "Daily Mix",
                            badge = "Today",
                            testTagPrefix = "for_you_daily_mix",
                            items = discoveryBundle.dailyMix,
                            onPlayItem = { idx -> vm.playRecommendationQueue(discoveryBundle.dailyMix, idx, "Daily Mix") },
                            onPlayAll = { vm.playRecommendationQueue(discoveryBundle.dailyMix, 0, "Daily Mix") },
                            onExplain = vm::explainRecommendation
                        )
                    }
                }
                "lost_memories" -> if (discoveryBundle.lostMemories.isNotEmpty()) {
                    item(key = "sec_lost_memories") {
                        DiscoveryCarouselSection(
                            title = "Lost Memories",
                            badge = "Throwback",
                            testTagPrefix = "for_you_lost_memories",
                            items = discoveryBundle.lostMemories,
                            onPlayItem = { idx -> vm.playRecommendationQueue(discoveryBundle.lostMemories, idx, "Lost Memories") },
                            onPlayAll = { vm.playRecommendationQueue(discoveryBundle.lostMemories, 0, "Lost Memories") },
                            onExplain = vm::explainRecommendation
                        )
                    }
                }
                "underrated" -> if (discoveryBundle.underrated.isNotEmpty()) {
                    item(key = "sec_underrated") {
                        DiscoveryCarouselSection(
                            title = "Underrated Gems",
                            badge = "Hidden",
                            testTagPrefix = "for_you_underrated",
                            items = discoveryBundle.underrated,
                            onPlayItem = { idx -> vm.playRecommendationQueue(discoveryBundle.underrated, idx, "Underrated Gems") },
                            onPlayAll = { vm.playRecommendationQueue(discoveryBundle.underrated, 0, "Underrated Gems") },
                            onExplain = vm::explainRecommendation
                        )
                    }
                }
                "recent" -> if (recent.isNotEmpty()) {
                    item(key = "sec_recent_header") {
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            SectionHeader("Recently added", badge = "New", action = "Play all") {
                                vm.playQueue(recent, 0)
                            }
                        }
                    }
                    item(key = "sec_recent_list") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(
                                items = recent,
                                key = { index, t -> "recent_${index}_${t.id}" },
                                contentType = { _, _ -> "recent_track" }
                            ) { index, t ->
                                SquareCard(t, 132.dp) {
                                    vm.playQueue(recent, index)
                                }
                            }
                        }
                    }
                }
                "top_picks" -> if (top.isNotEmpty()) {
                    item(key = "sec_top_header") {
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            SectionHeader("Top picks for you")
                        }
                    }
                    item(key = "sec_top_list") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(
                                items = top,
                                key = { index, t -> "top_pick_${index}_${t.id}" },
                                contentType = { _, _ -> "top_pick_track" }
                            ) { index, t ->
                                SquareCard(t, 168.dp) {
                                    vm.playQueue(top, index)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!discoveryBundle.personalizationEnabled) {
            item(key = "sec_personalization_paused") {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    PersonalizationPausedBanner(onEnable = { vm.setPersonalizationEnabled(true) })
                }
            }
        }
        }
    }
}

private data class ForYouWidgetSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val colors: List<androidx.compose.ui.graphics.Color>,
    val onClick: () -> Unit
)
