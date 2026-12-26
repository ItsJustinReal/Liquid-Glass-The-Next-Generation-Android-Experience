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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup

@Composable
fun RespondWithTextScreen(
    responses: List<String>,
    onSaveResponse: (Int, String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = GlassTheme.palette
    var drafts by remember(responses) { mutableStateOf(responses) }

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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Back",
                    tint = palette.primaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = "Respond with Text",
                style = GlassTextStyles.NavTitle,
                color = palette.primaryText
            )
            IconButton(onClick = onReset) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = "Reset replies",
                    tint = palette.accentBlue
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column {
                    GlassSectionHeader("QUICK RESPONSES")
                    GlassSettingsGroup {
                        drafts.forEachIndexed { index, text ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                OutlinedTextField(
                                    value = text,
                                    onValueChange = { updated ->
                                        drafts = drafts.toMutableList().also {
                                            it[index] = updated.take(160)
                                        }
                                    },
                                    label = { Text("Reply ${index + 1}") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(GlassDimensions.RadiusInput),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accentBlue,
                                        unfocusedBorderColor = palette.separator,
                                        focusedTextColor = palette.primaryText,
                                        unfocusedTextColor = palette.primaryText
                                    )
                                )
                                if (text != responses.getOrNull(index)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = { onSaveResponse(index, text) }) {
                                            Text("Save", color = palette.accentBlue)
                                        }
                                    }
                                }
                            }
                            if (index < drafts.lastIndex) GlassSettingsDivider()
                        }
                    }
                }
            }
        }
    }
}
