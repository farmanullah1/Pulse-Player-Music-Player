package com.pulse.player.ui.buttons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.ui.theme.LocalPulseTokens

/** 9. Symmetric: exactly mirrored — [shuffle | prev] PLAY [next | repeat] with fav+more centered */
@Composable
internal fun SymmetricArrangement(a: PlaybackActions) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryButton(Icons.Rounded.Shuffle, "Shuffle", a.onShuffle, active = a.isShuffled)
            TransportButton(Icons.Rounded.SkipPrevious, "Previous", a.onPrevious)
            PlayPauseButton(a.isPlaying, a.onPlayPause)
            TransportButton(Icons.Rounded.SkipNext, "Next", a.onNext)
            RepeatButton(a.repeatMode, a.onRepeat)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            SecondaryButton(if (a.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favourite", a.onFavorite, active = a.isFavorite)
            Spacer(Modifier.width(24.dp))
            SecondaryButton(Icons.Rounded.MoreHoriz, "More options", a.onMore)
        }
    }
}

/** 10. Asymmetric: large PLAY on left, controls on right */
@Composable
internal fun AsymmetricArrangement(a: PlaybackActions) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayPauseButton(a.isPlaying, a.onPlayPause, size = 80.dp)
        Spacer(Modifier.width(16.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TransportButton(Icons.Rounded.SkipPrevious, "Previous", a.onPrevious)
                TransportButton(Icons.Rounded.SkipNext, "Next", a.onNext)
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SecondaryButton(Icons.Rounded.Shuffle, "Shuffle", a.onShuffle, active = a.isShuffled)
                RepeatButton(a.repeatMode, a.onRepeat)
                SecondaryButton(if (a.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favourite", a.onFavorite, active = a.isFavorite)
                SecondaryButton(Icons.Rounded.MoreHoriz, "More options", a.onMore)
            }
        }
    }
}

/** 11. Two Row: row 1 = transport, row 2 = secondary actions */
@Composable
internal fun TwoRowArrangement(a: PlaybackActions) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransportButton(Icons.Rounded.SkipPrevious, "Previous", a.onPrevious)
            PlayPauseButton(a.isPlaying, a.onPlayPause, size = 72.dp)
            TransportButton(Icons.Rounded.SkipNext, "Next", a.onNext)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryButton(Icons.Rounded.Shuffle, "Shuffle", a.onShuffle, active = a.isShuffled)
            SecondaryButton(if (a.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favourite", a.onFavorite, active = a.isFavorite)
            RepeatButton(a.repeatMode, a.onRepeat)
            SecondaryButton(Icons.Rounded.MoreHoriz, "More options", a.onMore)
        }
    }
}

/** 12. Radial Inspired: circular feel with accessible left/right transport */
@Composable
internal fun RadialInspiredArrangement(a: PlaybackActions) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SecondaryButton(Icons.Rounded.Shuffle, "Shuffle", a.onShuffle, active = a.isShuffled)
            RepeatButton(a.repeatMode, a.onRepeat)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransportButton(Icons.Rounded.SkipPrevious, "Previous", a.onPrevious, modifier = Modifier.size(52.dp))
            PlayPauseButton(a.isPlaying, a.onPlayPause, size = 88.dp)
            TransportButton(Icons.Rounded.SkipNext, "Next", a.onNext, modifier = Modifier.size(52.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SecondaryButton(if (a.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favourite", a.onFavorite, active = a.isFavorite)
            SecondaryButton(Icons.Rounded.MoreHoriz, "More options", a.onMore)
        }
    }
}

/** 13. Thumb Zone: everything in the bottom area for easy one-handed access */
@Composable
internal fun ThumbZoneArrangement(a: PlaybackActions) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryButton(Icons.Rounded.Shuffle, "Shuffle", a.onShuffle, active = a.isShuffled)
            RepeatButton(a.repeatMode, a.onRepeat)
            SecondaryButton(Icons.Rounded.MoreHoriz, "More options", a.onMore)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryButton(
                if (a.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                "Favourite",
                a.onFavorite,
                active = a.isFavorite
            )
            TransportButton(Icons.Rounded.SkipPrevious, "Previous", a.onPrevious, modifier = Modifier.size(52.dp))
            PlayPauseButton(a.isPlaying, a.onPlayPause, size = 80.dp)
            TransportButton(Icons.Rounded.SkipNext, "Next", a.onNext, modifier = Modifier.size(52.dp))
            IconButton(onClick = a.onQueue, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", tint = LocalPulseTokens.current.textSecondary)
            }
        }
    }
}

