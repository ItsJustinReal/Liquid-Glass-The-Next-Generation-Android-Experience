package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.SpeakerPhone
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.design.AppearanceMode
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassActionDialogOverlay
import com.example.core.ui.GlassDialogAction
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.GlassSettingsRow
import com.example.core.ui.GlassSlideButton
import com.example.core.ui.GlassSwitch
import com.example.core.ui.LayoutMode
import com.example.core.audio.SoundTheme
import com.example.data.model.AnnounceCallsMode
import com.example.data.model.AppIconPreviewBadge
import com.example.data.model.IncomingCallPresentation
import com.example.data.model.ScreenUnknownCallersMode
import com.example.data.preferences.GlassPhonePreferences

private enum class SettingsDialog {
    NONE,
    APPEARANCE,
    LAYOUT_MODE,
    INCOMING_CALLS,
    ANNOUNCE_CALLS,
    SCREEN_UNKNOWN
}

/**
 * Phone Settings screen matching Reference 02 (AMOLED Dark Mode) and
 * References 08, 09, 10 (Light Mode with reusable glass action dialogs).
 */
@Composable
fun PhoneSettingsScreen(
    prefs: GlassPhonePreferences,
    isDefaultDialer: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onSelectAppearance: (AppearanceMode) -> Unit,
    onSelectLayoutMode: (LayoutMode) -> Unit,
    onSelectIncomingCalls: (IncomingCallPresentation) -> Unit,
    onSelectAnnounceCalls: (AnnounceCallsMode) -> Unit,
    onSelectScreenUnknown: (ScreenUnknownCallersMode) -> Unit,
    onToggleFilterUnknown: (Boolean) -> Unit,
    onToggleFilterSpam: (Boolean) -> Unit,
    onToggleTapRecents: (Boolean) -> Unit,
    onToggleHoldAssist: (Boolean) -> Unit,
    onToggleLiveVoicemail: (Boolean) -> Unit,
    onToggleShareName: (Boolean) -> Unit,
    onOpenGlassLab: () -> Unit,
    onOpenAppIcon: () -> Unit,
    onOpenCallConfirmation: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenTouchEffects: () -> Unit,
    onOpenAudioStatus: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onSlideAnswerPreview: () -> Unit,
    onOpenBlocking: () -> Unit,
    onOpenRespondWithText: () -> Unit,
    onBack: () -> Unit
) {
    var activeDialog by remember { mutableStateOf(SettingsDialog.NONE) }
    val palette = GlassTheme.palette

    BackHandler {
        if (activeDialog != SettingsDialog.NONE) {
            activeDialog = SettingsDialog.NONE
        } else {
            onBack()
        }
    }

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                        contentDescription = "Back",
                        tint = palette.primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = GlassTextStyles.NavTitle,
                        color = palette.primaryText
                    )
                }
                // Balance the back button width
                Box(modifier = Modifier.size(48.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(top = 12.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(GlassDimensions.SettingsGroupSpacing)
            ) {
                // DEFAULT DIALER
                item(key = "default_dialer") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.settings_section_dialer))
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.settings_default_app),
                                value = stringResource(if (isDefaultDialer) R.string.settings_default_active else R.string.settings_default_inactive),
                                valueColor = if (isDefaultDialer) palette.accentGreen else palette.accentBlue,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_default_phone_app"),
                                onClick = onRequestDefaultDialer
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.settings_permissions_setup),
                                showChevron = true,
                                modifier = Modifier.testTag("setting_dialer_onboarding"),
                                onClick = onOpenOnboarding
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.settings_appearance),
                                value = prefs.appearanceMode.badgeLabel,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_appearance"),
                                onClick = { activeDialog = SettingsDialog.APPEARANCE }
                            )
                        }
                    }
                }

                // INTERFACE
                item(key = "interface") {
                    Column {
                        GlassSectionHeader("INTERFACE")
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = "Layout Mode",
                                value = prefs.layoutMode.label,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_layout_mode"),
                                onClick = { activeDialog = SettingsDialog.LAYOUT_MODE }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Incoming Calls",
                                value = prefs.incomingCallsMode.label,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_incoming_calls"),
                                onClick = { activeDialog = SettingsDialog.INCOMING_CALLS }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "App Icon",
                                value = prefs.appIconStyle.label,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_app_icon"),
                                trailingContent = {
                                    AppIconPreviewBadge(
                                        style = prefs.appIconStyle,
                                        customIconPath = prefs.customIconPath,
                                        size = 26.dp
                                    )
                                },
                                onClick = onOpenAppIcon
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.settings_touch_effects),
                                value = stringResource(if (prefs.touchEffects.enabled) R.string.settings_on else R.string.settings_off),
                                leadingIcon = Icons.Rounded.TouchApp,
                                leadingIconTint = palette.accentBlue,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_touch_effects"),
                                onClick = onOpenTouchEffects
                            )
                        }
                    }
                }

                // SOUND & AUDIO
                item(key = "sound_and_audio") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.settings_section_audio))
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.settings_sound_haptics),
                                value = localizedSoundSummary(prefs.soundSettings.masterEnabled, prefs.soundSettings.theme),
                                leadingIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                                leadingIconTint = palette.accentBlue,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_sound_haptics"),
                                onClick = onOpenSoundSettings
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.settings_audio_status),
                                leadingIcon = Icons.Rounded.SpeakerPhone,
                                leadingIconTint = palette.accentGreen,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_audio_status"),
                                onClick = onOpenAudioStatus
                            )
                        }
                    }
                }

                // CALLS & SCREENING
                item(key = "screening") {
                    Column {
                        GlassSectionHeader("CALLS & SCREENING")
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.settings_call_confirmation),
                                value = stringResource(if (prefs.callConfirmation.confirmBeforeCalling) R.string.settings_on else R.string.settings_off),
                                valueColor = if (prefs.callConfirmation.confirmBeforeCalling) palette.accentGreen else palette.secondaryText,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_call_confirmation"),
                                onClick = onOpenCallConfirmation
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Announce Calls",
                                value = prefs.announceCallsMode.label,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_announce_calls"),
                                onClick = { activeDialog = SettingsDialog.ANNOUNCE_CALLS }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Screen Unknown Callers",
                                value = prefs.screenUnknownMode.label,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_screen_unknown"),
                                onClick = { activeDialog = SettingsDialog.SCREEN_UNKNOWN }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Tap Recents to Call",
                                trailingContent = {
                                    GlassSwitch(
                                        checked = prefs.tapRecentsToCall,
                                        onCheckedChange = onToggleTapRecents
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Hold Assist Detection",
                                trailingContent = {
                                    GlassSwitch(
                                        checked = prefs.holdAssistDetection,
                                        onCheckedChange = onToggleHoldAssist
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Live Voicemail",
                                trailingContent = {
                                    GlassSwitch(
                                        checked = prefs.liveVoicemail,
                                        onCheckedChange = onToggleLiveVoicemail
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Share Name and Photo",
                                subtitle = "Contacts Only",
                                trailingContent = {
                                    GlassSwitch(
                                        checked = prefs.shareNameAndPhoto,
                                        onCheckedChange = onToggleShareName
                                    )
                                }
                            )
                        }
                    }
                }

                // CALL FILTERING
                item(key = "filtering") {
                    Column {
                        GlassSectionHeader("CALL FILTERING")
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = "Unknown Callers",
                                trailingContent = {
                                    GlassSwitch(
                                        checked = prefs.filterUnknownCallers,
                                        onCheckedChange = onToggleFilterUnknown,
                                        modifier = Modifier.testTag("switch_unknown_callers")
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Spam",
                                trailingContent = {
                                    GlassSwitch(
                                        checked = prefs.filterSpam,
                                        onCheckedChange = onToggleFilterSpam,
                                        modifier = Modifier.testTag("switch_spam")
                                    )
                                }
                            )
                        }
                    }
                }

                // BLOCKING & REPLIES
                item(key = "blocking_replies") {
                    Column {
                        GlassSectionHeader("BLOCKING & REPLIES")
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = "Call Blocking & Identification",
                                value = prefs.blockedNumbers.size.toString(),
                                showChevron = true,
                                modifier = Modifier.testTag("setting_blocking"),
                                onClick = onOpenBlocking
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = "Respond with Text",
                                showChevron = true,
                                modifier = Modifier.testTag("setting_respond_text"),
                                onClick = onOpenRespondWithText
                            )
                        }
                    }
                }

                // LIQUID GLASS (Glass Lab entry point & live Slide Button)
                item(key = "glass_lab_entry") {
                    Column {
                        GlassSectionHeader("LIQUID GLASS")
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = "Glass Lab",
                                subtitle = prefs.glassOptics.preset.displayName,
                                leadingIcon = Icons.Rounded.AutoAwesome,
                                leadingIconTint = palette.accentBlue,
                                showChevron = true,
                                modifier = Modifier.testTag("setting_glass_lab"),
                                onClick = onOpenGlassLab
                            )
                        }
                    }
                }

                // INTERACTIVE SLIDE BUTTON
                item(key = "slide_to_answer_control") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        GlassSectionHeader("SLIDE CONTROL")
                        GlassSlideButton(
                            text = "slide to answer",
                            completedText = "Answering...",
                            thumbIcon = Icons.Rounded.Call,
                            accentColor = palette.accentGreen,
                            testTag = "settings_slide_to_answer",
                            modifier = Modifier.padding(horizontal = GlassDimensions.SettingsCardMargin),
                            onSlideComplete = onSlideAnswerPreview
                        )
                    }
                }
            }
        }

        // Reusable Glass Action Dialogs matching References 08, 09, 10
        GlassActionDialogOverlay(
            visible = activeDialog == SettingsDialog.APPEARANCE,
            title = "Appearance",
            actions = AppearanceMode.entries.map { mode ->
                GlassDialogAction(
                    id = "appearance_${mode.name.lowercase()}",
                    label = mode.label,
                    isSelected = prefs.appearanceMode == mode
                )
            } + GlassDialogAction(id = "cancel", label = "Cancel", isCancel = true),
            onActionClick = { action ->
                val mode = AppearanceMode.entries.find { "appearance_${it.name.lowercase()}" == action.id }
                if (mode != null) onSelectAppearance(mode)
                activeDialog = SettingsDialog.NONE
            },
            onDismiss = { activeDialog = SettingsDialog.NONE }
        )

        GlassActionDialogOverlay(
            visible = activeDialog == SettingsDialog.LAYOUT_MODE,
            title = "Layout Mode",
            actions = LayoutMode.entries.map { mode ->
                GlassDialogAction(
                    id = "layout_${mode.name.lowercase()}",
                    label = mode.label,
                    isSelected = prefs.layoutMode == mode
                )
            } + GlassDialogAction(id = "cancel", label = "Cancel", isCancel = true),
            onActionClick = { action ->
                val mode = LayoutMode.entries.find { "layout_${it.name.lowercase()}" == action.id }
                if (mode != null) onSelectLayoutMode(mode)
                activeDialog = SettingsDialog.NONE
            },
            onDismiss = { activeDialog = SettingsDialog.NONE }
        )

        // Reference 08: Incoming Calls (When Unlocked)
        GlassActionDialogOverlay(
            visible = activeDialog == SettingsDialog.INCOMING_CALLS,
            title = "Incoming Calls (When Unlocked)",
            actions = IncomingCallPresentation.entries.map { mode ->
                GlassDialogAction(
                    id = "incoming_${mode.name.lowercase()}",
                    label = mode.label,
                    isSelected = prefs.incomingCallsMode == mode
                )
            } + GlassDialogAction(id = "cancel", label = "Cancel", isCancel = true),
            onActionClick = { action ->
                val mode = IncomingCallPresentation.entries.find { "incoming_${it.name.lowercase()}" == action.id }
                if (mode != null) onSelectIncomingCalls(mode)
                activeDialog = SettingsDialog.NONE
            },
            onDismiss = { activeDialog = SettingsDialog.NONE }
        )

        // Reference 09: Screen / Silence Unknown Callers
        GlassActionDialogOverlay(
            visible = activeDialog == SettingsDialog.SCREEN_UNKNOWN,
            title = "Screen / Silence Unknown Callers",
            actions = ScreenUnknownCallersMode.entries.map { mode ->
                GlassDialogAction(
                    id = "screen_${mode.name.lowercase()}",
                    label = mode.label,
                    isSelected = prefs.screenUnknownMode == mode
                )
            } + GlassDialogAction(id = "cancel", label = "Cancel", isCancel = true),
            onActionClick = { action ->
                val mode = ScreenUnknownCallersMode.entries.find { "screen_${it.name.lowercase()}" == action.id }
                if (mode != null) onSelectScreenUnknown(mode)
                activeDialog = SettingsDialog.NONE
            },
            onDismiss = { activeDialog = SettingsDialog.NONE }
        )

        // Reference 10: Announce Calls
        GlassActionDialogOverlay(
            visible = activeDialog == SettingsDialog.ANNOUNCE_CALLS,
            title = "Announce Calls",
            actions = AnnounceCallsMode.entries.map { mode ->
                GlassDialogAction(
                    id = "announce_${mode.name.lowercase()}",
                    label = mode.label,
                    isSelected = prefs.announceCallsMode == mode
                )
            } + GlassDialogAction(id = "cancel", label = "Cancel", isCancel = true),
            onActionClick = { action ->
                val mode = AnnounceCallsMode.entries.find { "announce_${it.name.lowercase()}" == action.id }
                if (mode != null) onSelectAnnounceCalls(mode)
                activeDialog = SettingsDialog.NONE
            },
            onDismiss = { activeDialog = SettingsDialog.NONE }
        )
    }
}

@Composable
private fun localizedSoundSummary(masterEnabled: Boolean, theme: SoundTheme): String {
    if (!masterEnabled || theme == SoundTheme.SILENT) {
        return stringResource(R.string.sound_theme_silent)
    }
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
