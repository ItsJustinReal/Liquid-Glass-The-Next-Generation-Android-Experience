package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.SoundEvent
import com.example.core.audio.SoundSettings
import com.example.core.audio.SoundTheme
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.GlassSettingsRow
import com.example.core.ui.GlassSliderRow
import com.example.core.ui.GlassSwitch

@Composable
fun SoundSettingsScreen(
    settings: SoundSettings,
    onUpdate: (SoundSettings) -> Unit,
    onPreviewSound: (SoundEvent, SoundTheme?) -> Unit,
    onValidateCustomUri: (String) -> Boolean,
    onReset: () -> Unit,
    onShowFeedback: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = GlassTheme.palette
    val context = LocalContext.current
    var pickingForKeypad by remember { mutableStateOf(true) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val uriString = uri.toString()
        if (!onValidateCustomUri(uriString)) {
            onShowFeedback(context.getString(R.string.sound_custom_invalid))
            return@rememberLauncherForActivityResult
        }
        val displayName = resolveDocumentName(context, uri) ?: context.getString(R.string.sound_custom_label)
        val updated = if (pickingForKeypad) {
            settings.copy(customKeypadSoundUri = uriString, customKeypadSoundName = displayName)
        } else {
            settings.copy(customButtonSoundUri = uriString, customButtonSoundName = displayName)
        }
        onUpdate(updated)
        onShowFeedback(context.getString(R.string.sound_custom_saved, displayName))
    }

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
                    modifier = Modifier.testTag("sound_settings_back")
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
                        text = stringResource(R.string.sound_settings_title),
                        style = GlassTextStyles.NavTitle,
                        color = palette.primaryText
                    )
                }
                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("sound_settings_reset_top")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.sound_reset_all),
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
                // MASTER & HAPTICS
                item(key = "sound_master") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.sound_section_general))
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.sound_master_toggle),
                                subtitle = stringResource(R.string.sound_master_desc),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.masterEnabled,
                                        onCheckedChange = { onUpdate(settings.copy(masterEnabled = it)) },
                                        modifier = Modifier.testTag("switch_sound_master")
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.sound_haptics_toggle),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.hapticsEnabled,
                                        onCheckedChange = { onUpdate(settings.copy(hapticsEnabled = it)) }
                                    )
                                }
                            )
                        }
                    }
                }

                // SOUND THEME
                item(key = "sound_theme") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.sound_section_theme))
                        GlassSettingsGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SoundTheme.entries.forEach { theme ->
                                        val isSelected = settings.theme == theme
                                        Row(
                                            modifier = Modifier
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(
                                                    if (isSelected) palette.accentBlue
                                                    else palette.unselectedSegmentTrack
                                                )
                                                .clickable {
                                                    onUpdate(settings.copy(theme = theme))
                                                    if (theme != SoundTheme.SILENT) {
                                                        onPreviewSound(SoundEvent.BUTTON, theme)
                                                    }
                                                }
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = localizedSoundThemeLabel(theme),
                                                color = if (isSelected) Color.White else palette.primaryText,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                GlassSettingsRow(
                                    title = stringResource(R.string.sound_preview_button),
                                    leadingIcon = Icons.Rounded.PlayArrow,
                                    leadingIconTint = palette.accentBlue,
                                    showChevron = false,
                                    modifier = Modifier.testTag("sound_preview_btn"),
                                    onClick = { onPreviewSound(SoundEvent.BUTTON, null) }
                                )
                            }
                        }
                    }
                }

                // CATEGORIES
                item(key = "sound_categories") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.sound_section_categories))
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.sound_keypad_toggle),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.keypadEnabled,
                                        onCheckedChange = { onUpdate(settings.copy(keypadEnabled = it)) },
                                        modifier = Modifier.testTag("switch_sound_keypad")
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.sound_buttons_toggle),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.buttonEnabled,
                                        onCheckedChange = { onUpdate(settings.copy(buttonEnabled = it)) }
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.sound_screen_touch_toggle),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.screenTouchEnabled,
                                        onCheckedChange = { onUpdate(settings.copy(screenTouchEnabled = it)) }
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.sound_navigation_toggle),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.navigationEnabled,
                                        onCheckedChange = { onUpdate(settings.copy(navigationEnabled = it)) }
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.sound_incall_toggle),
                                subtitle = stringResource(R.string.sound_incall_note),
                                trailingContent = {
                                    GlassSwitch(
                                        checked = settings.inCallSoundsEnabled,
                                        onCheckedChange = { onUpdate(settings.copy(inCallSoundsEnabled = it)) }
                                    )
                                }
                            )
                        }
                    }
                }

                // VOLUMES
                item(key = "sound_volumes") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.sound_section_volume))
                        GlassSettingsGroup {
                            GlassSliderRow(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                iconTint = palette.accentBlue,
                                label = stringResource(R.string.sound_volume_master),
                                valueText = "${(settings.masterVolume * 100).toInt()}%",
                                value = settings.masterVolume,
                                valueRange = 0f..1f,
                                activeTrackColor = palette.accentBlue,
                                onValueChange = { onUpdate(settings.copy(masterVolume = it)) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.Dialpad,
                                iconTint = palette.accentGreen,
                                label = stringResource(R.string.sound_volume_keypad),
                                valueText = "${(settings.keypadVolume * 100).toInt()}%",
                                value = settings.keypadVolume,
                                valueRange = 0f..1f,
                                activeTrackColor = palette.accentGreen,
                                onValueChange = { onUpdate(settings.copy(keypadVolume = it)) }
                            )
                            GlassSettingsDivider()
                            GlassSliderRow(
                                icon = Icons.Rounded.PhoneInTalk,
                                iconTint = Color(0xFF5E5CE6),
                                label = stringResource(R.string.sound_volume_incall),
                                valueText = "${(settings.inCallVolume * 100).toInt()}%",
                                value = settings.inCallVolume,
                                valueRange = 0f..1f,
                                activeTrackColor = Color(0xFF5E5CE6),
                                onValueChange = { onUpdate(settings.copy(inCallVolume = it)) }
                            )
                        }
                    }
                }

                // CUSTOM SOUND FILE PICKER (ZERO-PERMISSION OpenDocument)
                item(key = "sound_custom") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.sound_section_custom))
                        GlassSettingsGroup {
                            CustomSoundRow(
                                title = stringResource(R.string.sound_custom_keypad),
                                fileName = settings.customKeypadSoundName,
                                onPick = {
                                    pickingForKeypad = true
                                    runCatching { audioPicker.launch(arrayOf("audio/*")) }
                                        .onFailure { onShowFeedback(context.getString(R.string.sound_custom_invalid)) }
                                },
                                onPreview = { onPreviewSound(SoundEvent.KEYPAD, null) },
                                onRemove = {
                                    onUpdate(settings.copy(customKeypadSoundUri = null, customKeypadSoundName = null))
                                }
                            )
                            GlassSettingsDivider()
                            CustomSoundRow(
                                title = stringResource(R.string.sound_custom_buttons),
                                fileName = settings.customButtonSoundName,
                                onPick = {
                                    pickingForKeypad = false
                                    runCatching { audioPicker.launch(arrayOf("audio/*")) }
                                        .onFailure { onShowFeedback(context.getString(R.string.sound_custom_invalid)) }
                                },
                                onPreview = { onPreviewSound(SoundEvent.BUTTON, null) },
                                onRemove = {
                                    onUpdate(settings.copy(customButtonSoundUri = null, customButtonSoundName = null))
                                }
                            )
                        }
                    }
                }

                // RESET
                item(key = "sound_reset") {
                    GlassSettingsGroup {
                        GlassSettingsRow(
                            title = stringResource(R.string.sound_reset_all),
                            leadingIcon = Icons.Rounded.Refresh,
                            leadingIconTint = palette.accentRed,
                            titleColor = palette.accentRed,
                            modifier = Modifier.testTag("sound_reset_row"),
                            onClick = onReset
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomSoundRow(
    title: String,
    fileName: String?,
    onPick: () -> Unit,
    onPreview: () -> Unit,
    onRemove: () -> Unit
) {
    val palette = GlassTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (fileName != null) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = palette.accentBlue,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = GlassTextStyles.RowTitle,
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = fileName ?: stringResource(R.string.sound_custom_choose),
                fontSize = 13.sp,
                color = palette.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onPreview) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.sound_preview_button),
                tint = palette.accentBlue
            )
        }
        if (fileName != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.sound_custom_remove),
                    tint = palette.accentRed
                )
            }
        }
    }
}

@Composable
private fun localizedSoundThemeLabel(theme: SoundTheme): String {
    return when (theme) {
        SoundTheme.DEFAULT -> stringResource(R.string.sound_theme_default)
        SoundTheme.SOFT_CLICK -> stringResource(R.string.sound_theme_soft_click)
        SoundTheme.GLASS_TAP -> stringResource(R.string.sound_theme_glass_tap)
        SoundTheme.DIGITAL -> stringResource(R.string.sound_theme_digital)
        SoundTheme.BUBBLE -> stringResource(R.string.sound_theme_bubble)
        SoundTheme.MINIMAL -> stringResource(R.string.sound_theme_minimal)
        SoundTheme.SILENT -> stringResource(R.string.sound_theme_silent)
    }
}

private fun resolveDocumentName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
