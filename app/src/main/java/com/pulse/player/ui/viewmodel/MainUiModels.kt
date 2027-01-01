package com.pulse.player.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.pulse.player.data.db.SmartPlaylistEntity
import com.pulse.player.net.GeneratedMusicResult
import com.pulse.player.net.TranscriptionResult
import com.pulse.player.playback.Track
import java.io.File

@Immutable
sealed interface TranscriptionState {
    data object Idle : TranscriptionState
    data object Recording : TranscriptionState
    data class Transcribing(val progressText: String = "Transcribing audio & syncing lyrics…") : TranscriptionState
    data class Success(
        val result: TranscriptionResult,
        val audioFile: File?,
        val timestamp: Long = System.currentTimeMillis()
    ) : TranscriptionState
    data class Error(val message: String) : TranscriptionState
}

@Immutable
data class SnackbarActionEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

@Immutable
sealed interface MusicGenState {
    data object Idle : MusicGenState
    data class Generating(val prompt: String, val model: String) : MusicGenState
    data class Success(val result: GeneratedMusicResult, val track: Track) : MusicGenState
    data class Error(val message: String) : MusicGenState
}

@Immutable
sealed interface ArtworkGenState {
    data object Idle : ArtworkGenState
    data class Generating(val targetId: String, val label: String) : ArtworkGenState
    data class Success(val targetId: String, val modelUsed: String, val timestamp: Long = System.currentTimeMillis()) : ArtworkGenState
    data class Error(val targetId: String, val message: String) : ArtworkGenState
}

enum class SortField(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DATE_ADDED("Date Added"),
    DURATION("Duration"),
    RATING("Rating")
}

enum class EntitySortMode(val label: String) {
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    COUNT_DESC("Most Songs")
}

enum class SearchScope(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    FOLDERS("Folders"),
    FAVORITES("Favourites")
}

@Immutable
data class LibraryFilterState(
    val favoritesOnly: Boolean = false,
    val hiResOnly: Boolean = false,
    val longOnly: Boolean = false,
    val shortOnly: Boolean = false,
    val unplayedOnly: Boolean = false,
    val topRatedOnly: Boolean = false,
    val recentOnly: Boolean = false,
    val withNotesOnly: Boolean = false
) {
    val activeCount: Int
        get() = listOf(
            favoritesOnly,
            hiResOnly,
            longOnly,
            shortOnly,
            unplayedOnly,
            topRatedOnly,
            recentOnly,
            withNotesOnly
        ).count { it }
}

@Immutable
data class SmartPlaylistBuilderTarget(
    val existing: SmartPlaylistEntity? = null
)

@Immutable
data class RecycledTrackItem(
    val track: Track,
    val trashedAtMs: Long,
    val sizeBytes: Long,
    val sourceType: String,
    val bitrate: Int,
    val sampleRate: Int
)
