package com.example.feature.glasslab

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LensBlur
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.glass.GlassDefaults
import com.example.core.glass.GlassOptics
import com.example.core.glass.GlassPreset
import com.example.core.glass.RenderQuality
import com.example.core.glass.RimGlow
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSegmentedControl
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.GlassSettingsRow
import com.example.core.ui.GlassSliderRow
import com.example.core.ui.GlassSwitch
import java.util.Locale

/**
 * Full continuous Glass Lab screen combining Reference 01 (Dark Mode upper portion)
 * and Reference 05 (Light Mode lower portion).
 */
@Composable
fun GlassLabScreen(
    optics: GlassOptics,
    onSelectPreset: (GlassPreset) -> Unit,
    onUpdateOptics: ((GlassOptics) -> GlassOptics) -> Unit,
    onCopyJson: () -> Unit,
    onImportJson: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = GlassTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header bar matching References 01 & 05
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("glass_lab_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Back",
                    tint = palette.primaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = "Glass Lab",
                style = GlassTextStyles.NavTitle,
                color = palette.primaryText
            )
            IconButton(
                onClick = onReset,
                modifier = Modifier.testTag("glass_lab_reset_top_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Reset to Balanced Glass",
                    tint = palette.accentBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Live Interactive Preview Card (Reference 01)
            item(key = "preview") {
                GlassLabLivePreview(
                    optics = optics,
                    modifier = Modifier.padding(horizontal = GlassDimensions.SettingsCardMargin)
                )
            }

            // PRESET Group (Reference 01)
            item(key = "presets") {
                Column {
                    GlassSectionHeader("PRESET")
                    GlassSettingsGroup {
                        GlassDefaults.selectablePresets.forEachIndexed { index, preset ->
                            val isSelected = optics.preset == preset
                            GlassSettingsRow(
                                title = preset.displayName,
                                subtitle = preset.description,
                                modifier = Modifier.testTag("preset_${preset.name.lowercase()}"),
                                onClick = { onSelectPreset(preset) },
                                trailingContent = {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(palette.accentBlue),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected preset",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            )
                            if (index < GlassDefaults.selectablePresets.lastIndex) {
                                GlassSettingsDivider()
                            }
                        }
                    }
                }
            }

            // OPTICS Sliders Group (References 01 & 05)
            item(key = "optics") {
                Column {
                    GlassSectionHeader("OPTICS")
                    GlassSettingsGroup {
                        GlassSliderRow(
                            icon = Icons.Outlined.Cloud,
                            iconTint = Color(0xFF4CC2F1),
                            label = "Frost",
                            valueText = String.format(Locale.US, "%.1f", optics.frost),
                            value = optics.frost,
                            valueRange = GlassOptics.FROST_MIN..GlassOptics.FROST_MAX,
                            activeTrackColor = Color(0xFF4CC2F1),
                            onValueChange = { v ->
                                onUpdateOptics { it.copy(preset = GlassPreset.CUSTOM, frost = v) }
                            }
                        )
                        GlassSettingsDivider()
                        GlassSliderRow(
                            icon = Icons.Rounded.AutoAwesome,
                            iconTint = Color(0xFF32C85A),
                            label = "Blur Sigma",
                            valueText = String.format(Locale.US, "%.1f", optics.blurSigma),
                            value = optics.blurSigma,
                            valueRange = GlassOptics.BLUR_MIN..GlassOptics.BLUR_MAX,
                            activeTrackColor = Color(0xFF32C85A),
                            onValueChange = { v ->
                                onUpdateOptics { it.copy(preset = GlassPreset.CUSTOM, blurSigma = v) }
                            }
                        )
                        GlassSettingsDivider()
                        GlassSliderRow(
                            icon = Icons.Rounded.Layers,
                            iconTint = Color(0xFF30B0C7),
                            label = "Refraction Depth",
                            valueText = String.format(Locale.US, "%.2f", optics.refractionDepth),
                            value = optics.refractionDepth,
                            valueRange = GlassOptics.REFRACTION_MIN..GlassOptics.REFRACTION_MAX,
                            activeTrackColor = Color(0xFF30B0C7),
                            onValueChange = { v ->
                                onUpdateOptics { it.copy(preset = GlassPreset.CUSTOM, refractionDepth = v) }
                            }
                        )
                        GlassSettingsDivider()
                        GlassSliderRow(
                            icon = Icons.Rounded.LensBlur,
                            iconTint = Color(0xFFFF375F),
                            label = "Dispersion",
                            valueText = String.format(Locale.US, "%.2f", optics.dispersion),
                            value = optics.dispersion,
                            valueRange = GlassOptics.DISPERSION_MIN..GlassOptics.DISPERSION_MAX,
                            activeTrackColor = Color(0xFFFF375F),
                            onValueChange = { v ->
                                onUpdateOptics { it.copy(preset = GlassPreset.CUSTOM, dispersion = v) }
                            }
                        )
                        GlassSettingsDivider()
                        GlassSliderRow(
                            icon = Icons.Rounded.Contrast,
                            iconTint = Color(0xFFFF9500),
                            label = "Saturation",
                            valueText = String.format(Locale.US, "%.2f", optics.saturation),
                            value = optics.saturation,
                            valueRange = GlassOptics.SATURATION_MIN..GlassOptics.SATURATION_MAX,
                            activeTrackColor = Color(0xFFFF9500),
                            onValueChange = { v ->
                                onUpdateOptics { it.copy(preset = GlassPreset.CUSTOM, saturation = v) }
                            }
                        )
                        GlassSettingsDivider()
                        GlassSliderRow(
                            icon = Icons.Rounded.GraphicEq,
                            iconTint = Color(0xFF685CF0),
                            label = "Refractive Index",
                            valueText = String.format(Locale.US, "%.2f", optics.refractiveIndex),
                            value = optics.refractiveIndex,
                            valueRange = GlassOptics.INDEX_MIN..GlassOptics.INDEX_MAX,
                            activeTrackColor = Color(0xFF685CF0),
                            onValueChange = { v ->
                                onUpdateOptics { it.copy(preset = GlassPreset.CUSTOM, refractiveIndex = v) }
                            }
                        )
                        GlassSettingsDivider()
                        GlassSliderRow(
                            icon = Icons.Rounded.WbSunny,
                            iconTint = Color(0xFFF5C518),
                            label = "Lens Light",
                            valueText = String.format(Locale.US, "%.2f", optics.lensLight),
                            value = optics.lensLight,
                            valueRange = GlassOptics.LIGHT_MIN..GlassOptics.LIGHT_MAX,
                            activeTrackColor = Color(0xFFF5C518),
                            onValueChange = { v ->
                                onUpdateOptics { it.copy(preset = GlassPreset.CUSTOM, lensLight = v) }
                            }
                        )
                    }
                }
            }

            // COLOR & QUALITY Group (Reference 05)
            item(key = "color_quality") {
                Column {
                    GlassSectionHeader("COLOR & QUALITY")
                    GlassSettingsGroup {
                        GlassSettingsRow(
                            title = "Dynamic Tint",
                            subtitle = "Adapts glass tint automatically to light/dark",
                            trailingContent = {
                                GlassSwitch(
                                    checked = optics.dynamicTint,
                                    onCheckedChange = { enabled ->
                                        onUpdateOptics { it.copy(dynamicTint = enabled) }
                                    },
                                    modifier = Modifier.testTag("switch_dynamic_tint")
                                )
                            }
                        )
                        GlassSettingsDivider()
                        GlassSegmentedControl(
                            label = "Render Quality",
                            options = RenderQuality.entries,
                            selectedOption = optics.renderQuality,
                            optionLabel = { it.label },
                            onSelect = { rq ->
                                onUpdateOptics { it.copy(renderQuality = rq) }
                            }
                        )
                        GlassSegmentedControl(
                            label = "Rim Glow",
                            options = RimGlow.entries,
                            selectedOption = optics.rimGlow,
                            optionLabel = { it.label },
                            onSelect = { glow ->
                                onUpdateOptics { it.copy(rimGlow = glow) }
                            }
                        )
                    }
                }
            }

            // SHARE & RESET Group (Reference 05)
            item(key = "share_reset") {
                Column {
                    GlassSectionHeader("SHARE & RESET")
                    GlassSettingsGroup {
                        GlassSettingsRow(
                            title = "Copy Optics JSON",
                            leadingIcon = Icons.Rounded.FileCopy,
                            leadingIconTint = palette.accentBlue,
                            modifier = Modifier.testTag("action_copy_optics_json"),
                            onClick = onCopyJson
                        )
                        GlassSettingsDivider(indentStart = true)
                        GlassSettingsRow(
                            title = "Import JSON from Clipboard",
                            leadingIcon = Icons.Rounded.FileDownload,
                            leadingIconTint = palette.accentBlue,
                            modifier = Modifier.testTag("action_import_optics_json"),
                            onClick = onImportJson
                        )
                        GlassSettingsDivider(indentStart = true)
                        GlassSettingsRow(
                            title = "Reset to Balanced Glass",
                            titleColor = palette.accentRed,
                            leadingIcon = Icons.Rounded.Replay,
                            leadingIconTint = palette.accentRed,
                            modifier = Modifier.testTag("action_reset_balanced"),
                            onClick = onReset
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassLabLivePreview(
    optics: GlassOptics,
    modifier: Modifier = Modifier
) {
    var selectedPreviewTab by remember { mutableIntStateOf(0) }
    val previewTabs = listOf("Calls", "Contacts", "Keypad")

    val frostNorm = (optics.frost / 30f).coerceIn(0f, 1f)
    val lightNorm = optics.lensLight.coerceIn(0f, 1f)
    val dispNorm = optics.dispersion.coerceIn(0f, 1f)
    val satBoost = ((optics.saturation - 1f) * 0.2f).coerceIn(-0.15f, 0.25f)

    val gradientColors = listOf(
        Color(0xFF0C466D),
        Color(0xFF123B91),
        Color(0xFF2836A0),
        Color(0xFF54259D),
        Color(0xFF76259A)
    )

    val borderAlpha = when (optics.rimGlow) {
        RimGlow.OFF -> 0.16f
        RimGlow.SUBTLE -> 0.34f + lightNorm * 0.20f
        RimGlow.VIVID -> 0.62f + dispNorm * 0.28f
    }.coerceIn(0.10f, 0.95f)

    val navFillAlpha = (0.12f + frostNorm * 0.28f + satBoost * 0.2f).coerceIn(0.08f, 0.48f)
    val selectedFillAlpha = (0.28f + frostNorm * 0.26f + lightNorm * 0.14f).coerceIn(0.20f, 0.72f)
    val rimBrush = when (optics.rimGlow) {
        RimGlow.VIVID -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = borderAlpha),
                Color(0xFF66E2FF).copy(alpha = borderAlpha),
                Color(0xFFCE7CFF).copy(alpha = borderAlpha),
                Color.White.copy(alpha = borderAlpha * 0.6f)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = borderAlpha),
                Color.White.copy(alpha = borderAlpha * 0.38f)
            )
        )
    }

    val shape = RoundedCornerShape(GlassDimensions.RadiusPreview)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(colors = gradientColors)
            )
            .border(
                BorderStroke(
                    width = if (optics.renderQuality == RenderQuality.PREMIUM) 1.5.dp else 0.8.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = (0.12f + lightNorm * 0.28f).coerceAtMost(0.6f)),
                            Color.Transparent
                        )
                    )
                ),
                shape = shape
            )
            .padding(20.dp)
    ) {
        // Top row: preset badge pill + sparkle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = navFillAlpha * 0.9f))
                    .border(BorderStroke(1.dp, rimBrush), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = optics.preset.displayName,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.82f + lightNorm * 0.18f),
                modifier = Modifier.size(22.dp)
            )
        }

        // Bottom live segmented glass navigation preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(62.dp)
                .clip(RoundedCornerShape(31.dp))
                .background(Color.White.copy(alpha = navFillAlpha))
                .border(BorderStroke(1.1.dp, rimBrush), RoundedCornerShape(31.dp))
                .padding(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                previewTabs.forEachIndexed { index, label ->
                    val isSelected = index == selectedPreviewTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                if (isSelected) Color.White.copy(alpha = selectedFillAlpha)
                                else Color.Transparent
                            )
                            .clickable { selectedPreviewTab = index },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
