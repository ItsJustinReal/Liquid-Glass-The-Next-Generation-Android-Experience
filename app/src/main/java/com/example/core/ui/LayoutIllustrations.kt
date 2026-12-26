package com.example.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.GlassTheme

/**
 * Miniature phone-frame illustrations for Classic and Unified layout options
 * matching Reference 03 using Compose Canvas.
 */
@Composable
fun LayoutPreviewOption(
    label: String,
    isClassic: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette
    val outlineColor = if (isSelected) palette.accentBlue else palette.secondaryText.copy(alpha = 0.68f)
    val fillTint = if (isSelected) palette.accentBlue.copy(alpha = 0.14f) else Color(0xFFE5E5EC).copy(alpha = if (palette.isDark) 0.12f else 0.55f)
    val detailColor = if (isSelected) palette.accentBlue.copy(alpha = 0.42f) else palette.secondaryText.copy(alpha = 0.36f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .testTag("layout_option_${label.lowercase()}")
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(width = 64.dp, height = 84.dp)) {
            val stroke = if (isSelected) 2.2.dp.toPx() else 1.5.dp.toPx()
            val inset = stroke / 2f
            val corner = 12.dp.toPx()
            val rectSize = Size(size.width - stroke, size.height - stroke)

            drawRoundRect(
                color = fillTint,
                topLeft = Offset(inset, inset),
                size = rectSize,
                cornerRadius = CornerRadius(corner, corner)
            )
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(inset, inset),
                size = rectSize,
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = stroke)
            )

            // Speaker pill at top
            val speakerW = size.width * 0.34f
            val speakerH = 2.6.dp.toPx()
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset((size.width - speakerW) / 2f, 8.dp.toPx()),
                size = Size(speakerW, speakerH),
                cornerRadius = CornerRadius(speakerH / 2f, speakerH / 2f)
            )

            if (isClassic) {
                // Classic layout: horizontal rows inside phone outline
                val startY = 44.dp.toPx()
                val lineW = size.width * 0.72f
                val lineX = (size.width - lineW) / 2f
                val lineH = 3.5.dp.toPx()
                repeat(4) { i ->
                    drawRoundRect(
                        color = detailColor,
                        topLeft = Offset(lineX, startY + i * 8.dp.toPx()),
                        size = Size(lineW, lineH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            } else {
                // Unified layout: 3 miniature top blocks + bottom content lines
                val gap = 4.dp.toPx()
                val padX = 8.dp.toPx()
                val boxW = (size.width - padX * 2f - gap * 2f) / 3f
                val boxH = 14.dp.toPx()
                val boxY = 18.dp.toPx()
                repeat(3) { i ->
                    drawRoundRect(
                        color = detailColor,
                        topLeft = Offset(padX + i * (boxW + gap), boxY),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
                val lineW = size.width * 0.72f
                val lineX = (size.width - lineW) / 2f
                val lineH = 3.dp.toPx()
                val startY = 50.dp.toPx()
                repeat(3) { i ->
                    drawRoundRect(
                        color = detailColor,
                        topLeft = Offset(lineX, startY + i * 7.5.dp.toPx()),
                        size = Size(lineW, lineH),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(palette.accentBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, palette.secondaryText.copy(alpha = 0.75f), CircleShape)
            )
        }
    }
}
