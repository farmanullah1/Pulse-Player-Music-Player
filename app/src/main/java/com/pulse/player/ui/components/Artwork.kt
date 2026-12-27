package com.pulse.player.ui.components

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.R
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.ui.theme.LocalPowerSaveMode
import com.pulse.player.ui.theme.LocalReducedMotion

@Composable
fun AsyncDrawableBanner(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
    targetPx: Int = 768
) {
    if (LocalInspectionMode.current) {
        Image(
            painter = painterResource(resId),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = modifier
        )
        return
    }
    val ctx = LocalContext.current
    val cached = remember(resId, targetPx) { ArtworkLoader.getCachedDrawable(resId, targetPx) }
    val bmp by produceState<Bitmap?>(cached, resId, targetPx) {
        value = cached ?: ArtworkLoader.loadDrawable(ctx, resId, targetPx)
    }
    val active = bmp?.takeIf { !it.isRecycled }
    val imageBmp = remember(active) { active?.asImageBitmap() }
    if (imageBmp != null) {
        Image(
            bitmap = imageBmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh))
    }
}

@Composable
fun Artwork(
    uri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = 12.dp,
    px: Int = 256,
    shadowElevation: Dp = 0.dp,
    showSpecSheen: Boolean = false
) {
    val ctx = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    val powerSave = LocalPowerSaveMode.current
    val epoch by ArtworkLoader.artworkEpoch.collectAsStateWithLifecycle()
    val cached = remember(uri, px, epoch) { uri?.let { ArtworkLoader.getCached(it, px) } }
    val knownMissing = remember(uri, epoch) { uri == null || ArtworkLoader.hasNoArtwork(uri) }
    val bmp by produceState<Bitmap?>(cached, uri, px, epoch) {
        if (uri == null || knownMissing) {
            value = null
        } else if (cached != null) {
            value = cached
        } else {
            value = ArtworkLoader.load(ctx, uri, px)
        }
    }
    val fallbackCached = remember(px) {
        ArtworkLoader.getCachedDrawable(R.drawable.img_artwork_fallback_1797418238949, px)
    }
    val needsFallback = bmp == null || bmp?.isRecycled == true
    val fallbackBmp by produceState<Bitmap?>(fallbackCached, needsFallback, px) {
        if (!needsFallback) {
            value = fallbackCached
        } else {
            value = fallbackCached ?: ArtworkLoader.loadDrawable(
                ctx,
                R.drawable.img_artwork_fallback_1797418238949,
                px
            )
        }
    }
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val rimBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.06f),
                Color.Black.copy(alpha = 0.20f)
            )
        )
    }
    val fallbackScrim = remember {
        Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f))
        )
    }
    val activeBitmap = bmp?.takeIf { !it.isRecycled }
    val isInspection = LocalInspectionMode.current
    val fadeMs = if (reducedMotion || powerSave || cached != null) 0 else 280

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.65f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(
                if (showSpecSheen) {
                    Modifier.drawWithCache {
                        val sheen = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.15f),
                                Color.White.copy(alpha = 0.03f),
                                Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(this.size.width.coerceAtLeast(1f), this.size.height.coerceAtLeast(1f))
                        )
                        onDrawWithContent {
                            drawContent()
                            if (this.size.width > 1f && this.size.height > 1f) {
                                drawRect(brush = sheen)
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
            .border(0.75.dp, rimBrush, shape),
        contentAlignment = Alignment.Center
    ) {
        if (fadeMs == 0) {
            ArtworkImageLayer(
                activeBitmap = activeBitmap,
                fallbackBitmap = fallbackBmp?.takeIf { !it.isRecycled },
                fallbackScrim = fallbackScrim,
                isInspection = isInspection
            )
        } else {
            Crossfade(
                targetState = activeBitmap,
                animationSpec = tween(durationMillis = fadeMs),
                label = "artwork_crossfade"
            ) { b ->
                ArtworkImageLayer(
                    activeBitmap = b?.takeIf { !it.isRecycled },
                    fallbackBitmap = fallbackBmp?.takeIf { !it.isRecycled },
                    fallbackScrim = fallbackScrim,
                    isInspection = isInspection
                )
            }
        }
    }
}

@Composable
private fun ArtworkImageLayer(
    activeBitmap: Bitmap?,
    fallbackBitmap: Bitmap?,
    fallbackScrim: Brush,
    isInspection: Boolean
) {
    val activeImage = remember(activeBitmap) { activeBitmap?.asImageBitmap() }
    val fallbackImage = remember(fallbackBitmap) { fallbackBitmap?.asImageBitmap() }
    if (activeImage != null) {
        Image(
            bitmap = activeImage,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    } else if (fallbackImage != null) {
        Box(Modifier.fillMaxSize()) {
            Image(
                bitmap = fallbackImage,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(fallbackScrim)
            )
        }
    } else if (isInspection) {
        Image(
            painter = painterResource(R.drawable.img_artwork_fallback_1797418238949),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        )
    }
}

