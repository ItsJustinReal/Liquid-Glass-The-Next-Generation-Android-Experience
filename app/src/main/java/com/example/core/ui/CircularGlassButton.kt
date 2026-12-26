package com.example.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.audio.LocalSoundPlayer
import com.example.core.audio.SoundEvent

/**
 * Reusable perfectly circular Liquid Glass interactive button.
 *
 * Strictly enforces modifier order:
 *   size -> graphicsLayer(scale) -> shadow(CircleShape) -> clip(CircleShape)
 *   -> background/border -> combinedClickable(bounded circular ripple)
 *
 * This guarantees circular touch ripples NEVER leak into rectangular/square highlights,
 * respects Android reduced-motion settings, applies smooth press scale & glass highlight,
 * and triggers optional haptics + SoundEvent feedback.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CircularGlassButton(
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    backgroundColor: Color = Color.White.copy(alpha = 0.20f),
    borderColor: Color = Color.White.copy(alpha = 0.34f),
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 0.dp,
    shadowColor: Color = Color.Black.copy(alpha = 0.16f),
    rippleColorOverride: Color? = null,
    soundEvent: SoundEvent? = SoundEvent.BUTTON,
    enablePressScale: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val touchSettings = LocalTouchEffectSettings.current
    val playSound = LocalSoundPlayer.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animationsActive = touchSettings.enabled &&
        !reducedMotion &&
        touchSettings.style != TouchEffectStyle.NO_ANIMATION

    val targetScale = when {
        !animationsActive || !enablePressScale || !isPressed -> 1.0f
        touchSettings.style == TouchEffectStyle.ELASTIC_PRESS -> (touchSettings.pressScale - 0.03f).coerceIn(0.88f, 0.99f)
        touchSettings.style == TouchEffectStyle.MINIMAL_FADE -> 0.985f
        else -> touchSettings.pressScale.coerceIn(0.90f, 0.99f)
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (!animationsActive) {
            tween(0)
        } else {
            spring(
                dampingRatio = if (touchSettings.style == TouchEffectStyle.ELASTIC_PRESS) {
                    Spring.DampingRatioLowBouncy
                } else {
                    Spring.DampingRatioMediumBouncy
                },
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "circle_btn_scale"
    )

    val highlightAlpha by animateFloatAsState(
        targetValue = if (isPressed && animationsActive) {
            when (touchSettings.style) {
                TouchEffectStyle.LIQUID_GLASS_HIGHLIGHT -> touchSettings.highlightIntensity.coerceIn(0.05f, 0.6f)
                TouchEffectStyle.MINIMAL_FADE -> (touchSettings.highlightIntensity * 0.65f).coerceIn(0.04f, 0.4f)
                TouchEffectStyle.ELASTIC_PRESS -> (touchSettings.highlightIntensity * 0.55f).coerceIn(0.04f, 0.4f)
                else -> 0f
            }
        } else 0f,
        animationSpec = tween(durationMillis = touchSettings.animationDurationMs.coerceIn(80, 420)),
        label = "circle_btn_highlight"
    )

    val resolvedRippleColor = (rippleColorOverride ?: Color(touchSettings.rippleColorHex))
        .copy(alpha = touchSettings.rippleOpacity.coerceIn(0.08f, 0.65f))

    val showRipple = touchSettings.enabled &&
        touchSettings.style != TouchEffectStyle.NO_ANIMATION &&
        touchSettings.style != TouchEffectStyle.MINIMAL_FADE

    val indication = if (showRipple) {
        ripple(
            bounded = true,
            radius = (size / 2f) * touchSettings.rippleSizeScale.coerceIn(0.7f, 1.3f),
            color = resolvedRippleColor
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = CircleShape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(backgroundColor, CircleShape)
            .border(BorderStroke(borderWidth, borderColor), CircleShape)
            .drawWithContent {
                drawContent()
                if (highlightAlpha > 0.005f) {
                    val radius = this.size.minDimension * 0.68f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = highlightAlpha),
                                Color.White.copy(alpha = highlightAlpha * 0.35f),
                                Color.Transparent
                            ),
                            center = Offset(this.size.width / 2f, this.size.height * 0.38f),
                            radius = radius
                        )
                    )
                }
            }
            .combinedClickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = indication,
                onClick = {
                    if (touchSettings.hapticFeedback) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    if (soundEvent != null) playSound(soundEvent)
                    onClick()
                },
                onLongClick = if (onLongClick != null) {
                    {
                        if (touchSettings.hapticFeedback) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        if (soundEvent != null) playSound(soundEvent)
                        onLongClick()
                    }
                } else null
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}
