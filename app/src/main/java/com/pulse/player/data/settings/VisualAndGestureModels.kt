package com.pulse.player.data.settings

enum class VisualizerStyle(
    val id: String,
    val label: String,
    val description: String
) {
    BARS("bars", "Bars", "Classic vertical EQ energy bars"),
    WAVE("wave", "Wave", "Flowing audio-reactive waveform ribbon"),
    CIRCLE("circle", "Circle", "Radial spectrum burst ring"),
    DOTS("dots", "Dots", "Crisp LED dot-matrix equalizer");

    companion object {
        fun fromId(raw: String?): VisualizerStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BARS

        fun next(current: VisualizerStyle): VisualizerStyle {
            val all = entries
            return all[(all.indexOf(current) + 1) % all.size]
        }
    }
}

enum class TrackSwipeAction(
    val id: String,
    val label: String,
    val description: String
) {
    PLAY_NEXT("play_next", "Play Next", "Insert track right after current song"),
    ADD_TO_QUEUE("add_to_queue", "Add to Queue", "Append track to end of queue"),
    TOGGLE_FAVORITE("toggle_favorite", "Toggle Favourite", "Add or remove from favourites"),
    ADD_TO_PLAYLIST("add_to_playlist", "Add to Playlist", "Open playlist picker sheet"),
    NONE("none", "Off", "Disable swipe action");

    companion object {
        fun fromId(raw: String?, default: TrackSwipeAction): TrackSwipeAction =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: default
    }
}

enum class ArtworkGestureAction(
    val id: String,
    val label: String,
    val description: String
) {
    NONE("none", "Off", "No action"),
    PLAY_PAUSE("play_pause", "Play / Pause", "Toggle playback"),
    TOGGLE_LYRICS("toggle_lyrics", "Show / Hide Lyrics", "Switch between artwork and lyrics"),
    AUDIO_CONTROLS("audio_controls", "Audio Controls", "Open speed, pitch & A-B loop controls"),
    SONG_DETAILS("song_details", "Song Details", "Inspect audio format & metadata"),
    TOGGLE_FAVORITE("toggle_favorite", "Toggle Favourite", "Heart or unheart current track"),
    OPEN_QUEUE("open_queue", "Open Queue", "Show upcoming playback queue");

    companion object {
        fun fromId(raw: String?, default: ArtworkGestureAction): ArtworkGestureAction =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: default
    }
}

object VisualMotionPolicy {
    fun isVisualizerMotionAllowed(
        enabled: Boolean,
        reducedMotion: Boolean,
        powerSaveMode: Boolean,
        animationIntensity: Int
    ): Boolean = enabled && !reducedMotion && !powerSaveMode && animationIntensity > 0

    fun isPartyModeActive(
        partyModeEnabled: Boolean,
        isPlaying: Boolean,
        reducedMotion: Boolean,
        powerSaveMode: Boolean,
        animationIntensity: Int
    ): Boolean = partyModeEnabled && isPlaying && !reducedMotion && !powerSaveMode && animationIntensity > 0

    fun durationScaleForIntensity(
        animationIntensity: Int,
        reducedMotion: Boolean,
        powerSaveMode: Boolean
    ): Float = when {
        reducedMotion || powerSaveMode || animationIntensity <= 0 -> 0f
        animationIntensity == 1 -> 1.65f
        else -> 1f
    }

    fun amplitudeScaleForIntensity(
        animationIntensity: Int,
        reducedMotion: Boolean,
        powerSaveMode: Boolean
    ): Float = when {
        reducedMotion || powerSaveMode || animationIntensity <= 0 -> 0f
        animationIntensity == 1 -> 0.55f
        else -> 1f
    }
}
