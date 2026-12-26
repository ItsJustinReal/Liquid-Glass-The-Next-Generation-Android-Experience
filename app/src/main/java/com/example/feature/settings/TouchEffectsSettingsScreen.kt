package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.SoundEvent
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.CircularGlassButton
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.GlassSettingsRow
import com.example.core.ui.GlassSliderRow
import com.example.core.ui.GlassSwitch
import com.example.core.ui.TouchEffectSettings
import com.example.core.ui.TouchEffectStyle
import java.util.Locale

@Composable
fun TouchEffectsSettingsScreen(
    settings: TouchEffectSettings,
    onUpdate: (TouchEffectSettings) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val palette = GlassTheme.palette
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("touch_effects_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                        contentDescription = stringResource(R.string.action_back),
                        tint = palette.primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.touch_settings_title),
                        style = GlassTextStyles.NavTitle,
                        color = palette.primaryText
                    )
                }
                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("touch_effects_reset_top")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.touch_reset_all),
                        tint = palette.accentBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(top = 12.dp, bottom = 44.dp),
                verticalArrangement = Arrangement.spacedBy(GlassDimensions.SettingsGroupSpacing)
            ) {
                // LIVE CIRCULAR PREVIEW
                item(key = "touch_preview") {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = GlassDimensions.SettingsCardMargin)
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        palette.callGradientTop,
                                        palette.callGradientMid,
                                        palette.callGradientBottom
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularGlassButton(
                                size = 76.dp,
                                backgroundColor = Color.White.copy(alpha = 0.22f),
                                borderColor = Color.White.copy(alpha = 0.42f),
                                soundEvent = SoundEvent.BUTTON,
                                modifier = Modifier.testTag("touch_effects_preview_button"),
                                onClick = { }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = stringResource(R.string.touch_preview_label),
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.touch_preview_label),
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // ENABLE & STYLE
                item(key = "touch_general") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.touch_section_style))
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.touch_enable_toggle),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.enabled,
                                        onCheckedChange = { onUpdate(settings.copy(enabled = it)) },
                                        modifier = Modifier.testTag("switch_touch_enabled")
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.touch_haptics_toggle),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.hapticFeedback,
                                        onCheckedChange = { onUpdate(settings.copy(hapticFeedback = it)) }
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TouchEffectStyle.entries.forEach { style ->
                                    val selected = settings.style == style
                                    Row(
                                        modifier = Modifier
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(if (selected) palette.accentBlue else palette.unselectedSegmentTrack)
                                            .clickable { onUpdate(settings.copy(style = style)) }
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = localizedTouchStyleLabel(style),
                                            color = if (selected) Color.White else palette.primaryText,
                                            fontSize = 14.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // RIPPLE COLOR PRESETS
                item(key = "touch_color") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.touch_section_color))
                        GlassSettingsGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                TouchEffectSettings.COLOR_PRESETS.forEach { hex ->
                                    val selected = settings.rippleColorHex == hex
                                    val swatchColor = Color(hex)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onUpdate(settings.copy(rippleColorHex = hex)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 36.dp else 30.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    BorderStroke(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) palette.accentBlue else palette.separator
                                                    ),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = if (hex == 0xFFFFFFFF) Color(0xFF142A36) else Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TUNING SLIDERS
                item(key = "touch_sliders") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.touch_section_tuning))
                        GlassSettingsGroup {
                            GlassSliderRow(
                                icon = Icons.Rounded.Opacity,
                                iconTint = palette.accentBlue,
                                label = stringResource(R.string.touch_opacity),
                                valueText = "${(settings.rippleOpacity * 100).toInt()}%",
                                value = settings.rippleOpacity,
                                valueRange = 0.08f..0.65f,
                                activeTrackColor = palette.accentBlue,
                                onValueChange = { onUpdate(settings.copy(rippleOpacity = it)) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.OpenInFull,
                                iconTint = Color(0xFF5E5CE6),
                                label = stringResource(R.string.touch_size),
                                valueText = "${(settings.rippleSizeScale * 100).toInt()}%",
                                value = settings.rippleSizeScale,
                                valueRange = 0.7f..1.3f,
                                activeTrackColor = Color(0xFF5E5CE6),
                                onValueChange = { onUpdate(settings.copy(rippleSizeScale = it)) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.Speed,
                                iconTint = palette.accentGreen,
                                label = stringResource(R.string.touch_duration),
                                valueText = "${settings.animationDurationMs} ms",
                                value = settings.animationDurationMs.toFloat(),
                                valueRange = 80f..420f,
                                activeTrackColor = palette.accentGreen,
                                onValueChange = { onUpdate(settings.copy(animationDurationMs = it.toInt())) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.TouchApp,
                                iconTint = Color(0xFFFF9500),
                                label = stringResource(R.string.touch_press_scale),
                                valueText = String.format(Locale.US, "%.2fx", settings.pressScale),
                                value = settings.pressScale,
                                valueRange = 0.90f..0.99f,
                                activeTrackColor = Color(0xFFFF9500),
                                onValueChange = { onUpdate(settings.copy(pressScale = it)) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.AutoAwesome,
                                iconTint = Color(0xFF00B4D8),
                                label = stringResource(R.string.touch_highlight),
                                valueText = "${(settings.highlightIntensity * 100).toInt()}%",
                                value = settings.highlightIntensity,
                                valueRange = 0.05f..0.55f,
                                activeTrackColor = Color(0xFF00B4D8),
                                onValueChange = { onUpdate(settings.copy(highlightIntensity = it)) }
                            )
                        }
                    }
                }

                item(key = "touch_reset") {
                    Spacer(modifier = Modifier.height(4.dp))
                    GlassSettingsGroup {
                        GlassSettingsRow(
                            title = stringResource(R.string.touch_reset_all),
                            leadingIcon = Icons.Rounded.Refresh,
                            leadingIconTint = palette.accentRed,
                            titleColor = palette.accentRed,
                            modifier = Modifier.testTag("touch_reset_row"),
                            onClick = onReset
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun localizedTouchStyleLabel(style: TouchEffectStyle): String {
    return when (style) {
        TouchEffectStyle.CIRCULAR_RIPPLE -> stringResource(R.string.touch_style_circular_ripple)
        TouchEffectStyle.LIQUID_GLASS_HIGHLIGHT -> stringResource(R.string.touch_style_liquid_glass)
        TouchEffectStyle.ELASTIC_PRESS -> stringResource(R.string.touch_style_elastic)
        TouchEffectStyle.MINIMAL_FADE -> stringResource(R.string.touch_style_minimal)
        TouchEffectStyle.NO_ANIMATION -> stringResource(R.string.touch_style_none)
    }
}
