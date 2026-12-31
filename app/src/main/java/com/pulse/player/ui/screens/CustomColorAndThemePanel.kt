package com.pulse.player.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.data.settings.ColorMath
import com.pulse.player.data.settings.ColorSource
import com.pulse.player.data.settings.HexColorCodec
import com.pulse.player.data.settings.ThemeMode
import com.pulse.player.data.settings.ThemeScheduleEvaluator
import com.pulse.player.ui.theme.Skins
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private val curatedSwatches = listOf(
    0xFFF5A623.toInt() to "Amber",
    0xFF5EEAD4.toInt() to "Teal",
    0xFF818CF8.toInt() to "Indigo",
    0xFFFB7185.toInt() to "Coral",
    0xFF34D399.toInt() to "Mint",
    0xFF60A5FA.toInt() to "Sky",
    0xFFF472B6.toInt() to "Rose",
    0xFFA78BFA.toInt() to "Violet"
)

private val wallpaperPresets = listOf(
    null to "None",
    "preset:starry" to "Starfield",
    "preset:waves" to "Waves",
    "preset:mountain" to "Sunset",
    "preset:dynamic_blur" to "Live Blur"
)

private val overrideScreens = listOf(
    "home" to "For You",
    "library" to "Library",
    "player" to "Player",
    "settings" to "Settings"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomColorAndThemePanel(vm: MainViewModel) {
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val skinId by vm.skinId.collectAsStateWithLifecycle()
    val colorSource by vm.colorSource.collectAsStateWithLifecycle()
    val seedColor by vm.seedColor.collectAsStateWithLifecycle()
    val colorEngine by vm.colorEngineConfig.collectAsStateWithLifecycle()
    val schedule by vm.themeScheduleConfig.collectAsStateWithLifecycle()
    val wallpaperPath by vm.wallpaperPath.collectAsStateWithLifecycle()

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) { copyWallpaperToAppStorage(ctx, uri) }
                if (savedPath != null) {
                    vm.setWallpaper(savedPath)
                    vm.snackbarMessage.value = "Wallpaper updated"
                } else {
                    vm.snackbarMessage.value = "Could not import image"
                }
            }
        }
    }

    val effectiveSeed = if (seedColor != 0) seedColor else MaterialTheme.colorScheme.primary.toArgb()
    val primaryHsl = remember(effectiveSeed) { ColorMath.argbToHsl(effectiveSeed) }
    var hexDraft by remember(effectiveSeed) { mutableStateOf(HexColorCodec.toHexRgb(effectiveSeed)) }
    val hexError = remember(hexDraft) { hexDraft.isNotBlank() && HexColorCodec.parseHexArgb(hexDraft) == null }
    val bgArgb = MaterialTheme.colorScheme.background.toArgb()
    val contrastRatio = remember(effectiveSeed, bgArgb) { ColorMath.contrastRatio(effectiveSeed, bgArgb) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Theme Mode & Auto Schedule
        SettingsSectionCard {
            Text(
                "Theme Polarity & Schedule",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                    ThemeMode.AMOLED to "AMOLED"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { vm.setThemeMode(mode) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("color_mode_${mode.name.lowercase()}")
                    )
                }
            }

            PersonalizationSwitchRow(
                title = "Auto Time-of-Day Switching",
                subtitle = if (schedule.enabled) {
                    "${ThemeScheduleEvaluator.formatHour(schedule.dayStartHour)} ${schedule.dayMode.name.lowercase()} · ${ThemeScheduleEvaluator.formatHour(schedule.nightStartHour)} ${schedule.nightMode.name.lowercase()}"
                } else {
                    "Switch automatically between day and night looks"
                },
                checked = schedule.enabled,
                testTag = "color_schedule_toggle",
                onCheckedChange = vm::setThemeScheduleEnabled
            )

            if (schedule.enabled) {
                HourStepperRow(
                    label = "Day starts",
                    hour = schedule.dayStartHour,
                    testTagPrefix = "schedule_day_hour",
                    onChange = vm::setThemeDayStartHour
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM).forEach { m ->
                        FilterChip(
                            selected = schedule.dayMode == m,
                            onClick = { vm.setThemeDayMode(m) },
                            label = { Text("Day: ${m.name.lowercase().replaceFirstChar { it.uppercase() }}") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                HourStepperRow(
                    label = "Night starts",
                    hour = schedule.nightStartHour,
                    testTagPrefix = "schedule_night_hour",
                    onChange = vm::setThemeNightStartHour
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.DARK, ThemeMode.AMOLED, ThemeMode.SYSTEM).forEach { m ->
                        FilterChip(
                            selected = schedule.nightMode == m,
                            onClick = { vm.setThemeNightMode(m) },
                            label = { Text("Night: ${m.name.lowercase().replaceFirstChar { it.uppercase() }}") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        // 2. Color Source & Skin Palette
        SettingsSectionCard {
            Text(
                "Color Source & Skins",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    ColorSource.PULSE_PALETTE to "Pulse Palette",
                    ColorSource.CUSTOM_SEED to "Custom Studio",
                    ColorSource.ARTWORK_DRIVEN to "Artwork",
                    ColorSource.MATERIAL_YOU to "Material You"
                ).forEach { (src, label) ->
                    FilterChip(
                        selected = colorSource == src,
                        onClick = { vm.setColorSource(src) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("color_source_${src.name.lowercase()}")
                    )
                }
            }
            Text("Curated Skins", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Skins.forEach { skin ->
                    FilterChip(
                        selected = skinId == skin.id,
                        onClick = { vm.setSkin(skin.id) },
                        label = { Text(skin.name) },
                        leadingIcon = {
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(skin.accentDark)
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("color_skin_${skin.id}")
                    )
                }
            }
        }

        // 3. Full Custom Color Studio (HSL + Hex + Swatches + WCAG badge)
        SettingsSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Custom Accent Studio",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    val wcagLabel = when {
                        contrastRatio >= 7.0 -> "AAA"
                        contrastRatio >= 4.5 -> "AA"
                        else -> "Low"
                    }
                    Text(
                        text = String.format(Locale.US, "%.1f:1 %s", contrastRatio, wcagLabel),
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        fontWeight = FontWeight.Bold,
                        color = if (contrastRatio >= 4.5) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Quick swatches
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                curatedSwatches.forEach { (argb, name) ->
                    val selected = seedColor == argb && colorSource == ColorSource.CUSTOM_SEED
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                                shape = CircleShape
                            )
                            .clickable {
                                vm.setSeedColor(argb)
                                vm.setColorSource(ColorSource.CUSTOM_SEED)
                                hexDraft = HexColorCodec.toHexRgb(argb)
                            }
                            .testTag("color_swatch_${name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected $name", tint = Color.Black, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Hex input
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(effectiveSeed))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                )
                OutlinedTextField(
                    value = hexDraft,
                    onValueChange = { raw ->
                        hexDraft = raw.take(7)
                        HexColorCodec.parseHexArgb(hexDraft)?.let { argb ->
                            vm.setSeedColor(argb)
                            vm.setColorSource(ColorSource.CUSTOM_SEED)
                        }
                    },
                    label = { Text("Primary Hex (#RRGGBB)") },
                    isError = hexError,
                    supportingText = if (hexError) {
                        { Text("Enter 6 hex digits, e.g. #F5A623") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("color_hex_input")
                )
            }

            // HSL Sliders
            LabeledSliderRow(
                label = "Hue",
                valueText = "${primaryHsl.h.roundToInt()}°",
                value = primaryHsl.h,
                range = 0f..360f,
                testTag = "color_hue_slider",
                onValueChange = { h ->
                    val argb = ColorMath.hslToArgb(h, primaryHsl.s.coerceAtLeast(0.25f), primaryHsl.l.coerceIn(0.25f, 0.78f))
                    vm.setSeedColor(argb)
                    vm.setColorSource(ColorSource.CUSTOM_SEED)
                    hexDraft = HexColorCodec.toHexRgb(argb)
                }
            )
            LabeledSliderRow(
                label = "Saturation",
                valueText = "${(primaryHsl.s * 100f).roundToInt()}%",
                value = primaryHsl.s,
                range = 0f..1f,
                testTag = "color_sat_slider",
                onValueChange = { s ->
                    val argb = ColorMath.hslToArgb(primaryHsl.h, s, primaryHsl.l.coerceIn(0.20f, 0.82f))
                    vm.setSeedColor(argb)
                    vm.setColorSource(ColorSource.CUSTOM_SEED)
                    hexDraft = HexColorCodec.toHexRgb(argb)
                }
            )
            LabeledSliderRow(
                label = "Lightness",
                valueText = "${(primaryHsl.l * 100f).roundToInt()}%",
                value = primaryHsl.l,
                range = 0.2f..0.82f,
                testTag = "color_light_slider",
                onValueChange = { l ->
                    val argb = ColorMath.hslToArgb(primaryHsl.h, primaryHsl.s, l)
                    vm.setSeedColor(argb)
                    vm.setColorSource(ColorSource.CUSTOM_SEED)
                    hexDraft = HexColorCodec.toHexRgb(argb)
                }
            )

            // Secondary Accent
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Secondary Accent", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                if (colorEngine.secondarySeedColor != 0) {
                    IconButton(
                        onClick = { vm.setSecondarySeedColor(0) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Reset secondary accent")
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                curatedSwatches.forEach { (argb, name) ->
                    val sel = colorEngine.secondarySeedColor == argb
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                            .clickable { vm.setSecondarySeedColor(argb) }
                            .testTag("color_secondary_${name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (sel) Icon(Icons.Rounded.Check, contentDescription = "Secondary $name", tint = Color.Black, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Vibrancy & Surface Tint
            LabeledSliderRow(
                label = "Color Vibrancy",
                valueText = "${(colorEngine.colorVibrancy * 100f).roundToInt()}%",
                value = colorEngine.colorVibrancy,
                range = 0.5f..1.5f,
                testTag = "color_vibrancy_slider",
                onValueChange = vm::setColorVibrancy
            )
            LabeledSliderRow(
                label = "Surface Tint Strength",
                valueText = "${(colorEngine.surfaceTintStrength * 100f).roundToInt()}%",
                value = colorEngine.surfaceTintStrength,
                range = 0f..1f,
                testTag = "color_tint_slider",
                onValueChange = vm::setSurfaceTintStrength
            )
            PersonalizationSwitchRow(
                title = "High-Contrast Text & Outlines",
                subtitle = "Boosts text clarity and card border definition",
                checked = colorEngine.highContrastText,
                testTag = "color_high_contrast_toggle",
                onCheckedChange = vm::setHighContrastText
            )
        }

        // 4. Per-Screen Accent Overrides
        SettingsSectionCard {
            Text(
                "Per-Screen Accent Overrides",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Give individual tabs their own accent tint while keeping the global theme.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            overrideScreens.forEach { (key, label) ->
                val currentOverride = colorEngine.screenAccentOverrides[key]
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (currentOverride != null) {
                            OutlinedButton(
                                onClick = { vm.setScreenAccentOverride(key, null) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Use Global")
                            }
                        } else {
                            Text("Global", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        curatedSwatches.take(6).forEach { (argb, name) ->
                            val sel = currentOverride == argb
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(if (sel) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    .clickable { vm.setScreenAccentOverride(key, argb) }
                                    .testTag("screen_override_${key}_${name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (sel) Icon(Icons.Rounded.Check, contentDescription = "$label $name", tint = Color.Black, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }

        // 5. Wallpaper Studio
        SettingsSectionCard {
            Text(
                "Wallpaper Studio",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                wallpaperPresets.forEach { (preset, label) ->
                    FilterChip(
                        selected = wallpaperPath == preset,
                        onClick = { vm.setWallpaper(preset) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("wallpaper_preset_${label.lowercase().replace(" ", "_")}")
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wallpaper_pick_photo_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick Photo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (wallpaperPath != null) {
                    OutlinedButton(
                        onClick = { vm.setWallpaper(null) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("wallpaper_clear_button")
                    ) {
                        Text("Clear")
                    }
                }
            }
            if (wallpaperPath != null && !wallpaperPath!!.startsWith("preset:")) {
                val blurNote = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Wallpaper Blur" else "Wallpaper Blur (Android 12+)"
                LabeledSliderRow(
                    label = blurNote,
                    valueText = "${(colorEngine.wallpaperBlur * 100f).roundToInt()}%",
                    value = colorEngine.wallpaperBlur,
                    range = 0f..1f,
                    testTag = "wallpaper_blur_slider",
                    onValueChange = vm::setWallpaperBlur
                )
                LabeledSliderRow(
                    label = "Wallpaper Dim Overlay",
                    valueText = "${(colorEngine.wallpaperDim * 100f).roundToInt()}%",
                    value = colorEngine.wallpaperDim,
                    range = 0.1f..0.85f,
                    testTag = "wallpaper_dim_slider",
                    onValueChange = vm::setWallpaperDim
                )
            }
            ResetSectionButton(
                label = "Reset Colors & Schedule",
                testTag = "color_reset_button",
                onReset = vm::resetColorEngineDefaults
            )
        }
    }
}

@Composable
internal fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    testTag: String,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth().testTag(testTag)
        )
    }
}

@Composable
private fun HourStepperRow(
    label: String,
    hour: Int,
    testTagPrefix: String,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        IconButton(
            onClick = { onChange((hour + 23) % 24) },
            modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_minus")
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
        }
        Text(
            ThemeScheduleEvaluator.formatHour(hour),
            style = MaterialTheme.typography.titleSmall.merge(TabularMono),
            fontWeight = FontWeight.Bold
        )
        IconButton(
            onClick = { onChange((hour + 1) % 24) },
            modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_plus")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
        }
    }
}

private fun copyWallpaperToAppStorage(ctx: Context, uri: Uri): String? = runCatching {
    val dest = File(ctx.filesDir, "custom_wallpaper.jpg")
    ctx.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    dest.absolutePath
}.getOrNull()
