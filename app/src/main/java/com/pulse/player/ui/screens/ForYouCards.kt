package com.pulse.player.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.pulse.player.ui.components.AsyncDrawableBanner
import com.pulse.player.ui.components.glassBorderBrush
import com.pulse.player.ui.components.glassTopSheen
import com.pulse.player.ui.components.subtleFilmGrain
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulse.player.R
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.components.pressScale
import com.pulse.player.ui.theme.LocalDarkTheme
import com.pulse.player.ui.theme.Pulse
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LibraryStatsSummaryCard(
    trackCount: Int,
    totalDurationMs: Long,
    favoriteCount: Int,
    todayMinutes: Int,
    streakDays: Int,
    crashCount: Int,
    errorCount: Int,
    missingCount: Int,
    excludedCount: Int,
    hiddenFavCount: Int,
    onOpenCrashLogs: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenMissing: () -> Unit,
    onOpenExcluded: () -> Unit
) {
    val totalMin = (totalDurationMs / 60_000L).coerceAtLeast(0L)
    val hrs = totalMin / 60L
    val mins = totalMin % 60L
    val durationLabel = if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
    val hasHealthAlerts = crashCount > 0 || errorCount > 0 || missingCount > 0 || excludedCount > 0 || hiddenFavCount > 0

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val dark = LocalDarkTheme.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, glassBorderBrush(accent = primary, accentWeight = 0.36f)),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .subtleFilmGrain(alpha = 0.08f)
                .glassTopSheen(strength = 0.9f)
        ) {
            AsyncDrawableBanner(
                resId = R.drawable.img_for_you_banner_1797418241381,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (dark) 0.16f else 0.08f,
                targetPx = 768,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        remember(primary, secondary, dark) {
                            Brush.horizontalGradient(
                                listOf(
                                    primary.copy(alpha = if (dark) 0.12f else 0.07f),
                                    Color.Transparent,
                                    secondary.copy(alpha = 0.07f)
                                )
                            )
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatPill(label = "Library", value = "$trackCount", sub = durationLabel, modifier = Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(34.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)))
                StatPill(label = "Favourites", value = "$favoriteCount", sub = "saved", modifier = Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(34.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)))
                StatPill(
                    label = "Today",
                    value = "${todayMinutes}m",
                    sub = if (streakDays > 0) "$streakDays day streak" else "local play",
                    modifier = Modifier.weight(1f)
                )
            }
            if (hasHealthAlerts) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (crashCount > 0) {
                        AssistChip(
                            onClick = onOpenCrashLogs,
                            label = { Text("$crashCount Crash Log${if (crashCount == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall.merge(TabularMono)) },
                            leadingIcon = { Icon(Icons.Rounded.BugReport, null, Modifier.size(16.dp)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                labelColor = MaterialTheme.colorScheme.onErrorContainer,
                                leadingIconContentColor = MaterialTheme.colorScheme.error
                            ),
                            border = null,
                            modifier = Modifier.testTag("health_crash_chip")
                        )
                    }
                    if (errorCount > 0) {
                        AssistChip(
                            onClick = onOpenDiagnostics,
                            label = { Text("$errorCount Alert${if (errorCount == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall.merge(TabularMono)) },
                            leadingIcon = { Icon(Icons.Rounded.Warning, null, Modifier.size(16.dp)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                leadingIconContentColor = Pulse.Coral
                            ),
                            border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("health_errors_chip")
                        )
                    }
                    if (missingCount > 0) {
                        AssistChip(
                            onClick = onOpenMissing,
                            label = { Text("$missingCount Missing", style = MaterialTheme.typography.labelSmall.merge(TabularMono)) },
                            leadingIcon = { Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(16.dp)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                leadingIconContentColor = MaterialTheme.colorScheme.primary
                            ),
                            border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("health_missing_chip")
                        )
                    }
                    if (excludedCount > 0 || hiddenFavCount > 0) {
                        val exclText = if (hiddenFavCount > 0) {
                            "$excludedCount Excluded · $hiddenFavCount Fav Hidden"
                        } else {
                            "$excludedCount Excluded"
                        }
                        AssistChip(
                            onClick = onOpenExcluded,
                            label = { Text(exclText, style = MaterialTheme.typography.labelSmall.merge(TabularMono)) },
                            leadingIcon = { Icon(Icons.Rounded.FolderOff, null, Modifier.size(16.dp)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                leadingIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("health_excluded_chip")
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.merge(TabularMono),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall.merge(TabularMono),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun QuickShuffleShortcutsRow(vm: MainViewModel) {
    val chipColors = AssistChipDefaults.assistChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        labelColor = MaterialTheme.colorScheme.onSurface,
        leadingIconContentColor = MaterialTheme.colorScheme.primary
    )
    val chipBorder = AssistChipDefaults.assistChipBorder(
        enabled = true,
        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssistChip(
            onClick = { vm.shuffleFavorites() },
            label = { Text("Shuffle Favourites") },
            leadingIcon = { Icon(Icons.Rounded.Favorite, null, Modifier.size(16.dp)) },
            colors = chipColors,
            border = chipBorder
        )
        AssistChip(
            onClick = { vm.shuffleUnplayed() },
            label = { Text("Unplayed Mix") },
            leadingIcon = { Icon(Icons.Rounded.HourglassEmpty, null, Modifier.size(16.dp)) },
            colors = chipColors,
            border = chipBorder
        )
        AssistChip(
            onClick = { vm.shuffleRecentlyAdded() },
            label = { Text("Recently Added") },
            leadingIcon = { Icon(Icons.Rounded.LibraryAdd, null, Modifier.size(16.dp)) },
            colors = chipColors,
            border = chipBorder
        )
        AssistChip(
            onClick = { vm.shuffleSurpriseMix() },
            label = { Text("Surprise Mix") },
            leadingIcon = { Icon(Icons.Rounded.Casino, null, Modifier.size(16.dp)) },
            colors = chipColors,
            border = chipBorder,
            modifier = Modifier.testTag("for_you_surprise_mix_chip")
        )
    }
}

@Composable
fun ResumeBanner(track: Track, onPlay: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val shape = remember { RoundedCornerShape(22.dp) }
    val bgBrush = remember(primary, secondary) {
        Brush.horizontalGradient(
            listOf(primary.copy(alpha = 0.12f), secondary.copy(alpha = 0.05f), Color.Transparent)
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .glassTopSheen(strength = 0.7f)
            .background(bgBrush)
            .border(
                BorderStroke(1.dp, glassBorderBrush(accent = primary, accentWeight = 0.32f)),
                shape
            )
            .pressScale()
            .clickable(onClick = onPlay)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Artwork(track.uri, 56.dp, radius = 14.dp, px = 160)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "CONTINUE LISTENING",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
                Text(
                    text = track.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = track.artist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(primary, secondary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${track.title}",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyLibraryCard(
    vm: MainViewModel,
    scanning: Boolean = false,
    foundCount: Int = 0,
    audioPermissionDenied: Boolean = false,
    onRequestPermission: (() -> Unit)? = null,
    bottomPad: Dp = 24.dp
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        vm.setAudioPermissionDenied(!isGranted)
        if (isGranted) vm.scan()
    }
    val safLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            vm.addSafFolder(uri)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = bottomPad.coerceAtLeast(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    RoundedCornerShape(24.dp)
                )
                .padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        RoundedCornerShape(18.dp)
                    )
            ) {
                AsyncDrawableBanner(
                    resId = R.drawable.img_empty_library_1797418238570,
                    contentDescription = "Empty music library illustration",
                    contentScale = ContentScale.Crop,
                    targetPx = 768,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f))
                            )
                        )
                )
            }
            Text(
                text = when {
                    scanning -> "Scanning your music library…"
                    audioPermissionDenied -> "Audio permission needed"
                    else -> "Your music library is empty"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (scanning) {
                    if (foundCount > 0) "Found $foundCount tracks so far. Pulse Music Player is still checking your storage." else "Pulse Music Player is checking your storage. This can take a moment on a large library."
                } else {
                    "Pulse Music Player plays local audio stored on your phone or SD card. Grant audio access or choose a Music folder to begin."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (scanning) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { vm.seedSampleTrack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("empty_sample_button"),
                shape = CircleShape,
                enabled = !scanning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text("Load Sample Music (12 Songs)", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    if (onRequestPermission != null) {
                        onRequestPermission()
                    } else {
                        val perm = if (Build.VERSION.SDK_INT >= 33) {
                            android.Manifest.permission.READ_MEDIA_AUDIO
                        } else {
                            android.Manifest.permission.READ_EXTERNAL_STORAGE
                        }
                        permissionLauncher.launch(perm)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("empty_scan_button"),
                shape = CircleShape,
                enabled = !scanning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(Icons.Rounded.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text("Scan Music Library", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { safLauncher.launch(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("empty_folder_button"),
                shape = CircleShape,
                enabled = !scanning
            ) {
                Icon(Icons.Rounded.FolderOpen, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Choose Music Folder", color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
