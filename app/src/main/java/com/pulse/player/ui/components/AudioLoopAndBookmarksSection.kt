package com.pulse.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.db.BookmarkEntity
import com.pulse.player.playback.PlaybackUiState
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.formatLoopSpanLabel
import com.pulse.player.ui.viewmodel.MainViewModel

@Composable
internal fun AudioLoopAndBookmarksSection(
    vm: MainViewModel,
    ps: PlaybackUiState,
    pos: Long,
    bookmarks: List<BookmarkEntity>
) {
    var bookmarkLabel by remember(ps.mediaId) { mutableStateOf("") }
    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Loop, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("A–B Loop", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            }
            val a = ps.abLoopStartMs
            val b = ps.abLoopEndMs
            if (a != null || b != null) {
                val span = formatLoopSpanLabel(a, b)
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        text = buildString {
                            append(a?.let(::formatTime) ?: "--:--")
                            append(" → ")
                            append(b?.let(::formatTime) ?: "--:--")
                            if (span != null) append(" · ").append(span)
                        },
                        style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        val hasActiveTrack = ps.mediaId != null && ps.durationMs > 0L
        val abStart = ps.abLoopStartMs
        val abEnd = ps.abLoopEndMs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { vm.player.setAbLoopA(pos) },
                enabled = hasActiveTrack,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("audio_ab_set_a"),
                contentPadding = PaddingValues(horizontal = 10.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (abStart != null) "A: ${formatTime(abStart)}" else "Set A",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = { vm.player.setAbLoopB(pos) },
                enabled = hasActiveTrack,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("audio_ab_set_b"),
                contentPadding = PaddingValues(horizontal = 10.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (abEnd != null) "B: ${formatTime(abEnd)}" else "Set B",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = { vm.player.clearAbLoop() },
                enabled = abStart != null || abEnd != null,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("audio_ab_clear"),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Clear A-B loop", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    val mediaId = ps.mediaId
    if (mediaId != null) {
        val trackNotes by vm.trackNotes.collectAsStateWithLifecycle()
        val currentNote = trackNotes[mediaId].orEmpty()
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            onClick = {
                vm.currentPlayingTrack()?.let { track ->
                    vm.closeAudioControls()
                    vm.trackNoteDialogTrack.value = track
                }
            },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("audio_track_note_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Track Quick Note",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = currentNote.ifBlank { "Tap to save a personal note or memory for this song" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (currentNote.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit track note",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Timestamp Bookmarks (${bookmarks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = bookmarkLabel,
                    onValueChange = { bookmarkLabel = it },
                    placeholder = { Text("Note (optional)", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audio_bookmark_input")
                )
                Button(
                    onClick = {
                        vm.addBookmark(mediaId, pos, bookmarkLabel)
                        bookmarkLabel = ""
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("audio_bookmark_add"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(formatTime(pos), style = MaterialTheme.typography.labelLarge.merge(TabularMono))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Intro", "Chorus", "Solo", "Bridge", "Outro").forEach { quickLabel ->
                    AssistChip(
                        onClick = { vm.addBookmark(mediaId, pos, quickLabel) },
                        label = { Text("+ $quickLabel", style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("audio_bm_quick_${quickLabel.lowercase()}")
                    )
                }
            }

            if (bookmarks.isEmpty()) {
                Text(
                    text = "No bookmarks for this track yet. Save your favourite moments to jump right back.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                bookmarks.forEach { bm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            .clickable { vm.player.seekTo(bm.positionMs) }
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = formatTime(bm.positionMs),
                                style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = bm.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val start = ps.abLoopStartMs
                                if (start == null || bm.positionMs <= start) {
                                    vm.player.setAbLoopA(bm.positionMs)
                                    vm.player.seekTo(bm.positionMs)
                                } else {
                                    vm.player.setAbLoopB(bm.positionMs)
                                }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Loop,
                                contentDescription = "Use ${bm.label} as A-B loop point",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { editingBookmark = bm },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, "Edit bookmark label", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { vm.deleteBookmark(bm.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, "Delete bookmark", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    editingBookmark?.let { bm ->
        BookmarkEditorDialog(
            bookmark = bm,
            onSave = { newLabel -> vm.updateBookmarkLabel(bm.id, newLabel) },
            onDelete = { vm.deleteBookmark(bm.id) },
            onDismiss = { editingBookmark = null }
        )
    }
}
