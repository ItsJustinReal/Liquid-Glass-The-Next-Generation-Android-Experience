package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSegmentedControl
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.GlassSettingsRow
import com.example.core.ui.GlassSliderRow
import com.example.core.ui.GlassSwitch
import com.example.data.preferences.CallConfirmationSettings
import java.util.Locale

@Composable
fun CallConfirmationSettingsScreen(
    settings: CallConfirmationSettings,
    onUpdate: (CallConfirmationSettings) -> Unit,
    onResetAppearance: () -> Unit,
    onPreviewPopup: () -> Unit,
    onBack: () -> Unit
) {
    val palette = GlassTheme.palette
    val accentColor = Color(settings.popupAccentHex)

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
                    modifier = Modifier.testTag("confirm_settings_back")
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
                        text = stringResource(R.string.confirm_settings_title),
                        style = GlassTextStyles.NavTitle,
                        color = palette.primaryText
                    )
                }
                IconButton(
                    onClick = onResetAppearance,
                    modifier = Modifier.testTag("confirm_settings_reset_top")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.confirm_settings_reset_appearance),
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(GlassDimensions.SettingsGroupSpacing)
            ) {
                // Live Liquid Glass Preview Card
                item(key = "preview") {
                    val cardBase = if (palette.isDark) Color(0xFF141821) else Color(0xFFFFFFFF)
                    val radius = settings.popupCornerRadius.coerceIn(16f, 44f).dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = GlassDimensions.SettingsCardMargin)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = if (palette.isDark) 0.25f else 0.14f),
                                        palette.glassSurfaceElevated
                                    )
                                )
                            )
                            .clickable { onPreviewPopup() }
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(radius))
                                .background(cardBase.copy(alpha = settings.popupTransparency))
                                .border(
                                    BorderStroke(1.dp, Color.White.copy(alpha = if (palette.isDark) 0.26f else 0.72f)),
                                    RoundedCornerShape(radius)
                                )
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (settings.showContactPicture) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("AL", color = accentColor, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(
                                text = stringResource(R.string.confirm_call_message),
                                color = palette.primaryText,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            if (settings.showPhoneNumber) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "+40 712 345 678",
                                    color = palette.secondaryText,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.separator.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(stringResource(R.string.action_cancel), color = palette.primaryText, fontSize = 12.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accentColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(stringResource(R.string.action_call), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Behavior
                item(key = "behavior") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.confirm_settings_section_behavior))
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.confirm_settings_enable),
                                subtitle = stringResource(R.string.confirm_settings_emergency_note),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.confirmBeforeCalling,
                                        onCheckedChange = { onUpdate(settings.copy(confirmBeforeCalling = it)) },
                                        modifier = Modifier.testTag("switch_confirm_before_calling")
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.confirm_settings_enable_countdown),
                                subtitle = stringResource(R.string.confirm_settings_countdown_note),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.enableCountdown,
                                        onCheckedChange = { onUpdate(settings.copy(enableCountdown = it)) },
                                        modifier = Modifier.testTag("switch_confirm_countdown")
                                    )
                                }
                            )
                            if (settings.enableCountdown) {
                                GlassSettingsDivider()
                                GlassSegmentedControl(
                                    label = stringResource(R.string.confirm_settings_countdown_duration),
                                    options = CallConfirmationSettings.ALLOWED_COUNTDOWN_SECONDS,
                                    selectedOption = settings.countdownSeconds,
                                    optionLabel = { "${it}s" },
                                    onSelect = { sec ->
                                        onUpdate(settings.copy(countdownSeconds = sec))
                                    }
                                )
                            }
                        }
                    }
                }

                // Display & Feedback
                item(key = "display") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.confirm_settings_section_display))
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.confirm_settings_show_photo),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.showContactPicture,
                                        onCheckedChange = { onUpdate(settings.copy(showContactPicture = it)) }
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.confirm_settings_show_number),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.showPhoneNumber,
                                        onCheckedChange = { onUpdate(settings.copy(showPhoneNumber = it)) }
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.confirm_settings_vibration),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.confirmationVibration,
                                        onCheckedChange = { onUpdate(settings.copy(confirmationVibration = it)) }
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.confirm_settings_sound),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.confirmationSound,
                                        onCheckedChange = { onUpdate(settings.copy(confirmationSound = it)) }
                                    )
                                }
                            )
                        }
                    }
                }

                // Appearance Customization
                item(key = "appearance") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.confirm_settings_section_appearance))
                        GlassSettingsGroup {
                            GlassSliderRow(
                                icon = Icons.Rounded.Opacity,
                                iconTint = accentColor,
                                label = stringResource(R.string.confirm_settings_transparency),
                                valueText = "${(settings.popupTransparency * 100).toInt()}%",
                                value = settings.popupTransparency,
                                valueRange = 0.45f..1.0f,
                                activeTrackColor = accentColor,
                                onValueChange = { onUpdate(settings.copy(popupTransparency = it)) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.BlurOn,
                                iconTint = accentColor,
                                label = stringResource(R.string.confirm_settings_blur),
                                valueText = "${settings.popupBlurStrength.toInt()}",
                                value = settings.popupBlurStrength,
                                valueRange = 0f..32f,
                                activeTrackColor = accentColor,
                                onValueChange = { onUpdate(settings.copy(popupBlurStrength = it)) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.RoundedCorner,
                                iconTint = accentColor,
                                label = stringResource(R.string.confirm_settings_corner_radius),
                                valueText = "${settings.popupCornerRadius.toInt()}dp",
                                value = settings.popupCornerRadius,
                                valueRange = 16f..44f,
                                activeTrackColor = accentColor,
                                onValueChange = { onUpdate(settings.copy(popupCornerRadius = it)) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.Speed,
                                iconTint = accentColor,
                                label = stringResource(R.string.confirm_settings_animation_speed),
                                valueText = String.format(Locale.US, "%.1fx", settings.popupAnimationSpeed),
                                value = settings.popupAnimationSpeed,
                                valueRange = 0.5f..1.8f,
                                activeTrackColor = accentColor,
                                onValueChange = { onUpdate(settings.copy(popupAnimationSpeed = it)) }
                            )
                            GlassSettingsDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.confirm_settings_accent_color),
                                    color = palette.primaryText,
                                    fontSize = 15.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CallConfirmationSettings.ACCENT_PRESETS.forEach { hex ->
                                        val selected = settings.popupAccentHex == hex
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { onUpdate(settings.copy(popupAccentHex = hex)) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex))
                                                    .border(
                                                        BorderStroke(if (selected) 2.5.dp else 1.dp, Color.White.copy(alpha = 0.8f)),
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.confirm_settings_reset_appearance),
                                titleColor = palette.accentRed,
                                modifier = Modifier.testTag("confirm_settings_reset_button"),
                                onClick = onResetAppearance
                            )
                        }
                    }
                }
            }
        }
    }
}
