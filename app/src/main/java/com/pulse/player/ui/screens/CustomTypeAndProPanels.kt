package com.pulse.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.FontStylePreset
import com.pulse.player.data.settings.IconStylePreset
import com.pulse.player.data.settings.LetterSpacingPreset
import com.pulse.player.data.settings.LyricsAlignment
import com.pulse.player.data.settings.LyricsDimLevel
import com.pulse.player.data.settings.LyricsLineSpacing
import com.pulse.player.data.settings.LyricsTextSize
import com.pulse.player.data.settings.NpArtworkShape
import com.pulse.player.data.settings.NpBackgroundStyle
import com.pulse.player.data.settings.NpPlayButtonShape
import com.pulse.player.data.settings.SeekStylePreset
import com.pulse.player.data.settings.SpacingScalePreset
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomTypographyPanel(vm: MainViewModel) {
    val fontStyle by vm.fontStyle.collectAsStateWithLifecycle()
    val comfort by vm.typographyComfortConfig.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Live specimen
        SettingsSectionCard {
            val heading = if (comfort.uppercaseSectionLabels) "TYPOGRAPHY SPECIMEN" else "Typography Specimen"
            Text(heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Midnight Echo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Warm analog synths drift gently across your offline library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Font Pairing & Scale
        SettingsSectionCard {
            Text("Font Pairing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FontStylePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = fontStyle == preset,
                        onClick = { vm.setFontStyle(preset) },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("type_font_${preset.id}")
                    )
                }
            }

            LabeledSliderRow(
                label = "Font Size Scale",
                valueText = "${(comfort.fontScale * 100f).roundToInt()}%",
                value = comfort.fontScale,
                range = 0.85f..1.30f,
                steps = 8,
                testTag = "type_font_scale_slider",
                onValueChange = vm::setFontScale
            )

            Text("Letter Spacing", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LetterSpacingPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = comfort.letterSpacing == preset,
                        onClick = { vm.setLetterSpacingPreset(preset) },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("type_spacing_${preset.id.lowercase()}")
                    )
                }
            }

            PersonalizationSwitchRow(
                title = "Uppercase Section Labels",
                subtitle = "Format studio section headers in all caps",
                checked = comfort.uppercaseSectionLabels,
                testTag = "type_uppercase_toggle",
                onCheckedChange = vm::setUppercaseSectionLabels
            )
            PersonalizationSwitchRow(
                title = "High-Contrast Text Mode",
                subtitle = "Increases readability on OLED and sunlit screens",
                checked = comfort.highContrastText,
                testTag = "type_high_contrast_toggle",
                onCheckedChange = vm::setHighContrastText
            )
        }

        // Icon Feel & Global Spacing
        SettingsSectionCard {
            Text("Icons & Spacing Rhythm", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Icon Style Feel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconStylePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = comfort.iconStyle == preset,
                        onClick = { vm.setIconStylePreset(preset) },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("type_icon_${preset.id.lowercase()}")
                    )
                }
            }
            Text("Global Spacing Scale", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpacingScalePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = comfort.spacingScale == preset,
                        onClick = { vm.setSpacingScalePreset(preset) },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("type_gap_${preset.id.lowercase()}")
                    )
                }
            }
            ResetSectionButton(
                label = "Reset Typography & Comfort",
                testTag = "type_reset_button",
                onReset = vm::resetTypographyDefaults
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomPlayerAndLyricsPanel(vm: MainViewModel) {
    val artShape by vm.npArtworkShape.collectAsStateWithLifecycle()
    val playShape by vm.npPlayButtonShape.collectAsStateWithLifecycle()
    val bgStyle by vm.npBackgroundStyle.collectAsStateWithLifecycle()
    val seekStyle by vm.seekStyle.collectAsStateWithLifecycle()
    val seekHeight by vm.playerSeekbarHeight.collectAsStateWithLifecycle()
    val blur by vm.playerBackdropBlur.collectAsStateWithLifecycle()
    val dim by vm.playerBackdropDim.collectAsStateWithLifecycle()
    val glow by vm.playerArtworkGlow.collectAsStateWithLifecycle()
    val comfort by vm.typographyComfortConfig.collectAsStateWithLifecycle()
    val lyricsSize by vm.lyricsTextSize.collectAsStateWithLifecycle()
    val lyricsAlign by vm.lyricsAlignment.collectAsStateWithLifecycle()
    val lyricsSpacing by vm.lyricsLineSpacing.collectAsStateWithLifecycle()
    val lyricsDim by vm.lyricsDimLevel.collectAsStateWithLifecycle()
    val lyricsBlur by vm.lyricsSoftBlur.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Now Playing Styling
        SettingsSectionCard {
            Text("Now Playing Stage", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Artwork Shape", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NpArtworkShape.entries.forEach { shape ->
                    FilterChip(
                        selected = artShape == shape,
                        onClick = { vm.setNpArtworkShape(shape) },
                        label = { Text(shape.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text("Play Button Shape", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NpPlayButtonShape.entries.forEach { shape ->
                    FilterChip(
                        selected = playShape == shape,
                        onClick = { vm.setNpPlayButtonShape(shape) },
                        label = { Text(shape.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text("Background Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NpBackgroundStyle.entries.forEach { style ->
                    FilterChip(
                        selected = bgStyle == style,
                        onClick = { vm.setNpBackgroundStyle(style) },
                        label = { Text(style.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            LabeledSliderRow(
                label = "Backdrop Blur",
                valueText = "${(blur * 100f).roundToInt()}%",
                value = blur,
                range = 0f..1f,
                testTag = "np_pro_blur_slider",
                onValueChange = vm::setPlayerBackdropBlur
            )
            LabeledSliderRow(
                label = "Backdrop Dim",
                valueText = "${(dim * 100f).roundToInt()}%",
                value = dim,
                range = 0.1f..0.9f,
                testTag = "np_pro_dim_slider",
                onValueChange = vm::setPlayerBackdropDim
            )
            PersonalizationSwitchRow(
                title = "Ambient Artwork Glow",
                subtitle = "Soft color halo radiating behind album cover",
                checked = glow,
                testTag = "np_pro_glow_toggle",
                onCheckedChange = vm::setPlayerArtworkGlow
            )
            PersonalizationSwitchRow(
                title = "Keep Screen On",
                subtitle = "Prevent sleep while Now Playing is open",
                checked = comfort.keepScreenOnNowPlaying,
                testTag = "np_pro_keep_screen_on_toggle",
                onCheckedChange = vm::setKeepScreenOnNowPlaying
            )
            OutlinedButton(
                onClick = {
                    vm.customizeSelectedTab.value = 0
                    vm.go(Screen.Customize)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("np_pro_open_layout_studio")
            ) {
                Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Choose Player Layout (${PlayerLayoutMode.entries.size})")
            }
            OutlinedButton(
                onClick = {
                    vm.customizeSelectedTab.value = 1
                    vm.go(Screen.Customize)
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("np_pro_open_button_studio")
            ) {
                Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Customize Button Order & Elements")
            }
        }

        // Seekbar Pro
        SettingsSectionCard {
            Text("Seekbar & Progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SeekStylePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = seekStyle == preset,
                        onClick = { vm.setSeekStyle(preset) },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("np_pro_seek_${preset.id}")
                    )
                }
            }
            Text("Seekbar Thickness", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("slim" to "Slim", "medium" to "Medium", "bold" to "Bold").forEach { (id, label) ->
                    FilterChip(
                        selected = seekHeight.equals(id, ignoreCase = true),
                        onClick = { vm.setPlayerSeekbarHeight(id) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Lyrics Pro
        SettingsSectionCard {
            Text("Lyrics Pro", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Text Size", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LyricsTextSize.entries.forEach { s ->
                    FilterChip(
                        selected = lyricsSize == s,
                        onClick = { vm.setLyricsTextSize(s) },
                        label = { Text(s.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text("Alignment", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LyricsAlignment.entries.forEach { a ->
                    FilterChip(
                        selected = lyricsAlign == a,
                        onClick = { vm.setLyricsAlignment(a) },
                        label = { Text(a.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text("Line Spacing", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LyricsLineSpacing.entries.forEach { sp ->
                    FilterChip(
                        selected = lyricsSpacing == sp,
                        onClick = { vm.setLyricsLineSpacing(sp) },
                        label = { Text(sp.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Text("Inactive Line Dimming", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LyricsDimLevel.entries.forEach { d ->
                    FilterChip(
                        selected = lyricsDim == d,
                        onClick = { vm.setLyricsDimLevel(d) },
                        label = { Text(d.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            PersonalizationSwitchRow(
                title = "Soft Blur Inactive Lines",
                subtitle = "Subtly softens unfocused lyrics lines",
                checked = lyricsBlur,
                testTag = "lyrics_pro_blur_toggle",
                onCheckedChange = vm::setLyricsSoftBlur
            )
            PersonalizationSwitchRow(
                title = "Live Beat Glow in Karaoke",
                subtitle = "Pulses accent glow gently behind active lyrics",
                checked = comfort.lyricsBeatGlow,
                testTag = "lyrics_pro_beat_glow_toggle",
                onCheckedChange = vm::setLyricsBeatGlow
            )
            ResetSectionButton(
                label = "Reset Now Playing Style",
                testTag = "np_pro_reset_button",
                onReset = vm::resetNowPlayingStyleDefaults
            )
        }
    }
}
