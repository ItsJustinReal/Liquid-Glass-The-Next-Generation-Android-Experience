package com.example.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.GlassSectionHeader
import com.example.core.ui.GlassSettingsDivider
import com.example.core.ui.GlassSettingsGroup
import com.example.core.ui.LiquidGlassSurface
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactItem

@Composable
fun SearchScreen(
    query: String,
    contacts: List<ContactItem>,
    callLog: List<CallLogEntry>,
    onQueryChange: (String) -> Unit,
    onCall: (name: String, number: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = GlassTheme.palette

    val cleanQuery = query.trim().lowercase()
    val digitQuery = query.filter { it.isDigit() }

    val matchedContacts = remember(cleanQuery, digitQuery, contacts) {
        if (cleanQuery.isEmpty()) contacts.take(5)
        else contacts.filter { c ->
            c.displayName.lowercase().contains(cleanQuery) ||
                c.company.lowercase().contains(cleanQuery) ||
                (digitQuery.isNotEmpty() && c.phoneNumber.filter { it.isDigit() }.contains(digitQuery))
        }
    }

    val matchedCalls = remember(cleanQuery, digitQuery, callLog) {
        if (cleanQuery.isEmpty()) emptyList()
        else callLog.filter { e ->
            e.displayName.lowercase().contains(cleanQuery) ||
                (digitQuery.isNotEmpty() && e.phoneNumber.filter { it.isDigit() }.contains(digitQuery))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Back",
                    tint = palette.primaryText,
                    modifier = Modifier.size(20.dp)
                )
            }

            LiquidGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                cornerRadius = 24.dp,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search contacts & recents",
                                color = palette.secondaryText,
                                fontSize = 15.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = GlassTextStyles.RowValue.copy(color = palette.primaryText),
                            cursorBrush = SolidColor(palette.accentBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_input")
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))
        }

        if (matchedContacts.isEmpty() && matchedCalls.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching results",
                    fontSize = 16.sp,
                    color = palette.secondaryText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (matchedContacts.isNotEmpty()) {
                    item {
                        Column {
                            GlassSectionHeader(if (cleanQuery.isEmpty()) "CONTACTS" else "MATCHING CONTACTS")
                            GlassSettingsGroup {
                                matchedContacts.forEachIndexed { idx, contact ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onCall(contact.displayName, contact.phoneNumber) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(contact.avatarColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = contact.initials,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = contact.displayName,
                                                style = GlassTextStyles.RowTitle,
                                                color = palette.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = contact.phoneNumber,
                                                fontSize = 13.sp,
                                                color = palette.secondaryText
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "Call",
                                            tint = palette.accentBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (idx < matchedContacts.lastIndex) GlassSettingsDivider()
                                }
                            }
                        }
                    }
                }

                if (matchedCalls.isNotEmpty()) {
                    item {
                        Column {
                            GlassSectionHeader("CALL HISTORY")
                            GlassSettingsGroup {
                                matchedCalls.forEachIndexed { idx, entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onCall(entry.displayName, entry.phoneNumber) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.displayName,
                                                style = GlassTextStyles.RowTitle,
                                                color = palette.primaryText
                                            )
                                            Text(
                                                text = "${entry.phoneNumber} · ${entry.timestampLabel}",
                                                fontSize = 13.sp,
                                                color = palette.secondaryText
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "Call",
                                            tint = palette.accentBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (idx < matchedCalls.lastIndex) GlassSettingsDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
