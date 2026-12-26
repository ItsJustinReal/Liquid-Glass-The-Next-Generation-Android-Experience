package com.example.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.GlassTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Reusable iOS-inspired Liquid Glass slide-to-action button (e.g., "slide to answer" or "slide to apply").
 * Drags smoothly with spring snap-back if released before threshold and haptic feedback on completion.
 */
@Composable
fun GlassSlideButton(
    text: String,
    onSlideComplete: () -> Unit,
    modifier: Modifier = Modifier,
    completedText: String = "Done",
    thumbIcon: ImageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
    accentColor: Color? = null,
    trackColorOverride: Color? = null,
    textColorOverride: Color? = null,
    height: Dp = 62.dp,
    resetAfterMs: Long = 1200L,
    testTag: String = "glass_slide_button"
) {
    val palette = GlassTheme.palette
    val resolvedAccent = accentColor ?: palette.accentBlue
    val resolvedTextColor = textColorOverride ?: palette.primaryText
    val resolvedTrack = trackColorOverride ?: if (palette.isDark) {
        Color(0xFF17181E).copy(alpha = 0.88f)
    } else {
        Color(0xFFE7E6F0).copy(alpha = 0.90f)
    }

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var isCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(isCompleted) {
        if (isCompleted && resetAfterMs > 0L) {
            delay(resetAfterMs)
            offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            isCompleted = false
        }
    }

    val shimmerTransition = rememberInfiniteTransition(label = "slide_shimmer")
    val shimmerProgress by shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val trackPadding = 5.dp
    val thumbSize = height - trackPadding * 2
    val pillShape = RoundedCornerShape(height / 2)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(pillShape)
            .background(resolvedTrack)
            .border(
                BorderStroke(
                    width = 1.dp,
                    color = if (palette.isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.88f)
                ),
                shape = pillShape
            )
            .testTag(testTag),
        contentAlignment = Alignment.CenterStart
    ) {
        val maxOffsetPx = with(density) { (maxWidth - thumbSize - trackPadding * 2).coerceAtLeast(0.dp).toPx() }
        val progress = if (maxOffsetPx > 0f) (offsetX.value / maxOffsetPx).coerceIn(0f, 1f) else 0f

        // Smooth tinted fill trailing behind the dragged thumb
        if (progress > 0.01f) {
            val fillWidth = thumbSize + trackPadding * 2 + with(density) { offsetX.value.toDp() }
            Box(
                modifier = Modifier
                    .width(fillWidth)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                resolvedAccent.copy(alpha = 0.28f),
                                resolvedAccent.copy(alpha = 0.14f + progress * 0.25f)
                            )
                        )
                    )
            )
        }

        // Centered shimmer label
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = thumbSize + 10.dp)
                .alpha((1f - progress * 1.35f).coerceIn(if (isCompleted) 1f else 0f, 1f)),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Text(
                    text = completedText,
                    color = resolvedAccent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val shimmerStart = (shimmerProgress - 0.25f) * 600f
                val shimmerEnd = (shimmerProgress + 0.25f) * 600f
                Text(
                    text = text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = androidx.compose.ui.text.TextStyle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                resolvedTextColor.copy(alpha = 0.52f),
                                resolvedTextColor,
                                resolvedTextColor.copy(alpha = 0.52f)
                            ),
                            start = Offset(shimmerStart, 0f),
                            end = Offset(shimmerEnd, 0f)
                        )
                    )
                )
            }
        }

        // Draggable Liquid Glass thumb knob
        Box(
            modifier = Modifier
                .padding(start = trackPadding)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(thumbSize)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.24f),
                    spotColor = Color.Black.copy(alpha = 0.26f)
                )
                .clip(CircleShape)
                .background(
                    if (isCompleted) resolvedAccent else Color.White
                )
                .border(
                    BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                    CircleShape
                )
                .pointerInput(maxOffsetPx, isCompleted) {
                    if (isCompleted || maxOffsetPx <= 0f) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (offsetX.value >= maxOffsetPx * 0.82f) {
                                    offsetX.animateTo(maxOffsetPx, tween(140))
                                    isCompleted = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSlideComplete()
                                } else {
                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (offsetX.value + dragAmount).coerceIn(0f, maxOffsetPx)
                            scope.launch { offsetX.snapTo(next) }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Rounded.Check else thumbIcon,
                contentDescription = text,
                tint = if (isCompleted) Color.White else resolvedAccent,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
