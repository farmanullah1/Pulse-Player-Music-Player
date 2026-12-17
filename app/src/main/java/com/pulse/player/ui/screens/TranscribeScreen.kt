package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.LocalBottomOverlayPadding
import com.pulse.player.ui.components.PulseTopBar
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.viewmodel.TranscriptionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranscribeScreen(vm: MainViewModel) {
    BackHandler { vm.back() }

    val state by vm.transcriptionState.collectAsStateWithLifecycle()
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val currentTrackState by vm.player.state.collectAsStateWithLifecycle()

    var customPrompt by remember { mutableStateOf("") }
    var showTrackPicker by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var tempApiKey by remember { mutableStateOf("") }

    val bottomInset = LocalBottomOverlayPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PulseTopBar(
            title = "Audio & Lyrics Transcribe",
            subtitle = "Convert local audio tracks into synced lyrics",
            onBack = { vm.back() },
            backTestTag = "transcribe_back_button",
            actions = {
                IconButton(
                    onClick = { showApiKeyDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("transcribe_api_key_button")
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
                    title = "Audio & Lyrics Studio",
                    subtitle = "Extract clean or timestamped LRC lyrics from local tracks"
                )
            }

            item { TranscribeIntroCard(onPickTrack = { showTrackPicker = true }) }

            item {
                TranscribeGuidanceCard(
                    customPrompt = customPrompt,
                    onPromptChange = { customPrompt = it }
                )
            }

            when (val s = state) {
                is TranscriptionState.Transcribing -> {
                    item { TranscribingProgressCard(progressText = s.progressText) }
                }
                is TranscriptionState.Error -> {
                    item {
                        TranscriptionErrorCard(
                            message = s.message,
                            onCheckApiKey = { showApiKeyDialog = true },
                            onDismiss = { vm.resetTranscriptionState() }
                        )
                    }
                }
                is TranscriptionState.Success -> {
                    item {
                        TranscriptionSuccessCard(
                            state = s,
                            onSaveLyrics = {
                                val targetId = currentTrackState.mediaId ?: tracks.firstOrNull()?.id
                                if (targetId != null) {
                                    val saved = vm.saveLyricsForTrack(targetId, s.result.text)
                                    vm.snackbarMessage.value = if (saved) {
                                        "Saved lyrics for current track"
                                    } else {
                                        "Couldn't save lyrics"
                                    }
                                } else {
                                    vm.snackbarMessage.value = "Play or select a track first"
                                }
                            },
                            onFeedback = { vm.snackbarMessage.value = it }
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    if (showTrackPicker) {
        TranscribeTrackPickerDialog(
            tracks = tracks,
            onPickTrack = { track ->
                showTrackPicker = false
                vm.transcribeTrack(track, customPrompt)
            },
            onDismiss = { showTrackPicker = false }
        )
    }

    if (showApiKeyDialog) {
        StudioApiKeyDialog(
            title = "Transcription API Key",
            subtitle = "Set your personal API key in Pulse Settings to enable cloud lyrics transcription.",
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
