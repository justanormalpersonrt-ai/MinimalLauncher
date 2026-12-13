package com.aether.launcher.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aether.launcher.engine.ActiveTransitionState
import com.aether.launcher.model.TransitionEffectStyle
import kotlin.math.roundToInt

/**
 * Independent overlay renderer drawing custom opening & closing animations
 * directly over the launcher workspace with parallel backdrop dim, scale,
 * rotation, translation, and morphing from the exact source icon bounds.
 */
@Composable
fun TransitionOverlay(
    transition: ActiveTransitionState?,
    iconBitmapProvider: (String?) -> Bitmap?
) {
    if (transition == null) return

    val p = transition.progress.coerceIn(-0.25f, 1.35f)
    val cfg = transition.config

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }

        val srcRect = if (cfg.originFromIconBounds && transition.sourceBounds != Rect.Zero) {
            transition.sourceBounds
        } else {
            Rect(screenW * 0.4f, screenH * 0.45f, screenW * 0.6f, screenH * 0.6f)
        }

        // Parallel backdrop scrim & blur tint
        val scrimAlpha = if (cfg.parallelBlurOverlay) {
            (p * 0.52f).coerceIn(0f, 0.65f)
        } else {
            (p * 0.25f).coerceIn(0f, 0.35f)
        }

        if (scrimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        }

        // Parallel wallpaper depth pulse lines / accent glow
        if (cfg.parallelWallpaperScale) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = (size.minDimension * (0.25f + p * 0.65f)).coerceAtLeast(16f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.14f * (1f - (p - 0.5f).let { kotlin.math.abs(it) } * 1.4f)).coerceIn(0f, 0.22f)),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }
        }

        val targetW = screenW * 0.88f
        val targetH = screenH * 0.72f
        val targetLeft = (screenW - targetW) / 2f
        val targetTop = (screenH - targetH) / 2f

        val startW = srcRect.width.coerceAtLeast(64f)
        val startH = srcRect.height.coerceAtLeast(64f)

        val currentW = lerpFloat(startW, targetW, p).coerceAtLeast(36f)
        val currentH = lerpFloat(startH, targetH, p).coerceAtLeast(36f)

        val styleOffsetX = when (transition.style) {
            TransitionEffectStyle.SLIDE_SCALE -> (1f - p) * screenW * 0.22f
            TransitionEffectStyle.PARALLAX_DEPTH -> (1f - p) * 48f
            else -> 0f
        }
        val styleOffsetY = when (transition.style) {
            TransitionEffectStyle.SLIDE_SCALE -> (1f - p) * 64f
            TransitionEffectStyle.ROTATE_POP -> -(p * 24f)
            else -> 0f
        }

        val currentX = lerpFloat(srcRect.left, targetLeft, p) + styleOffsetX
        val currentY = lerpFloat(srcRect.top, targetTop, p) + styleOffsetY

        val scaleFactor = when (transition.style) {
            TransitionEffectStyle.ZOOM_REVEAL -> 0.72f + p * 0.28f
            TransitionEffectStyle.ROTATE_POP -> 0.82f + p * 0.22f
            TransitionEffectStyle.CLIP_IRIS -> 0.90f + p * 0.10f
            else -> 1f
        }

        val rotation = if (cfg.parallelRotation || transition.style == TransitionEffectStyle.ROTATE_POP) {
            val dir = if (transition.isOpening) 1f else -1f
            (1f - p) * cfg.rotationDegrees * dir
        } else {
            0f
        }

        val cornerDp = if (cfg.parallelClipMorph) {
            lerpFloat(28f, 18f, p.coerceIn(0f, 1f)).dp
        } else {
            24.dp
        }

        val cardAlpha = (0.35f + p * 0.65f).coerceIn(0f, 1f)
        val bmp = iconBitmapProvider(transition.packageName)

        Box(
            modifier = Modifier
                .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
                .size(
                    width = with(density) { currentW.toDp() },
                    height = with(density) { currentH.toDp() }
                )
                .scale(scaleFactor)
                .rotate(rotation)
                .clip(RoundedCornerShape(cornerDp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = (0.92f * cardAlpha).coerceIn(0f, 0.96f)),
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = (0.85f * cardAlpha).coerceIn(0f, 0.92f))
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = transition.label,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(
                    text = transition.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t
