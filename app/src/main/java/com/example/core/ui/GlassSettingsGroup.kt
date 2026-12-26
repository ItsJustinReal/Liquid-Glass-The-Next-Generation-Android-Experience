package com.example.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme

@Composable
fun GlassSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette
    Text(
        text = title.uppercase(),
        style = GlassTextStyles.SectionHeader,
        color = palette.secondaryText,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = GlassDimensions.SettingsCardMargin + 14.dp,
                end = GlassDimensions.SettingsCardMargin,
                bottom = 8.dp
            )
    )
}

@Composable
fun GlassSettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = GlassTheme.palette
    val shape = RoundedCornerShape(GlassDimensions.RadiusCard)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = GlassDimensions.SettingsCardMargin)
            .then(
                if (palette.isDark) {
                    Modifier
                        .clip(shape)
                        .background(palette.cardSurface)
                        .border(BorderStroke(0.5.dp, Color(0xFF1F1F24)), shape)
                } else {
                    Modifier
                        .shadow(
                            elevation = 6.dp,
                            shape = shape,
                            ambientColor = Color.Black.copy(alpha = 0.05f),
                            spotColor = Color.Black.copy(alpha = 0.05f)
                        )
                        .clip(shape)
                        .background(palette.cardSurface.copy(alpha = 0.94f))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)), shape)
                }
            ),
        content = content
    )
}

@Composable
fun GlassSettingsDivider(
    indentStart: Boolean = false
) {
    val palette = GlassTheme.palette
    HorizontalDivider(
        modifier = Modifier.padding(
            start = if (indentStart) 54.dp else 18.dp,
            end = 18.dp
        ),
        thickness = 0.6.dp,
        color = palette.separator
    )
}

@Composable
fun GlassSettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    valueColor: Color? = null,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color? = null,
    titleColor: Color? = null,
    showChevron: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = GlassTheme.palette
    val rowModifier = modifier
        .fillMaxWidth()
        .heightIn(min = GlassDimensions.SettingsRowHeight)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(
            horizontal = GlassDimensions.SettingsRowHorizontalPadding,
            vertical = if (subtitle != null) 12.dp else 10.dp
        )

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = title,
                    tint = leadingIconTint ?: palette.accentBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = GlassTextStyles.RowTitle,
                    color = titleColor ?: palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = GlassTextStyles.RowSubtitle,
                        color = palette.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (value != null) {
                Text(
                    text = value,
                    style = GlassTextStyles.RowValue,
                    color = valueColor ?: palette.secondaryText,
                    fontWeight = if (valueColor != null) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1
                )
            }
            if (trailingContent != null) {
                trailingContent()
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.secondaryText.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
