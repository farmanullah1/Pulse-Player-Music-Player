package com.pulse.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object CollageSelection {
    /**
     * Picks up to 4 distinct non-blank artwork URIs preserving first-seen order
     * so playlist mosaics look varied and intentional with zero duplicate tiles.
     */
    fun pickDistinctUris(uris: List<String>, maxCount: Int = 4): List<String> {
        if (uris.isEmpty() || maxCount <= 0) return emptyList()
        return uris.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(maxCount)
            .toList()
    }
}

/**
 * Renders a crisp playlist cover mosaic:
 * - 4 distinct covers -> 2x2 grid
 * - 2-3 distinct covers -> clean vertical split
 * - 1 cover -> single hero artwork
 * - 0 covers -> tonal emblem fallback
 */
@Composable
fun PlaylistCollageArtwork(
    coverUris: List<String>,
    size: Dp = 52.dp,
    radius: Dp = 14.dp,
    px: Int = 192,
    modifier: Modifier = Modifier
) {
    val picked = remember(coverUris) { CollageSelection.pickDistinctUris(coverUris, 4) }
    val shape = remember(radius) { RoundedCornerShape(radius) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        when {
            picked.size >= 4 -> {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        Artwork(
                            uri = picked[0],
                            size = size / 2,
                            radius = 0.dp,
                            px = px,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        Artwork(
                            uri = picked[1],
                            size = size / 2,
                            radius = 0.dp,
                            px = px,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        Artwork(
                            uri = picked[2],
                            size = size / 2,
                            radius = 0.dp,
                            px = px,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        Artwork(
                            uri = picked[3],
                            size = size / 2,
                            radius = 0.dp,
                            px = px,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
            picked.size >= 2 -> {
                Row(Modifier.fillMaxSize()) {
                    Artwork(
                        uri = picked[0],
                        size = size,
                        radius = 0.dp,
                        px = px,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    Artwork(
                        uri = picked[1],
                        size = size,
                        radius = 0.dp,
                        px = px,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
            picked.size == 1 -> {
                Artwork(
                    uri = picked[0],
                    size = size,
                    radius = radius,
                    px = px,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}
