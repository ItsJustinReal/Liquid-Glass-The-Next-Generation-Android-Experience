package com.example.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup

@Composable
fun DefaultDialerOnboardingScreen(
    isDefaultDialer: Boolean,
    hasCallPhonePermission: Boolean,
    hasContactsPermission: Boolean,
    hasCallLogPermission: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onPermissionsChanged: () -> Unit,
    onBack: () -> Unit
) {
    val palette = GlassTheme.palette
    val context = LocalContext.current

    val hasMicPermission = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    val hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onPermissionsChanged() }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { onPermissionsChanged() }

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
                    modifier = Modifier.testTag("onboarding_back_button")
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
                        text = stringResource(R.string.onboarding_title),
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
                contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(GlassDimensions.SettingsGroupSpacing)
            ) {
                item(key = "intro") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_subtitle),
                            color = palette.secondaryText,
                            fontSize = 15.sp,
                            lineHeight = 21.sp
                        )
                    }
                }

                item(key = "roles") {
                    Column {
                        GlassSectionHeader(stringResource(R.string.onboarding_section_roles))
                        GlassSettingsGroup {
                            OnboardingPermissionRow(
                                icon = Icons.Rounded.PhoneAndroid,
                                title = stringResource(R.string.onboarding_role_title),
                                description = stringResource(R.string.onboarding_role_desc),
                                granted = isDefaultDialer,
                                buttonLabel = stringResource(R.string.onboarding_action_set_default),
                                testTag = "onboarding_default_dialer_btn",
                                onClick = onRequestDefaultDialer
                            )
                            GlassSettingsDivider()
                            OnboardingPermissionRow(
                                icon = Icons.Rounded.Call,
                                title = stringResource(R.string.onboarding_call_perm_title),
                                description = stringResource(R.string.onboarding_call_perm_desc),
                                granted = hasCallPhonePermission,
                                buttonLabel = stringResource(R.string.onboarding_action_allow),
                                testTag = "onboarding_call_perm_btn",
                                onClick = { permissionLauncher.launch(Manifest.permission.CALL_PHONE) }
                            )
                            GlassSettingsDivider()
                            OnboardingPermissionRow(
                                icon = Icons.Rounded.Contacts,
                                title = stringResource(R.string.onboarding_contacts_title),
                                description = stringResource(R.string.onboarding_contacts_desc),
                                granted = hasContactsPermission,
                                buttonLabel = stringResource(R.string.onboarding_action_allow),
                                testTag = "onboarding_contacts_btn",
                                onClick = {
                                    multiPermissionLauncher.launch(
                                        arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)
                                    )
                                }
                            )
                            GlassSettingsDivider()
                            OnboardingPermissionRow(
                                icon = Icons.Rounded.History,
                                title = stringResource(R.string.onboarding_call_log_title),
                                description = stringResource(R.string.onboarding_call_log_desc),
                                granted = hasCallLogPermission,
                                buttonLabel = stringResource(R.string.onboarding_action_allow),
                                testTag = "onboarding_call_log_btn",
                                onClick = { permissionLauncher.launch(Manifest.permission.READ_CALL_LOG) }
                            )
                            GlassSettingsDivider()
                            OnboardingPermissionRow(
                                icon = Icons.Rounded.Notifications,
                                title = stringResource(R.string.onboarding_notifications_title),
                                description = stringResource(R.string.onboarding_notifications_desc),
                                granted = hasNotificationPermission,
                                buttonLabel = stringResource(R.string.onboarding_action_allow),
                                testTag = "onboarding_notifications_btn",
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            )
                            GlassSettingsDivider()
                            OnboardingPermissionRow(
                                icon = Icons.Rounded.Mic,
                                title = stringResource(R.string.onboarding_mic_title),
                                description = stringResource(R.string.onboarding_mic_desc),
                                granted = hasMicPermission,
                                buttonLabel = stringResource(R.string.onboarding_action_allow),
                                testTag = "onboarding_mic_btn",
                                onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                            )
                        }
                    }
                }

                item(key = "without_note") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_fallback_note),
                            color = palette.secondaryText,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingPermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = GlassTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) palette.accentGreen else palette.accentBlue,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.primaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = palette.secondaryText,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = stringResource(R.string.onboarding_status_active),
                tint = palette.accentGreen,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                Text(buttonLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
