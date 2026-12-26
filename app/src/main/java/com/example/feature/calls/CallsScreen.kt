package com.example.feature.calls

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.LocalSoundPlayer
import com.example.core.audio.SoundEvent
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.CircularGlassButton
import com.example.core.ui.LayoutMode
import com.example.core.ui.LayoutPreviewOption
import com.example.core.ui.LiquidGlassSurface
import com.example.data.model.CallDirection
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry

/**
 * Combined Calls (Unified - Reference 06) and Recents (Classic - Reference 03) screen
 * with floating translucent Filter & Layout selector popup.
 */
@Composable
fun CallsScreen(
    layoutMode: LayoutMode,
    selectedFilter: CallFilter,
    entries: List<CallLogEntry>,
    hasCallLogPermission: Boolean,
    isUsingSampleData: Boolean,
    onRequestCallLogPermission: () -> Unit,
    onToggleSampleData: (Boolean) -> Unit,
    onSelectLayoutMode: (LayoutMode) -> Unit,
    onSelectFilter: (CallFilter) -> Unit,
    onCallClick: (CallLogEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFilteringSettings: () -> Unit,
    onEditToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette
    var showFilterMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = showFilterMenu) { showFilterMenu = false }

    val filteredEntries = remember(entries, selectedFilter) {
        when (selectedFilter) {
            CallFilter.CALLS -> entries
            CallFilter.MISSED -> entries.filter { it.direction == CallDirection.MISSED }
            CallFilter.VOICEMAIL -> entries.filter { it.direction == CallDirection.VOICEMAIL }
            CallFilter.UNKNOWN_CALLERS -> entries.filter { it.isUnknownCaller }
            CallFilter.SPAM -> entries.filter { it.isSpam }
        }
    }

    val unknownCount = remember(entries) { entries.count { it.isUnknownCaller } }
    val screenTitle = if (layoutMode == LayoutMode.CLASSIC) "Recents" else "Calls"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Top glass action bar matching References 03 & 06
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left Edit glass capsule
                LiquidGlassSurface(
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("calls_edit_button")
                        .clickable(onClick = onEditToggle),
                    shape = RoundedCornerShape(22.dp),
                    cornerRadius = 22.dp,
                    shadowElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .height(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Edit",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = palette.primaryText
                        )
                    }
                }

                Text(
                    text = screenTitle,
                    style = GlassTextStyles.NavTitle,
                    color = palette.primaryText
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Filter circular glass button (perfect circular ripple)
                    CircularGlassButton(
                        size = 48.dp,
                        backgroundColor = palette.glassSurface.copy(alpha = if (palette.isDark) 0.90f else 0.96f),
                        borderColor = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f),
                        shadowElevation = if (palette.isDark) 0.dp else 6.dp,
                        shadowColor = Color.Black.copy(alpha = 0.08f),
                        rippleColorOverride = palette.accentBlue,
                        soundEvent = SoundEvent.MENU_OPEN,
                        modifier = Modifier.testTag("calls_filter_button"),
                        onClick = { showFilterMenu = true }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Filter calls",
                            tint = palette.accentBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Settings circular glass button (perfect circular ripple)
                    CircularGlassButton(
                        size = 48.dp,
                        backgroundColor = palette.glassSurface.copy(alpha = if (palette.isDark) 0.90f else 0.96f),
                        borderColor = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.90f),
                        shadowElevation = if (palette.isDark) 0.dp else 6.dp,
                        shadowColor = Color.Black.copy(alpha = 0.08f),
                        rippleColorOverride = if (palette.isDark) Color.White else palette.primaryText,
                        soundEvent = SoundEvent.NAVIGATION,
                        modifier = Modifier.testTag("calls_settings_button"),
                        onClick = onOpenSettings
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Phone Settings",
                            tint = palette.primaryText,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Large page heading
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = screenTitle,
                    style = GlassTextStyles.LargeTitle,
                    color = palette.primaryText
                )
                if (isUsingSampleData) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accentBlue.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Sample Data",
                            fontSize = 11.sp,
                            color = palette.accentBlue,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                // Reference 06 minimal empty state — no giant illustrations
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = GlassDimensions.FloatingNavContentClearance),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .padding(horizontal = 32.dp)
                            .padding(bottom = 140.dp)
                    ) {
                        Text(
                            text = when (selectedFilter) {
                                CallFilter.CALLS -> if (layoutMode == LayoutMode.UNIFIED) {
                                    "No Voicemails or Call Recordings"
                                } else {
                                    "No Recent Calls"
                                }
                                CallFilter.MISSED -> "No Missed Calls"
                                CallFilter.VOICEMAIL -> "No Voicemails"
                                CallFilter.UNKNOWN_CALLERS -> "No Unknown Callers"
                                CallFilter.SPAM -> "No Spam Calls"
                            },
                            fontSize = 16.sp,
                            color = palette.secondaryText
                        )

                        if (!hasCallLogPermission && !isUsingSampleData) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = onRequestCallLogPermission) {
                                    Text("Allow Call Log", color = palette.accentBlue, fontSize = 14.sp)
                                }
                                TextButton(onClick = { onToggleSampleData(true) }) {
                                    Text("Preview Sample List", color = palette.secondaryText, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 6.dp,
                        bottom = GlassDimensions.FloatingNavContentClearance
                    )
                ) {
                    itemsIndexed(
                        items = filteredEntries,
                        key = { _, item -> item.id }
                    ) { index, entry ->
                        CallLogRow(
                            entry = entry,
                            onRowClick = { onCallClick(entry) },
                            onCallButtonClick = { onCallClick(entry) }
                        )
                        if (index < filteredEntries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                thickness = 0.6.dp,
                                color = palette.separator
                            )
                        }
                    }

                    if (isUsingSampleData) {
                        item(key = "sample_footer") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                TextButton(onClick = { onToggleSampleData(false) }) {
                                    Text("Hide Sample Data", color = palette.secondaryText, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reference 03: Floating Filter & Layout Menu Popup
        AnimatedVisibility(
            visible = showFilterMenu,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (palette.isDark) 0.42f else 0.08f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showFilterMenu = false }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 18.dp, start = 24.dp, end = 24.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                val popupShape = RoundedCornerShape(GlassDimensions.RadiusMenu)
                Box(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = scaleIn(initialScale = 0.94f, animationSpec = tween(220)) + fadeIn(tween(180)),
                            exit = scaleOut(targetScale = 0.95f, animationSpec = tween(150)) + fadeOut(tween(140))
                        )
                        .widthIn(max = 330.dp)
                        .fillMaxWidth()
                            .shadow(
                                elevation = 18.dp,
                                shape = popupShape,
                                ambientColor = Color.Black.copy(alpha = 0.16f),
                                spotColor = Color.Black.copy(alpha = 0.16f)
                            )
                            .clip(popupShape)
                            .background(
                                if (palette.isDark) Color(0xEC1A1C22)
                                else Color(0xF2FAF9FD)
                            )
                            .border(
                                BorderStroke(1.dp, if (palette.isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.85f)),
                                shape = popupShape
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .padding(vertical = 18.dp, horizontal = 14.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Top Classic / Unified Miniature Illustrations
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                LayoutPreviewOption(
                                    label = "Classic",
                                    isClassic = true,
                                    isSelected = layoutMode == LayoutMode.CLASSIC,
                                    onClick = { onSelectLayoutMode(LayoutMode.CLASSIC) }
                                )
                                LayoutPreviewOption(
                                    label = "Unified",
                                    isClassic = false,
                                    isSelected = layoutMode == LayoutMode.UNIFIED,
                                    onClick = { onSelectLayoutMode(LayoutMode.UNIFIED) }
                                )
                            }

                            FilterMenuItem(
                                icon = Icons.Rounded.Call,
                                label = "Calls",
                                isSelected = selectedFilter == CallFilter.CALLS,
                                onClick = {
                                    onSelectFilter(CallFilter.CALLS)
                                    showFilterMenu = false
                                }
                            )
                            FilterMenuItem(
                                icon = Icons.AutoMirrored.Rounded.CallMissed,
                                label = "Missed",
                                isSelected = selectedFilter == CallFilter.MISSED,
                                onClick = {
                                    onSelectFilter(CallFilter.MISSED)
                                    showFilterMenu = false
                                }
                            )
                            FilterMenuItem(
                                icon = Icons.Rounded.Voicemail,
                                label = "Voicemail",
                                isSelected = selectedFilter == CallFilter.VOICEMAIL,
                                onClick = {
                                    onSelectFilter(CallFilter.VOICEMAIL)
                                    showFilterMenu = false
                                }
                            )
                            FilterMenuItem(
                                icon = Icons.Rounded.PersonOff,
                                label = if (unknownCount > 0) "Unknown Callers ($unknownCount)" else "Unknown Callers",
                                isSelected = selectedFilter == CallFilter.UNKNOWN_CALLERS,
                                onClick = {
                                    onSelectFilter(CallFilter.UNKNOWN_CALLERS)
                                    showFilterMenu = false
                                }
                            )
                            FilterMenuItem(
                                icon = Icons.Rounded.Shield,
                                label = "Spam",
                                isSelected = selectedFilter == CallFilter.SPAM,
                                onClick = {
                                    onSelectFilter(CallFilter.SPAM)
                                    showFilterMenu = false
                                }
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                thickness = 0.6.dp,
                                color = palette.separator
                            )

                            FilterMenuItem(
                                icon = Icons.Rounded.Tune,
                                label = "Manage Filtering",
                                isSelected = false,
                                showChevron = true,
                                onClick = {
                                    showFilterMenu = false
                                    onOpenFilteringSettings()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun CallLogRow(
    entry: CallLogEntry,
    onRowClick: () -> Unit,
    onCallButtonClick: () -> Unit
) {
    val palette = GlassTheme.palette
    val isMissed = entry.direction == CallDirection.MISSED
    val dirIcon = when (entry.direction) {
        CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
        CallDirection.MISSED -> Icons.AutoMirrored.Rounded.CallMissed
        CallDirection.VOICEMAIL -> Icons.Rounded.Voicemail
        CallDirection.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Optional unread missed indicator dot
        Box(modifier = Modifier.width(10.dp), contentAlignment = Alignment.Center) {
            if (isMissed) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(palette.accentBlue)
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Circular contact initials avatar
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(entry.avatarColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = entry.initials,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.displayName,
                style = GlassTextStyles.RowTitle,
                color = if (isMissed) palette.accentRed else palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = dirIcon,
                    contentDescription = null,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = entry.typeLabel,
                    fontSize = 13.sp,
                    color = palette.secondaryText,
                    maxLines = 1
                )
            }
        }

        Text(
            text = entry.timestampLabel,
            fontSize = 13.sp,
            color = palette.secondaryText,
            modifier = Modifier.padding(end = 12.dp)
        )

        // Blue circular call action button (minimum 48dp touch area, perfect circular ripple)
        CircularGlassButton(
            size = 48.dp,
            backgroundColor = Color.Transparent,
            borderColor = Color.Transparent,
            borderWidth = 0.dp,
            rippleColorOverride = palette.accentBlue,
            soundEvent = SoundEvent.BUTTON,
            onClick = onCallButtonClick
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.accentBlue.copy(alpha = if (palette.isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Call ${entry.displayName}",
                    tint = palette.accentBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterMenuItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    showChevron: Boolean = false,
    onClick: () -> Unit
) {
    val palette = GlassTheme.palette
    val contentColor = if (isSelected) palette.accentBlue else palette.primaryText

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = palette.accentBlue,
                modifier = Modifier.size(18.dp)
            )
        } else if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
