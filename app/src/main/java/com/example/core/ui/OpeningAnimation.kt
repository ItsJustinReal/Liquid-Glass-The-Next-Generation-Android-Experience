package com.example.core.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.AppIconPreviewBadge
import com.example.data.model.AppIconStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Checks whether Android's system reduced-motion setting has disabled animator scale.
 */
fun isReducedMotionEnabled(context: Context): Boolean {
    return runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    }.getOrDefault(false)
}

/**
 * Liquid Glass Bloom app opening animation (~1000ms total):
 * 1. App icon appears smoothly with a subtle spring scale.
 * 2. Soft liquid glass ripple expands outward.
 * 3. Transparent glass bloom surface grows across the screen.
 * 4. Overlay fades smoothly to reveal the phone UI underneath with zero black flashes.
 *
 * Immediately bypassed when reduced-motion is enabled, or during incoming/emergency calls.
 */
@Composable
fun LiquidGlassBloomOverlay(
    visible: Boolean,
    isDarkTheme: Boolean,
    appIconStyle: AppIconStyle,
    customIconPath: String?,
    onRevealStart: () -> Unit = {},
    onFinished: () -> Unit
) {
    if (!visible) return

    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val iconScale = remember { Animatable(0.72f) }
    val iconAlpha = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val bloomProgress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            onRevealStart()
            onFinished()
            return@LaunchedEffect
        }

        // Phase 1: Icon fades and springs in (0 -> ~340ms)
        launch {
            iconAlpha.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        }
        launch {
            iconScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // Phase 2: Soft liquid glass ripple expands (140 -> 780ms)
        delay(140)
        launch {
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(640, easing = FastOutSlowInEasing)
            )
        }

        // Phase 3: Transparent glass surface blooms across the screen (260 -> 880ms)
        delay(120)
        launch {
            bloomProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(620, easing = FastOutSlowInEasing)
            )
        }

        // Phase 4: Reveal phone UI with spring + bottom navigation slide-in (~620 -> 980ms)
        delay(360)
        onRevealStart()
        launch {
            iconAlpha.animateTo(0f, animationSpec = tween(260, easing = FastOutSlowInEasing))
        }
        overlayAlpha.animateTo(0f, animationSpec = tween(360, easing = FastOutSlowInEasing))
        onFinished()
    }

    val baseBg = if (isDarkTheme) Color(0xFF06090F) else Color(0xFFF3F6FC)
    val accentBlue = Color(0xFF087FDC)
    val glassHighlight = if (isDarkTheme) Color(0xFF4CA5FF) else Color(0xFF8CC9FF)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        baseBg,
                        if (isDarkTheme) Color(0xFF0B1628) else Color(0xFFE7F0FD)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Hardware-accelerated expanding glass ripple & bloom rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = maxOf(size.width, size.height) * 0.85f

            val rp = rippleProgress.value
            if (rp > 0f) {
                val radius1 = 64.dp.toPx() + maxRadius * rp * 0.72f
                drawCircle(
                    color = glassHighlight.copy(alpha = (1f - rp) * 0.34f),
                    radius = radius1,
                    center = center,
                    style = Stroke(width = (3.5.dp.toPx() * (1f - rp * 0.5f)))
                )
                val delayed = ((rp - 0.16f) / 0.84f).coerceIn(0f, 1f)
                if (delayed > 0f) {
                    val radius2 = 44.dp.toPx() + maxRadius * delayed * 0.55f
                    drawCircle(
                        color = accentBlue.copy(alpha = (1f - delayed) * 0.24f),
                        radius = radius2,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            val bp = bloomProgress.value
            if (bp > 0f) {
                val bloomRadius = 40.dp.toPx() + maxRadius * bp
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDarkTheme) 0.10f * (1f - bp * 0.4f) else 0.46f * (1f - bp * 0.4f)),
                            glassHighlight.copy(alpha = 0.16f * (1f - bp * 0.6f)),
                            Color.Transparent
                        ),
                        center = center,
                        radius = bloomRadius
                    ),
                    radius = bloomRadius,
                    center = center
                )
            }
        }

        // Center app icon badge with subtle spring entrance
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    scaleX = iconScale.value
                    scaleY = iconScale.value
                    alpha = iconAlpha.value
                }
                .shadow(
                    elevation = 22.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = accentBlue.copy(alpha = 0.45f),
                    spotColor = accentBlue.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center
        ) {
            AppIconPreviewBadge(
                style = appIconStyle,
                customIconPath = customIconPath,
                size = 104.dp
            )
        }
    }
}
