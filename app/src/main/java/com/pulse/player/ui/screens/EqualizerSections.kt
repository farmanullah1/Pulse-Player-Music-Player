package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.R
import com.pulse.player.data.settings.DeviceDspRule
import com.pulse.player.data.settings.SoundProfile
import com.pulse.player.playback.AudioFx
import com.pulse.player.playback.AudioFxStatus
import com.pulse.player.playback.AudioOutputDevice
import com.pulse.player.ui.components.glassBorderBrush
import com.pulse.player.ui.components.glassTopSheen
import com.pulse.player.ui.components.subtleFilmGrain
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import kotlin.math.abs

@Composable
internal fun ActiveOutputDeviceCard(
    currentDevice: AudioOutputDevice,
    activeRule: DeviceDspRule?,
    linkedProfile: SoundProfile?,
    appliedReplayGainDb: Float,
    onConfigure: () -> Unit
) {
    val deviceIcon = when (currentDevice.typeLabel) {
        "Bluetooth", "Hearing Aid" -> Icons.Rounded.BluetoothAudio
        "USB Audio" -> Icons.Rounded.Usb
        "Wired", "Line Out" -> Icons.Rounded.Headphones
        else -> Icons.Rounded.Speaker
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, com.pulse.player.ui.components.glassBorderBrush(accent = MaterialTheme.colorScheme.primary, accentWeight = 0.30f)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .subtleFilmGrain(alpha = 0.06f)
                .glassTopSheen(strength = 0.8f)
        ) {
            com.pulse.player.ui.components.AsyncDrawableBanner(
                resId = R.drawable.img_equalizer_stage_1797419496302,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                targetPx = 768,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(deviceIcon, currentDevice.typeLabel, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currentDevice.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (activeRule != null || linkedProfile != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                modifier = Modifier.testTag("eq_auto_switch_badge")
                            ) {
                                Text(
                                    text = "Auto-EQ",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(currentDevice.typeLabel)
                            append(" · ")
                            append(linkedProfile?.let { "Linked: ${it.name}" } ?: "No linked profile")
                            activeRule?.crossfadeSecOverride?.let { append(" · CF ${it}s") }
                            activeRule?.replayGainModeOverride?.let { append(" · ${it.label} RG") }
                            activeRule?.monoModeOverride?.let { append(if (it) " · Mono" else " · Stereo") }
                            activeRule?.channelBalanceOverride?.let { append(" · Bal ${formatBalanceShort(it)}") }
                            if (appliedReplayGainDb != 0f) append(" · RG %+.1f dB".format(appliedReplayGainDb))
                        },
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onConfigure,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("eq_link_device_button")
                ) {
                    Text(if (activeRule != null || linkedProfile != null) "Configure" else "Link Rule", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
internal fun SoundProfilesSection(
    soundProfiles: List<SoundProfile>,
    activeProfileId: String,
    onOpenSave: () -> Unit,
    onSelectProfile: (SoundProfile) -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Sound Profiles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Combines EQ, Bass, Virtualizer, Reverb & Speed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(
                onClick = onOpenSave,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("eq_save_profile_button")
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Current", style = MaterialTheme.typography.labelMedium)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(soundProfiles, key = { it.id }) { profile ->
                val isSelected = activeProfileId == profile.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectProfile(profile) }
                        .testTag("sound_profile_${profile.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = if (profile.isBuiltIn) 12.dp else 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Column {
                            Text(profile.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            val bassPct = (profile.bassStrength / 10).coerceIn(0, 100)
                            val meta = buildString {
                                append("Bass $bassPct%")
                                if (profile.speed != 1f) append(" · ${"%.2fx".format(profile.speed)}")
                            }
                            Text(meta, style = MaterialTheme.typography.labelSmall.merge(TabularMono), color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!profile.isBuiltIn) {
                            IconButton(onClick = { onDeleteProfile(profile.id) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete ${profile.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EqBandsCard(
    enabled: Boolean,
    tenBandSupported: Boolean,
    bandCount: Int,
    bandLevels: List<Float>,
    minLevel: Int,
    maxLevel: Int,
    abSlot: String,
    onSelectAbSlot: (String) -> Unit,
    onCopyAToB: () -> Unit,
    onResetFlat: () -> Unit,
    onBandChange: (Int, Float) -> Unit
) {
    val haptics = rememberPulseHaptics()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.28f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.alpha(if (enabled) 1f else 0.55f)
    ) {
        Column(Modifier.glassTopSheen(strength = 0.55f).padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Frequency Response Curve", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = if (tenBandSupported) "10-Band DSP" else "${bandCount}-Band EQ",
                        style = MaterialTheme.typography.labelSmall.merge(TabularMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("A" to "Curve A", "B" to "Ref B").forEach { (slot, label) ->
                    val selected = abSlot == slot
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enabled) {
                                haptics.tick()
                                onSelectAbSlot(slot)
                            }
                            .testTag("eq_ab_slot_${slot.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        haptics.tick()
                        onCopyAToB()
                    },
                    enabled = enabled,
                    modifier = Modifier.size(48.dp).testTag("eq_ab_copy_button")
                ) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Copy Curve A to Reference B",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.tick()
                        onResetFlat()
                    },
                    enabled = enabled,
                    modifier = Modifier.size(48.dp).testTag("eq_flat_reset_button")
                ) {
                    Icon(
                        Icons.Rounded.RestartAlt,
                        contentDescription = "Reset active curve to flat 0 dB",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            EqCurveCanvas(
                bandLevels = bandLevels,
                minLevel = minLevel.toFloat(),
                maxLevel = maxLevel.toFloat(),
                accent = if (abSlot == "A") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                gridColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bands", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Double-tap band to reset 0 dB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            for (b in 0 until bandCount) {
                val freq = AudioFx.bandFreqHz(b).let { if (it >= 1000) "${it / 1000} kHz" else "$it Hz" }
                val level = bandLevels.getOrElse(b) { 0f }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("eq_band_row_$b"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .heightIn(min = 48.dp)
                            .pointerInput(enabled, b) {
                                if (!enabled) return@pointerInput
                                detectTapGestures(onDoubleTap = {
                                    haptics.tick()
                                    onBandChange(b, 0f)
                                })
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(freq, style = MaterialTheme.typography.bodySmall.merge(TabularMono), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Slider(
                        value = level,
                        enabled = enabled,
                        onValueChange = { next ->
                            if (abs(next) < 35f && abs(level) >= 35f) haptics.tick()
                            onBandChange(b, next)
                        },
                        valueRange = minLevel.toFloat()..maxLevel.toFloat(),
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                    )
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .heightIn(min = 48.dp)
                            .pointerInput(enabled, b) {
                                if (!enabled) return@pointerInput
                                detectTapGestures(onDoubleTap = {
                                    haptics.tick()
                                    onBandChange(b, 0f)
                                })
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "${(level / 100).toInt()} dB",
                            style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                            color = if (abs(level) >= 35f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (abs(level) >= 35f) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BassAndVirtualizerCard(
    enabled: Boolean,
    bassVal: Float,
    virtVal: Float,
    onBassChange: (Float) -> Unit,
    onVirtChange: (Float) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.alpha(if (enabled) 1f else 0.55f)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (AudioFx.bassSupported) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bass Boost", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("${(bassVal / 10).toInt()}%", style = MaterialTheme.typography.bodyMedium.merge(TabularMono), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = bassVal,
                        enabled = enabled,
                        onValueChange = onBassChange,
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
            if (AudioFx.virtSupported) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Virtualizer (3D Surround)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("${(virtVal / 10).toInt()}%", style = MaterialTheme.typography.bodyMedium.merge(TabularMono), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = virtVal,
                        enabled = enabled,
                        onValueChange = onVirtChange,
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Composable
internal fun OutputStageCard(
    fxStatus: AudioFxStatus,
    limiterEnabled: Boolean,
    monoMode: Boolean,
    channelBalance: Float,
    onLimiterChange: (Boolean) -> Unit,
    onMonoChange: (Boolean) -> Unit,
    onBalanceChange: (Float) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Output Stage & Spatial", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            if (fxStatus.limiterSupported) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Clip-Guard Limiter (-0.5 dB)", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Prevents digital clipping when boosting bass or EQ bands", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = limiterEnabled, onCheckedChange = onLimiterChange, modifier = Modifier.testTag("eq_limiter_switch"))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Mono Downmix", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("Sums left & right stereo channels for single-earbud listening", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = monoMode, onCheckedChange = onMonoChange, modifier = Modifier.testTag("eq_mono_switch"))
            }
            if (fxStatus.tenBandSupported) {
                Column(Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("L / R Channel Balance", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(formatBalanceShort(channelBalance), style = MaterialTheme.typography.bodyMedium.merge(TabularMono), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            if (abs(channelBalance) >= 0.04f) {
                                TextButton(
                                    onClick = { onBalanceChange(0f) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("Center") }
                            }
                        }
                    }
                    Slider(
                        value = channelBalance,
                        onValueChange = { raw -> onBalanceChange(if (abs(raw) < 0.05f) 0f else raw) },
                        valueRange = -1f..1f,
                        modifier = Modifier.testTag("eq_balance_slider"),
                        colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Composable
internal fun EqCurveCanvas(
    bandLevels: List<Float>,
    minLevel: Float,
    maxLevel: Float,
    accent: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f || bandLevels.isEmpty()) return@Canvas
        val range = (maxLevel - minLevel).coerceAtLeast(1f)
        val zeroNorm = ((0f - minLevel) / range).coerceIn(0f, 1f)
        val zeroY = h * (1f - zeroNorm)

        drawLine(color = gridColor.copy(alpha = 0.22f), start = Offset(0f, 0f), end = Offset(w, 0f), strokeWidth = 1.dp.toPx())
        drawLine(color = gridColor.copy(alpha = 0.16f), start = Offset(0f, h * 0.25f), end = Offset(w, h * 0.25f), strokeWidth = 0.75.dp.toPx())
        drawLine(color = gridColor.copy(alpha = 0.62f), start = Offset(0f, zeroY), end = Offset(w, zeroY), strokeWidth = 1.5.dp.toPx())
        drawLine(color = gridColor.copy(alpha = 0.16f), start = Offset(0f, h * 0.75f), end = Offset(w, h * 0.75f), strokeWidth = 0.75.dp.toPx())
        drawLine(color = gridColor.copy(alpha = 0.22f), start = Offset(0f, h), end = Offset(w, h), strokeWidth = 1.dp.toPx())

        val count = bandLevels.size
        val points = bandLevels.mapIndexed { idx, lvl ->
            val x = if (count == 1) w / 2f else w * (idx.toFloat() / (count - 1))
            val norm = ((lvl - minLevel) / range).coerceIn(0f, 1f)
            Offset(x, h * (1f - norm))
        }
        // Subtle vertical frequency rails
        points.forEach { pt ->
            drawLine(
                color = gridColor.copy(alpha = 0.14f),
                start = Offset(pt.x, 0f),
                end = Offset(pt.x, h),
                strokeWidth = 0.75.dp.toPx()
            )
        }
        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.42f), accent.copy(alpha = 0.12f), accent.copy(alpha = 0.01f)),
                startY = 0f,
                endY = h
            )
        )
        // Soft outer luminous halo beneath main curve
        drawPath(
            path = linePath,
            color = accent.copy(alpha = 0.28f),
            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = linePath,
            color = accent,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        points.forEach { pt ->
            drawCircle(color = accent.copy(alpha = 0.28f), radius = 8.dp.toPx(), center = pt)
            drawCircle(color = accent, radius = 4.dp.toPx(), center = pt)
            drawCircle(color = Color.White.copy(alpha = 0.72f), radius = 1.6.dp.toPx(), center = pt)
        }
    }
}

internal fun formatBalanceShort(balance: Float): String = when {
    abs(balance) < 0.04f -> "Center"
    balance < 0f -> "L ${(abs(balance) * 100).toInt()}%"
    else -> "R ${(balance * 100).toInt()}%"
}
