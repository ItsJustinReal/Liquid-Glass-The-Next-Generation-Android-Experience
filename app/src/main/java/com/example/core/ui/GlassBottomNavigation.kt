package com.example.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

enum class LayoutMode(val label: String) {
    CLASSIC("Classic"),
    UNIFIED("Unified")
}

enum class MainTab(
    val label: String,
    val icon: ImageVector
) {
    FAVORITES("Favorites", Icons.Rounded.Star),
    RECENTS("Recents", Icons.Rounded.Call),
    CALLS("Calls", Icons.Rounded.Call),
    CONTACTS("Contacts", Icons.Rounded.AccountCircle),
    KEYPAD("Keypad", Icons.Rounded.Dialpad),
    VOICEMAIL("Voicemail", Icons.Rounded.Voicemail)
}

/**
 * Floating Liquid Glass bottom navigation capsule + separate Search circular button.
 * Renders 5 tabs in Classic mode (Reference 03 & 11) and 3 tabs in Unified mode (Reference 06 & 11).
 */
@Composable
fun GlassBottomNavigation(
    layoutMode: LayoutMode,
    selectedTab: MainTab,
    missedBadgeCount: Int,
    onTabSelected: (MainTab) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette
    val playSound = LocalSoundPlayer.current
    val tabs = remember(layoutMode) {
        if (layoutMode == LayoutMode.CLASSIC) {
            listOf(MainTab.FAVORITES, MainTab.RECENTS, MainTab.CONTACTS, MainTab.KEYPAD, MainTab.VOICEMAIL)
        } else {
            listOf(MainTab.CALLS, MainTab.CONTACTS, MainTab.KEYPAD)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Floating navigation capsule
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(GlassDimensions.FloatingNavHeight),
            shape = RoundedCornerShape(GlassDimensions.FloatingNavHeight / 2),
            cornerRadius = GlassDimensions.FloatingNavHeight / 2,
            shadowElevation = 12.dp,
            alphaMultiplier = 0.96f
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab ||
                        (layoutMode == LayoutMode.UNIFIED && tab == MainTab.CALLS && selectedTab == MainTab.RECENTS) ||
                        (layoutMode == LayoutMode.CLASSIC && tab == MainTab.RECENTS && selectedTab == MainTab.CALLS)

                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) {
                            if (palette.isDark) Color(0xFF2C2F3A).copy(alpha = 0.85f)
                            else Color(0xFFE3E4EC).copy(alpha = 0.88f)
                        } else Color.Transparent,
                        animationSpec = tween(220),
                        label = "nav_pill"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) palette.accentBlue else palette.secondaryText,
                        animationSpec = tween(220),
                        label = "nav_color"
                    )
                    val showBadge = (tab == MainTab.CALLS || tab == MainTab.RECENTS) && missedBadgeCount > 0

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .background(pillBg)
                            .testTag("nav_tab_${tab.name.lowercase()}")
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                playSound(SoundEvent.NAVIGATION)
                                onTabSelected(tab)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier.size(if (layoutMode == LayoutMode.CLASSIC) 22.dp else 24.dp)
                                )
                                if (showBadge) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 12.dp, y = (-5).dp)
                                            .height(17.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(palette.accentRed)
                                            .padding(horizontal = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (missedBadgeCount > 99) "99+" else missedBadgeCount.toString(),
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = GlassTextStyles.NavLabel.copy(
                                    fontSize = if (layoutMode == LayoutMode.CLASSIC) 9.5.sp else 11.sp
                                ),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }

        // Separate circular Search button with perfect circular ripple
        CircularGlassButton(
            size = GlassDimensions.SearchCircleSize,
            backgroundColor = palette.glassSurface.copy(alpha = if (palette.isDark) 0.92f else 0.96f),
            borderColor = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.92f),
            shadowElevation = if (palette.isDark) 0.dp else 12.dp,
            shadowColor = Color.Black.copy(alpha = 0.12f),
            rippleColorOverride = if (palette.isDark) Color.White else palette.primaryText,
            soundEvent = SoundEvent.NAVIGATION,
            modifier = Modifier.testTag("nav_search_button"),
            onClick = onSearchClick
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = palette.primaryText,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}
