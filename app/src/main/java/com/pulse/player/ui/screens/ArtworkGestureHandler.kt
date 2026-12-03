package com.pulse.player.ui.screens

import com.pulse.player.data.settings.ArtworkGestureAction
import com.pulse.player.ui.viewmodel.MainViewModel

internal fun performArtworkGestureAction(
    action: ArtworkGestureAction,
    vm: MainViewModel,
    wasPlaying: Boolean,
    wasFavorite: Boolean,
    onToggleLyrics: () -> Unit
): String? = when (action) {
    ArtworkGestureAction.NONE -> null
    ArtworkGestureAction.PLAY_PAUSE -> {
        vm.player.togglePlay()
        if (wasPlaying) "Paused" else "Playing"
    }
    ArtworkGestureAction.TOGGLE_LYRICS -> {
        onToggleLyrics()
        null
    }
    ArtworkGestureAction.AUDIO_CONTROLS -> {
        vm.openAudioControls()
        null
    }
    ArtworkGestureAction.SONG_DETAILS -> {
        val current = vm.currentPlayingTrack()
        if (current != null) {
            vm.songDetailsTrack.value = current
        } else {
            vm.snackbarMessage.value = "No track active to inspect"
        }
        null
    }
    ArtworkGestureAction.TOGGLE_FAVORITE -> {
        vm.toggleFavoriteCurrent()
        if (!wasFavorite) "Favourited" else "Unfavourited"
    }
    ArtworkGestureAction.OPEN_QUEUE -> {
        vm.openQueue()
        null
    }
}
