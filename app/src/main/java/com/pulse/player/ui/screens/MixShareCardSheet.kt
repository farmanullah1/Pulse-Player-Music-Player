package com.pulse.player.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.pulse.player.playback.Track
import com.pulse.player.ui.components.formatDurationLabel
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MixShareCardPayload(
    val title: String,
    val subtitle: String,
    val tracks: List<Track>
)

private enum class ShareStyle(val label: String, val bgTop: Int, val bgBottom: Int, val accent: Int) {
    AURORA("Aurora", 0xFF121029.toInt(), 0xFF281742.toInt(), 0xFFA78BFA.toInt()),
    MIDNIGHT("Midnight", 0xFF0A0F1A.toInt(), 0xFF132A38.toInt(), 0xFF38BDF8.toInt()),
    SUNSET("Sunset", 0xFF1E1216.toInt(), 0xFF3D1D24.toInt(), 0xFFFB7185.toInt())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MixShareCardSheet(
    payload: MixShareCardPayload,
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedStyle by remember { mutableStateOf(ShareStyle.AURORA) }
    var sharing by remember { mutableStateOf(false) }

    val totalDurationMs = remember(payload.tracks) { payload.tracks.sumOf { it.durationMs.coerceAtLeast(0L) } }
    val previewTracks = remember(payload.tracks) { payload.tracks.take(5) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Share Mix Card", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Rendered offline as a crisp PNG card", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close share preview")
                }
            }

            // Styled live card preview
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(selectedStyle.accent).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(selectedStyle.bgTop), Color(selectedStyle.bgBottom))
                            )
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "PULSE MUSIC PLAYER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(selectedStyle.accent)
                    )
                    Text(
                        text = payload.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${payload.tracks.size} songs · ${formatDurationLabel(totalDurationMs)}",
                        style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Spacer(Modifier.height(4.dp))
                    previewTracks.forEachIndexed { idx, t ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                                color = Color(selectedStyle.accent),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${t.title} — ${t.artist}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (payload.tracks.size > previewTracks.size) {
                        Text(
                            text = "+${payload.tracks.size - previewTracks.size} more tracks",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.56f)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareStyle.entries.forEach { st ->
                    FilterChip(
                        selected = selectedStyle == st,
                        onClick = { selectedStyle = st },
                        label = { Text(st.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("share_card_style_${st.name.lowercase()}")
                    )
                }
            }

            Button(
                onClick = {
                    if (sharing) return@Button
                    sharing = true
                    scope.launch {
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                renderAndSaveMixCard(ctx, payload, selectedStyle, totalDurationMs)
                            }
                        }
                        sharing = false
                        result.onSuccess { file ->
                            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_TEXT, "${payload.title} (${payload.tracks.size} songs)")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching {
                                ctx.startActivity(Intent.createChooser(intent, "Share Mix Card"))
                            }.onFailure {
                                vm.snackbarMessage.value = "No share target available on this device"
                            }
                            onDismiss()
                        }.onFailure { err ->
                            vm.snackbarMessage.value = err.message ?: "Failed to render share card"
                        }
                    }
                },
                enabled = !sharing,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("mix_share_card_export_button")
            ) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (sharing) "Rendering…" else "Share Card", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun renderAndSaveMixCard(
    ctx: Context,
    payload: MixShareCardPayload,
    style: ShareStyle,
    totalDurationMs: Long
): File {
    val width = 1080
    val height = 1080
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            style.bgTop, style.bgBottom,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 64f, 64f, bgPaint)

    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeWidth = 4f
        color = style.accent
        alpha = 110
    }
    canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 48f, 48f, cardBorderPaint)

    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.accent
        textSize = 32f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("PULSE MUSIC PLAYER", 96f, 150f, badgePaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 78f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText(payload.title.take(26), 96f, 270f, titlePaint)

    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(190, 255, 255, 255)
        textSize = 34f
    }
    canvas.drawText("${payload.tracks.size} songs · ${formatDurationLabel(totalDurationMs)}", 96f, 336f, metaPaint)

    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = style.accent
        textSize = 38f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(230, 255, 255, 255)
        textSize = 38f
    }
    val shown = payload.tracks.take(7)
    var y = 450f
    shown.forEachIndexed { idx, t ->
        canvas.drawText("${idx + 1}.", 96f, y, numPaint)
        val line = "${t.title} — ${t.artist}".take(38)
        canvas.drawText(line, 156f, y, rowPaint)
        y += 72f
    }
    if (payload.tracks.size > shown.size) {
        val morePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(145, 255, 255, 255)
            textSize = 30f
        }
        canvas.drawText("+${payload.tracks.size - shown.size} more tracks", 156f, y + 8f, morePaint)
    }

    val outFile = File(ctx.cacheDir, "share_mix_card.png")
    outFile.outputStream().use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
    }
    bmp.recycle()
    return outFile
}
