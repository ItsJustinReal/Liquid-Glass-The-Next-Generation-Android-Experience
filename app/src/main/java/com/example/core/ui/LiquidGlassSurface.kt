package com.example.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.design.GlassTheme
import com.example.core.glass.GlassOptics
import com.example.core.glass.RenderQuality
import com.example.core.glass.RimGlow

/**
 * Multi-layered Liquid Glass surface built with public Compose drawing APIs.
 * Note: Uses translucent tinting, specular highlight rims, lower-edge shading,
 * optional chromatic dispersion rim strokes, and soft ambient elevation.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadius: Dp = 24.dp,
    optics: GlassOptics = GlassTheme.optics,
    baseColorOverride: Color? = null,
    alphaMultiplier: Float = 1f,
    shadowElevation: Dp = 8.dp,
    borderWidth: Dp = 1.dp,
    isSelected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = GlassTheme.palette
    val frostNorm = (optics.frost / 30f).coerceIn(0f, 1f)
    val lightNorm = optics.lensLight.coerceIn(0f, 1f)
    val dispNorm = optics.dispersion.coerceIn(0f, 1f)
    val indexNorm = ((optics.refractiveIndex - 1.0f) / 0.8f).coerceIn(0f, 1f)

    val effectiveDark = if (optics.dynamicTint) palette.isDark else false
    val baseFill = baseColorOverride ?: if (effectiveDark) {
        if (isSelected) Color(0xFF282B36) else Color(0xFF14151B)
    } else {
        if (isSelected) Color(0xFFFFFFFF) else Color(0xFFF6F5FB)
    }

    val targetAlpha = when {
        baseColorOverride != null -> baseColorOverride.alpha * alphaMultiplier
        effectiveDark -> (0.58f + frostNorm * 0.30f).coerceIn(0.28f, 0.94f) * alphaMultiplier
        else -> (0.56f + frostNorm * 0.36f).coerceIn(0.26f, 0.95f) * alphaMultiplier
    }

    val topHighlightAlpha = if (effectiveDark) {
        (0.16f + lightNorm * 0.38f).coerceIn(0.08f, 0.65f)
    } else {
        (0.55f + lightNorm * 0.40f).coerceIn(0.35f, 0.96f)
    }

    val bottomShadeAlpha = if (effectiveDark) 0.30f else 0.08f

    val rimBrush = when (optics.rimGlow) {
        RimGlow.OFF -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = topHighlightAlpha * 0.45f),
                Color.White.copy(alpha = topHighlightAlpha * 0.12f)
            )
        )
        RimGlow.SUBTLE -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = topHighlightAlpha),
                if (effectiveDark) Color(0xFF6BB7FF).copy(alpha = 0.14f + dispNorm * 0.16f)
                else Color.White.copy(alpha = 0.45f),
                Color.White.copy(alpha = topHighlightAlpha * 0.28f)
            )
        )
        RimGlow.VIVID -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (topHighlightAlpha + 0.16f).coerceAtMost(0.95f)),
                Color(0xFF60D5FF).copy(alpha = 0.38f + dispNorm * 0.32f),
                Color(0xFFB57CFF).copy(alpha = 0.32f + dispNorm * 0.32f),
                Color.White.copy(alpha = 0.55f)
            )
        )
    }

    val showExtraLayers = optics.renderQuality != RenderQuality.MINIMAL

    Box(
        modifier = modifier
            .shadow(
                elevation = if (optics.renderQuality == RenderQuality.MINIMAL) shadowElevation * 0.6f else shadowElevation,
                shape = shape,
                ambientColor = palette.glassShadow,
                spotColor = palette.glassShadow,
                clip = false
            )
            .clip(shape)
            .background(baseFill.copy(alpha = targetAlpha))
            .drawWithContent {
                // Upper specular lens reflection
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.08f + lightNorm * (if (effectiveDark) 0.14f else 0.34f))),
                            Color.Transparent,
                            Color.Black.copy(alpha = bottomShadeAlpha * (0.35f + indexNorm * 0.45f))
                        ),
                        startY = 0f,
                        endY = size.height
                    )
                )

                // Diagonal sheen for Standard & Premium render quality
                if (showExtraLayers) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.06f + lightNorm * 0.16f),
                                Color.Transparent,
                                if (optics.renderQuality == RenderQuality.PREMIUM) {
                                    Color(0xFF7EC8FF).copy(alpha = dispNorm * 0.10f)
                                } else Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                }

                drawContent()

                // Crisp inner rim edge highlight
                val strokePx = borderWidth.toPx()
                val radiusPx = cornerRadius.toPx()
                drawRoundRect(
                    brush = rimBrush,
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = strokePx)
                )
            }
            .border(
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = if (effectiveDark) 0.10f else 0.35f)),
                shape = shape
            ),
        content = content
    )
}
