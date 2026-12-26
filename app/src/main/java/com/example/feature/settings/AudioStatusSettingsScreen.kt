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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.GlassSettingsRow
import com.example.telecom.AudioRouteOption
import com.example.telecom.TelecomCallSnapshot

/**
 * Calling -> Audio diagnostics and live Telecom audio route status (no sensitive system data).
 */
@Composable
fun AudioStatusSettingsScreen(
    snapshot: TelecomCallSnapshot,
    isDefaultDialer: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onBack: () -> Unit
) {
    val palette = GlassTheme.palette
    BackHandler { onBack() }

    val routeLabel = when (snapshot.audioRoute) {
        AudioRouteOption.SPEAKER -> stringResource(R.string.call_speaker)
        AudioRouteOption.BLUETOOTH -> stringResource(R.string.call_route_bluetooth)
        AudioRouteOption.WIRED_HEADSET -> stringResource(R.string.call_route_headset)
        AudioRouteOption.EARPIECE -> stringResource(R.string.call_route_earpiece)
    }
    val yesLabel = stringResource(R.string.settings_yes)
    val noLabel = stringResource(R.string.settings_no)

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
                    modifier = Modifier.testTag("audio_status_back")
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
                        text = stringResource(R.string.audio_status_title),
                        style = GlassTextStyles.NavTitle,
                        color = palette.primaryText
                    )
                }
                Box(modifier = Modifier.size(48.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(top = 12.dp, bottom = 44.dp),
                verticalArrangement = Arrangement.spacedBy(GlassDimensions.SettingsGroupSpacing)
            ) {
                item(key = "live_status") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.audio_section_live))
                        GlassSettingsGroup {
                            GlassSettingsRow(
                                title = stringResource(R.string.audio_default_dialer),
                                value = stringResource(if (isDefaultDialer) R.string.settings_default_active else R.string.settings_default_inactive),
                                valueColor = if (isDefaultDialer) palette.accentGreen else palette.accentBlue,
                                showChevron = !isDefaultDialer,
                                onClick = if (!isDefaultDialer) onRequestDefaultDialer else null
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.audio_service_status),
                                value = stringResource(if (snapshot.isTelecomServiceConnected) R.string.audio_connected else R.string.audio_idle),
                                valueColor = if (snapshot.isTelecomServiceConnected) palette.accentGreen else palette.secondaryText
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.audio_current_route),
                                value = if (snapshot.audioEndpointName.isNotBlank()) snapshot.audioEndpointName else routeLabel
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.audio_speaker_available),
                                value = if (snapshot.speakerAvailable) yesLabel else noLabel,
                                valueColor = if (snapshot.speakerAvailable) palette.accentGreen else palette.secondaryText
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.audio_bluetooth_available),
                                value = if (snapshot.hasBluetoothEndpoint) yesLabel else noLabel,
                                valueColor = if (snapshot.hasBluetoothEndpoint) palette.accentBlue else palette.secondaryText
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.audio_headset_available),
                                value = if (snapshot.hasWiredHeadsetEndpoint) yesLabel else noLabel,
                                valueColor = if (snapshot.hasWiredHeadsetEndpoint) palette.accentBlue else palette.secondaryText
                            )
                            GlassSettingsDivider()
                            GlassSettingsRow(
                                title = stringResource(R.string.audio_mute_state),
                                value = stringResource(if (snapshot.isMuted) R.string.call_muted else R.string.call_unmuted),
                                valueColor = if (snapshot.isMuted) palette.accentRed else palette.accentGreen
                            )
                        }
                    }
                }

                item(key = "troubleshooting") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.audio_section_tips))
                        GlassSettingsGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.audio_tip_1),
                                    fontSize = 14.sp,
                                    color = palette.primaryText,
                                    lineHeight = 20.sp
                                )
                                Text(
                                    text = stringResource(R.string.audio_tip_2),
                                    fontSize = 14.sp,
                                    color = palette.primaryText,
                                    lineHeight = 20.sp
                                )
                                Text(
                                    text = stringResource(R.string.audio_tip_3),
                                    fontSize = 14.sp,
                                    color = palette.secondaryText,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