/** 14. Side Rail: vertical/edge rail styling for wide screens & landscape */
@Composable
internal fun SideRailArrangement(a: PlaybackActions) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(Icons.Rounded.Shuffle, "Shuffle", a.onShuffle, active = a.isShuffled)
            SecondaryButton(
                if (a.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                "Favourite",
                a.onFavorite,
                active = a.isFavorite
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransportButton(Icons.Rounded.SkipPrevious, "Previous", a.onPrevious, modifier = Modifier.size(52.dp))
            PlayPauseButton(a.isPlaying, a.onPlayPause, size = 76.dp)
            TransportButton(Icons.Rounded.SkipNext, "Next", a.onNext, modifier = Modifier.size(52.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RepeatButton(a.repeatMode, a.onRepeat)
            SecondaryButton(Icons.Rounded.MoreHoriz, "More options", a.onMore)
        }
    }
}

/** 15. Chips: interactive labelled chips plus large central play button */
@Composable
internal fun ChipsArrangement(a: PlaybackActions) {
    val tokens = LocalPulseTokens.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = a.onShuffle,
                shape = CircleShape,
                color = if (a.isShuffled) tokens.accent.copy(alpha = 0.2f) else tokens.bgCard,
                contentColor = if (a.isShuffled) tokens.accent else tokens.textPrimary,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Shuffle", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Surface(
                onClick = a.onFavorite,
                shape = CircleShape,
                color = if (a.isFavorite) tokens.accent.copy(alpha = 0.2f) else tokens.bgCard,
                contentColor = if (a.isFavorite) tokens.accent else tokens.textPrimary,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (a.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Like", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Surface(
                onClick = a.onRepeat,
                shape = CircleShape,
                color = if (a.repeatMode != 0) tokens.accent.copy(alpha = 0.2f) else tokens.bgCard,
                contentColor = if (a.repeatMode != 0) tokens.accent else tokens.textPrimary,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (a.repeatMode == 2) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Repeat", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransportButton(Icons.Rounded.SkipPrevious, "Previous", a.onPrevious, modifier = Modifier.size(52.dp))
            PlayPauseButton(a.isPlaying, a.onPlayPause, size = 80.dp)
            TransportButton(Icons.Rounded.SkipNext, "Next", a.onNext, modifier = Modifier.size(52.dp))
        }
    }
}

/** 8. Floating: elevated/shadowed central PLAY */
@Composable
internal fun FloatingArrangement(a: PlaybackActions) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryButton(Icons.Rounded.Shuffle, "Shuffle", a.onShuffle, active = a.isShuffled)
            TransportButton(Icons.Rounded.SkipPrevious, "Previous", a.onPrevious)
            Box(modifier = Modifier.shadow(8.dp, CircleShape)) {
                PlayPauseButton(a.isPlaying, a.onPlayPause, size = 80.dp)
            }
            TransportButton(Icons.Rounded.SkipNext, "Next", a.onNext)
            RepeatButton(a.repeatMode, a.onRepeat)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            SecondaryButton(if (a.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favourite", a.onFavorite, active = a.isFavorite)
            SecondaryButton(Icons.Rounded.MoreHoriz, "More options", a.onMore)
        }
    }
}
