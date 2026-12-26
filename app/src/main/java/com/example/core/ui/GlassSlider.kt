package com.example.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme

/**
 * Custom iOS-inspired slider matching References 01 and 05:
 * thin colored active track, neutral inactive track, and large white pill-shaped thumb.
 */
@Composable
fun GlassSliderRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    activeTrackColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val density = LocalDensity.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = GlassTextStyles.RowTitle,
                    color = palette.primaryText
                )
            }
            Text(
                text = valueText,
                style = GlassTextStyles.RowValue,
                color = palette.secondaryText
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val thumbWidth = 42.dp
        val thumbHeight = 26.dp
        val trackHeight = 6.dp
        val thumbWidthPx = with(density) { thumbWidth.toPx() }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                }
                .pointerInput(valueRange) {
                    detectTapGestures { offset ->
                        val usable = (size.width - thumbWidthPx).coerceAtLeast(1f)
                        val newFrac = ((offset.x - thumbWidthPx / 2f) / usable).coerceIn(0f, 1f)
                        latestOnChange(valueRange.start + newFrac * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val usable = (size.width - thumbWidthPx).coerceAtLeast(1f)
                        val newFrac = ((change.position.x - thumbWidthPx / 2f) / usable).coerceIn(0f, 1f)
                        latestOnChange(valueRange.start + newFrac * span)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val usableDp = (maxWidth - thumbWidth).coerceAtLeast(0.dp)
            val thumbOffsetX = usableDp * fraction

            // Inactive track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(trackHeight / 2))
                    .background(if (palette.isDark) Color(0xFF2B2B30) else Color(0xFFE0DFE7))
            )

            // Active track
            Box(
                modifier = Modifier
                    .width(thumbOffsetX + thumbWidth / 2)
                    .height(trackHeight)
                    .clip(RoundedCornerShape(trackHeight / 2))
                    .background(activeTrackColor)
            )

            // Large white pill thumb
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetX)
                    .width(thumbWidth)
                    .height(thumbHeight)
                    .shadow(
                        elevation = 5.dp,
                        shape = RoundedCornerShape(thumbHeight / 2),
                        ambientColor = Color.Black.copy(alpha = 0.20f),
                        spotColor = Color.Black.copy(alpha = 0.22f)
                    )
                    .clip(RoundedCornerShape(thumbHeight / 2))
                    .background(Color.White)
            )
        }
    }
}
