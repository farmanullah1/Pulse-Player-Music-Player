package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.ArtworkGenState
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.viewmodel.MusicGenState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenerateMusicScreen(vm: MainViewModel) {
    BackHandler { vm.back() }

    val genState by vm.musicGenState.collectAsStateWithLifecycle()
    val artworkGenState by vm.artworkGenState.collectAsStateWithLifecycle()
    val allTracks by vm.tracks.collectAsStateWithLifecycle()
    val aiTracks = remember(allTracks) {
        allTracks.filter { it.artist.contains("Lyria", ignoreCase = true) || it.album.contains("AI Generated", ignoreCase = true) }
    }

    var selectedModel by remember { mutableStateOf("lyria-3-clip-preview") }
    var promptText by remember { mutableStateOf("") }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var tempApiKey by remember { mutableStateOf("") }

    val inspirations = listOf(
        "Synthwave 80s neon bassline with retro electronic drums",
        "Lo-Fi chill hip-hop beat with rainy piano melody",
        "Cinematic orchestral soundtrack with epic percussion",
        "Acoustic warm folk guitar fingerpicking with soft strings",
        "Funky slap bass groove with 70s disco rhythm",
        "Dark ambient cyberpunk drone with futuristic synthesizers"
    )

    val bottomInset = LocalBottomOverlayPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PulseTopBar(
            title = "Music Studio",
            subtitle = "Compose original tracks & Nano Banana cover art",
            onBack = { vm.back() },
            backTestTag = "gen_music_back_button",
            actions = {
                IconButton(
                    onClick = { showApiKeyDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gen_music_api_key_button")
                ) {
                    Icon(
                        Icons.Rounded.Key,
                        contentDescription = "Configure API Key",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                StudioHeroBannerCard(
                    title = "Lyria & Nano Banana Studio",
                    subtitle = "Compose bespoke audio ideas paired with matching studio cover artwork"
                )
            }

            item {
                MusicLengthSelectorCard(
                    selectedModel = selectedModel,
                    onSelectModel = { selectedModel = it }
                )
            }

            item {
                MusicPromptStudioCard(
                    promptText = promptText,
                    inspirations = inspirations,
                    isGenerating = genState is MusicGenState.Generating,
                    onPromptChange = { promptText = it },
                    onGenerate = {
                        if (promptText.isBlank()) {
                            vm.snackbarMessage.value = "Enter a music prompt first"
                        } else {
                            vm.generateMusic(promptText, selectedModel)
                        }
                    }
                )
            }

            when (val s = genState) {
                is MusicGenState.Generating -> {
                    item { MusicGeneratingCard(model = s.model) }
                }
                is MusicGenState.Error -> {
                    item {
                        MusicGenerationErrorCard(
                            message = s.message,
                            onCheckApiKey = { showApiKeyDialog = true },
                            onDismiss = { vm.resetMusicGenState() }
                        )
                    }
                }
                is MusicGenState.Success -> {
                    item {
                        val generatingArt = artworkGenState is ArtworkGenState.Generating &&
                            (artworkGenState as ArtworkGenState.Generating).targetId == s.track.id
                        MusicGenerationSuccessCard(
                            state = s,
                            generatingCoverArt = generatingArt,
                            onGenerateCoverArt = {
                                vm.generateTrackCoverArt(
                                    track = s.track,
                                    customPrompt = "Square album cover artwork inspired by: ${s.result.prompt}. Atmospheric hi-fi editorial visual, dark obsidian and luminous studio lighting, no text."
                                ) { ok ->
                                    vm.snackbarMessage.value = if (ok) "Cover art generated" else "Cover art generation failed"
                                }
                            },
                            onPlay = { vm.playQueue(listOf(s.track), 0) },
                            onAddToPlaylist = { vm.openAddToPlaylist(s.track) },
                            onShareError = { vm.snackbarMessage.value = it }
                        )
                    }
                }
                else -> Unit
            }

            if (aiTracks.isNotEmpty()) {
                item {
                    Text(
                        "Your Studio Creations (${aiTracks.size})",
                        style = MaterialTheme.typography.titleMedium.merge(TabularMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(aiTracks, key = { it.id }) { track ->
                    GeneratedTrackHistoryCard(
                        track = track,
                        onPlay = { vm.playQueue(listOf(track), 0) }
                    )
                }
            }
        }
    }

    if (showApiKeyDialog) {
        StudioApiKeyDialog(
            title = "Music Studio API Key",
            subtitle = "Set your personal API key in Pulse Settings to generate music.",
            apiKey = tempApiKey,
            onApiKeyChange = { tempApiKey = it },
            onDismiss = { showApiKeyDialog = false },
            onSave = {
                if (tempApiKey.isNotBlank()) {
                    vm.setGeminiApiKey(tempApiKey)
                    vm.snackbarMessage.value = "API key saved"
                }
                showApiKeyDialog = false
            }
        )
    }
}
