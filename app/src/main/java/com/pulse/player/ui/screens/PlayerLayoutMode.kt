package com.pulse.player.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.ui.graphics.vector.ImageVector
import com.pulse.player.ui.themes.PlayerLayout

/**
 * Stable identifiers for layouts shown by the in-player layout picker.
 *
 * The existing theme registry remains the source of persistence. This small
 * model gives screen code and tests a stable, descriptive API for the modes
 * that can be changed while playback continues.
 */
enum class PlayerLayoutMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val icon: ImageVector,
    val layout: PlayerLayout
) {
    CLASSIC(
        id = "classic",
        displayName = "Classic",
        subtitle = "Artwork, controls & progress",
        icon = Icons.Rounded.GridView,
        layout = PlayerLayout.CLASSIC
    ),
    MOUNTAIN("mountain", "Mountain Horizon", "Warm sunset artwork", Icons.Rounded.GridView, PlayerLayout.SHEET_QUEUE),
    MESH("mesh", "Mesh Glass", "Magenta glass atmosphere", Icons.Rounded.GridView, PlayerLayout.MESH_GLASS),
    MINIMAL("minimal", "Minimal Mood", "Focused dark controls", Icons.Rounded.GridView, PlayerLayout.MINIMAL_DARK),
    ACOUSTIC("acoustic", "Acoustic", "Warm disc artwork", Icons.Rounded.GridView, PlayerLayout.ACOUSTIC),
    VINYL("vinyl", "Vinyl", "Rotating record artwork", Icons.Rounded.GridView, PlayerLayout.VINYL),
    COAST("coast", "Coastal Ocean", "Layered wave atmosphere", Icons.Rounded.GridView, PlayerLayout.COAST),
    STARRY("starry", "Starry Sky", "Night sky artwork", Icons.Rounded.GridView, PlayerLayout.STARRY),
    IMMERSIVE("immersive", "Immersive Artwork Player", "Blurred artwork queue", Icons.Rounded.GridView, PlayerLayout.IMMERSIVE),
    PIXEL(
        id = "pixel",
        displayName = "Pixel Expressive",
        subtitle = "Material You controls & wavy seekbar",
        icon = Icons.Rounded.DashboardCustomize,
        layout = PlayerLayout.PIXEL
    ),
    NAMIDA(
        id = "namida",
        displayName = "Namida Waveform",
        subtitle = "Waveform seekbar & amber details",
        icon = Icons.Rounded.DashboardCustomize,
        layout = PlayerLayout.NAMIDA
    ),
    ATMOSPHERIC_QUEUE(
        id = "atmospheric_queue",
        displayName = "Atmospheric Queue",
        subtitle = "Dark mist overlay & light queue card",
        icon = Icons.Rounded.Splitscreen,
        layout = PlayerLayout.ATMOSPHERIC_QUEUE
    ),
    VINYL_TURNTABLE(
        id = "vinyl_turntable",
        displayName = "Vinyl Turntable",
        subtitle = "Warm amber deck, grooves & tonearm",
        icon = Icons.Rounded.Album,
        layout = PlayerLayout.VINYL_TURNTABLE
    ),
    MINIMAL_TYPOGRAPHY(
        id = "minimal_typography",
        displayName = "Minimal Typography",
        subtitle = "Editorial serif titles & uncluttered stage",
        icon = Icons.Rounded.TextFields,
        layout = PlayerLayout.MINIMAL_TYPOGRAPHY
    ),
    SPLIT_ARTWORK_LEFT(
        id = "split_artwork_left",
        displayName = "Split Artwork-Left",
        subtitle = "Side-by-side artwork card & compact metadata",
        icon = Icons.AutoMirrored.Rounded.ViewSidebar,
        layout = PlayerLayout.SPLIT_ARTWORK_LEFT
    ),
    COMPACT_CARD(
        id = "compact_card",
        displayName = "Compact Card",
        subtitle = "Elevated framed card with crisp accents",
        icon = Icons.Rounded.ViewAgenda,
        layout = PlayerLayout.COMPACT_CARD
    ),
    WAVEFORM_STUDIO(
        id = "waveform_studio",
        displayName = "Waveform Studio",
        subtitle = "Centered oscilloscope spectrum & glow",
        icon = Icons.Rounded.GraphicEq,
        layout = PlayerLayout.WAVEFORM_STUDIO
    ),
    FROSTED_GLASS(
        id = "frosted_glass",
        displayName = "Frosted Glass",
        subtitle = "Glassmorphism cards & dynamic album blur",
        icon = Icons.Rounded.BlurOn,
        layout = PlayerLayout.FROSTED_GLASS
    );

    val title: String get() = displayName

    companion object {
        /** New installations open with the premier split queue mode. */
        fun fromId(id: String?): PlayerLayoutMode =
            entries.firstOrNull { it.id == id } ?: ATMOSPHERIC_QUEUE

        fun next(current: PlayerLayoutMode): PlayerLayoutMode {
            val list = entries
            val idx = list.indexOf(current)
            return list[(idx + 1) % list.size]
        }

        fun previous(current: PlayerLayoutMode): PlayerLayoutMode {
            val list = entries
            val idx = list.indexOf(current)
            return list[if (idx - 1 < 0) list.size - 1 else idx - 1]
        }
    }
}
