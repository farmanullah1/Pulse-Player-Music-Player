package com.pulse.player.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.R
import com.pulse.player.data.scan.audioPermission
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.ui.components.AsyncDrawableBanner
import com.pulse.player.ui.components.glassBorderBrush
import com.pulse.player.ui.components.glassTopSheen
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
fun OnboardingOverlay(vm: MainViewModel) {
    val ctx = LocalContext.current
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()

    var step by remember { mutableIntStateOf(0) }
    BackHandler(enabled = step > 0) { step -= 1 }
    val audioPerm = remember { audioPermission() }
    var audioGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, audioPerm) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        audioGranted = granted
        vm.setAudioPermissionDenied(!granted)
        if (granted) {
            vm.scan()
            step = 2
        }
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            vm.addSafFolder(uri)
        }
    }

    fun finishOnboarding() {
        vm.setOnboardingCompleted(true)
        if (audioGranted && tracks.isEmpty() && !scanning) {
            vm.scan()
        }
    }

    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_overlay"),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 680.dp && maxWidth > maxHeight
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1040.dp)
                        .padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OnboardingHeroArtwork(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )
                            Text(
                                text = "Step ${step + 1} of 3",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { (step + 1) / 3f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                finishOnboarding()
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("onboarding_skip_button")
                        ) {
                            Text("Skip setup")
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        ) {
                            AnimatedContent(
                                targetState = step,
                                transitionSpec = {
                                    if (reducedMotion) {
                                        fadeIn() togetherWith fadeOut()
                                    } else {
                                        val dir = if (targetState > initialState) 1 else -1
                                        (slideInHorizontally { it / 5 * dir } + fadeIn()) togetherWith
                                            (slideOutHorizontally { -it / 5 * dir } + fadeOut())
                                    }
                                },
                                label = "onboarding_step_wide"
                            ) { currentStep ->
                                when (currentStep) {
                                    0 -> WelcomeStep(
                                        themeMode = themeMode,
                                        showHero = false,
                                        onSelectTheme = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.setThemeMode(it)
                                        }
                                    )
                                    1 -> PermissionStep(
                                        audioGranted = audioGranted,
                                        onRequestPermission = { permLauncher.launch(audioPerm) },
                                        onPickSafFolder = { safFolderLauncher.launch(null) }
                                    )
                                    else -> ScanReadyStep(
                                        scanning = scanning,
                                        trackCount = tracks.size,
                                        audioGranted = audioGranted,
                                        onScanNow = { vm.scan() },
                                        onPickSafFolder = { safFolderLauncher.launch(null) }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (step > 0) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        step -= 1
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("onboarding_back_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Back")
                                }
                            }
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (step < 2) step += 1 else finishOnboarding()
                                },
                                modifier = Modifier
                                    .weight(if (step > 0) 1.5f else 1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("onboarding_next_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(
                                    text = when (step) {
                                        0 -> "Continue"
                                        1 -> if (audioGranted) "Continue" else "Continue Without Audio"
                                        else -> "Start Listening"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Step ${step + 1} of 3",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                finishOnboarding()
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("onboarding_skip_button")
                        ) {
                            Text("Skip")
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (step + 1) / 3f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )

                    Spacer(Modifier.height(20.dp))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        AnimatedContent(
                            targetState = step,
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn() togetherWith fadeOut()
                                } else {
                                    val dir = if (targetState > initialState) 1 else -1
                                    (slideInHorizontally { it / 5 * dir } + fadeIn()) togetherWith
                                        (slideOutHorizontally { -it / 5 * dir } + fadeOut())
                                }
                            },
                            label = "onboarding_step"
                        ) { currentStep ->
                            when (currentStep) {
                                0 -> WelcomeStep(
                                    themeMode = themeMode,
                                    showHero = true,
                                    onSelectTheme = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.setThemeMode(it)
                                    }
                                )
                            1 -> PermissionStep(
                                audioGranted = audioGranted,
                                onRequestPermission = { permLauncher.launch(audioPerm) },
                                onPickSafFolder = { safFolderLauncher.launch(null) }
                            )
                            else -> ScanReadyStep(
                                scanning = scanning,
                                trackCount = tracks.size,
                                audioGranted = audioGranted,
                                onScanNow = { vm.scan() },
                                onPickSafFolder = { safFolderLauncher.launch(null) }
                            )
                        }
                    }
                }

                    Spacer(Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (step > 0) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    step -= 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("onboarding_back_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Back")
                            }
                        }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (step < 2) {
                                    step += 1
                                } else {
                                    finishOnboarding()
                                }
                            },
                            modifier = Modifier
                                .weight(if (step > 0) 1.5f else 1f)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_next_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(
                                text = when (step) {
                                    0 -> "Continue"
                                    1 -> if (audioGranted) "Continue" else "Continue Without Audio"
                                    else -> "Start Listening"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingHeroArtwork(modifier: Modifier = Modifier) {
    val shape = remember { RoundedCornerShape(22.dp) }
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .clip(shape)
            .glassTopSheen(strength = 0.7f)
            .border(1.dp, glassBorderBrush(accent = primary, accentWeight = 0.38f), shape)
    ) {
        AsyncDrawableBanner(
            resId = R.drawable.img_onboarding_hero_1797418239589,
            contentDescription = "Pulse Music Player acoustic studio artwork",
            contentScale = ContentScale.Crop,
            targetPx = 768,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.60f)
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "STUDIO AUDIO ENGINE",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun WelcomeStep(
    themeMode: ThemeMode,
    showHero: Boolean,
    onSelectTheme: (ThemeMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (showHero) {
            OnboardingHeroArtwork(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )
        }
        Text(
            text = "Welcome to Pulse Music Player",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "A high-craft offline audio engine built for lossless playback, smart mixes, and deep customization.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OnboardingFeaturePill(Icons.Rounded.Tune, "5-Band EQ & Per-Device DSP", "Auto-switches sound profiles for Bluetooth, USB DAC, or speakers.")
        OnboardingFeaturePill(Icons.Rounded.AutoAwesome, "Smart Mixes & Spectrum", "Live 24-band audio visualizer and similarity radio mixes.")

        Text(
            text = "Choose your theme",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                ThemeMode.DARK to "Dark",
                ThemeMode.AMOLED to "AMOLED",
                ThemeMode.LIGHT to "Light",
                ThemeMode.SYSTEM to "System"
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = themeMode == mode,
                    onClick = { onSelectTheme(mode) },
                    label = { Text(label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_theme_${mode.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun PermissionStep(
    audioGranted: Boolean,
    onRequestPermission: () -> Unit,
    onPickSafFolder: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(64.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(14.dp)
            )
        }
        Text(
            text = "Access Your Music Library",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Pulse reads local audio metadata and album artwork on your device to organize songs, folders, and smart playlists.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (audioGranted) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Audio permission granted", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        } else {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_grant_permission_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Grant Audio Permission", fontWeight = FontWeight.Bold)
            }
        }

        OutlinedButton(
            onClick = onPickSafFolder,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("onboarding_pick_folder_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Or Choose a Specific Folder")
        }
    }
}

@Composable
private fun ScanReadyStep(
    scanning: Boolean,
    trackCount: Int,
    audioGranted: Boolean,
    onScanNow: () -> Unit,
    onPickSafFolder: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = if (trackCount > 0) "$trackCount Songs Ready" else "Ready to Scan",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = when {
                scanning -> "Scanning folders and indexing album art, ReplayGain, and genres..."
                trackCount > 0 -> "Your library is indexed and ready. You can add extra storage folders anytime from Settings."
                audioGranted -> "Tap Scan Library below to index your local tracks."
                else -> "You can link a folder now or grant permission later in Settings."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (scanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
            Button(
                onClick = onScanNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_scan_now_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (trackCount > 0) "Rescan Library" else "Scan Library Now", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onPickSafFolder,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_step3_pick_folder_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Extra Folder")
            }
        }
    }
}

@Composable
private fun OnboardingFeaturePill(icon: ImageVector, title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
