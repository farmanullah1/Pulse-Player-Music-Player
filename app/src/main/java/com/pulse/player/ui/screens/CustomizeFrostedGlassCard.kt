package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.glassBorderBrush
import com.pulse.player.ui.components.glassTopSheen
import com.pulse.player.ui.theme.FrostedGlassStyle
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

/**
 * Studio card for tuning Frosted Glass blur strength, tint opacity,
 * and whether frosted glass applies only inside Now Playing or app-wide
 * to the Mini Player and navigation chrome.
 */
@Composable
internal fun CustomizeFrostedGlassCard(
    vm: MainViewModel,
    modifier: Modifier = Modifier
) {
    val blurIntensity by vm.frostedBlurIntensity.collectAsStateWithLifecycle()
    val tintAlpha by vm.frostedTintAlpha.collectAsStateWithLifecycle()
    val globalChrome by vm.frostedGlobalChrome.collectAsStateWithLifecycle()

    Spacer(Modifier.height(12.dp))
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, glassBorderBrush(accentWeight = 0.28f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("studio_frosted_glass_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassTopSheen(strength = 0.5f)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BlurOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Frosted Glass Tuning",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Adjust backdrop blur, glass tint opacity, and where glass chrome appears.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Blur Intensity",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(blurIntensity * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = blurIntensity.coerceIn(FrostedGlassStyle.MIN_BLUR, FrostedGlassStyle.MAX_BLUR),
                    onValueChange = { vm.setFrostedBlurIntensity(it) },
                    valueRange = FrostedGlassStyle.MIN_BLUR..FrostedGlassStyle.MAX_BLUR,
                    modifier = Modifier.testTag("frosted_blur_slider")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Glass Tint Opacity",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(tintAlpha * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = tintAlpha.coerceIn(FrostedGlassStyle.MIN_TINT, FrostedGlassStyle.MAX_TINT),
                    onValueChange = { vm.setFrostedTintAlpha(it) },
                    valueRange = FrostedGlassStyle.MIN_TINT..FrostedGlassStyle.MAX_TINT,
                    modifier = Modifier.testTag("frosted_tint_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Glass Mini Player & Nav Bar",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (globalChrome) {
                            "Frosted glass extends to persistent bar and navigation"
                        } else {
                            "Keep frosted glass inside Now Playing only"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = globalChrome,
                    onCheckedChange = { vm.setFrostedGlobalChrome(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("frosted_global_chrome_switch")
                )
            }
        }
    }
}
