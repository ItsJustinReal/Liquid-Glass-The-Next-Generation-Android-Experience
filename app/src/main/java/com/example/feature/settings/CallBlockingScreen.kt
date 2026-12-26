package com.example.feature.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.GlassSettingsRow

@Composable
fun CallBlockingScreen(
    blockedNumbers: Set<String>,
    isDefaultDialer: Boolean,
    onAddBlocked: (String) -> Unit,
    onRemoveBlocked: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = GlassTheme.palette
    var newNumber by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Back",
                    tint = palette.primaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = "Call Blocking",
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
            contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Column {
                    GlassSectionHeader("STATUS")
                    GlassSettingsGroup {
                        GlassSettingsRow(
                            title = "Call Screening Service",
                            subtitle = if (isDefaultDialer) {
                                "Active via Android CallScreeningService."
                            } else {
                                "Local block list saved. Set Glass Phone as default dialer or screening app to block incoming calls."
                            },
                            value = if (isDefaultDialer) "Ready" else "Local Only",
                            valueColor = if (isDefaultDialer) palette.accentGreen else palette.secondaryText
                        )
                    }
                }
            }

            item {
                Column {
                    GlassSectionHeader("ADD NUMBER")
                    GlassSettingsGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = newNumber,
                                onValueChange = { newNumber = it },
                                placeholder = { Text("Phone number", color = palette.secondaryText) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(GlassDimensions.RadiusInput),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accentBlue,
                                    unfocusedBorderColor = palette.separator,
                                    focusedTextColor = palette.primaryText,
                                    unfocusedTextColor = palette.primaryText
                                )
                            )
                            Button(
                                onClick = {
                                    onAddBlocked(newNumber)
                                    newNumber = ""
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accentBlue)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Block", tint = Color.White)
                            }
                        }
                    }
                }
            }

            item {
                Column {
                    GlassSectionHeader("BLOCKED NUMBERS (${blockedNumbers.size})")
                    GlassSettingsGroup {
                        if (blockedNumbers.isEmpty()) {
                            GlassSettingsRow(
                                title = "No Blocked Numbers",
                                subtitle = "Numbers added here are stored locally on device."
                            )
                        } else {
                            blockedNumbers.sorted().forEachIndexed { idx, num ->
                                GlassSettingsRow(
                                    title = num,
                                    trailingContent = {
                                        IconButton(onClick = { onRemoveBlocked(num) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove $num",
                                                tint = palette.accentRed
                                            )
                                        }
                                    }
                                )
                                if (idx < blockedNumbers.size - 1) GlassSettingsDivider()
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
