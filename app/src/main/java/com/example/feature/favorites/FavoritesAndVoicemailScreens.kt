package com.example.feature.favorites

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.SoundEvent
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.CircularGlassButton
import com.example.data.model.ContactItem

@Composable
fun FavoritesScreen(
    contacts: List<ContactItem>,
    favoriteIds: Set<String>,
    onCallContact: (ContactItem) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette
    val favorites = contacts.filter { it.id in favoriteIds }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Text(
            text = "Favorites",
            style = GlassTextStyles.LargeTitle,
            color = palette.primaryText,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )

        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = GlassDimensions.FloatingNavContentClearance),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No Favorites",
                    fontSize = 16.sp,
                    color = palette.secondaryText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = GlassDimensions.FloatingNavContentClearance)
            ) {
                itemsIndexed(favorites, key = { _, c -> c.id }) { index, contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCallContact(contact) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(contact.avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = contact.initials,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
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
                        CircularGlassButton(
                            size = 48.dp,
                            backgroundColor = Color.Transparent,
                            borderColor = Color.Transparent,
                            borderWidth = 0.dp,
                            rippleColorOverride = palette.accentYellow,
                            soundEvent = SoundEvent.BUTTON,
                            onClick = { onRemoveFavorite(contact.id) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Remove favorite",
                                tint = palette.accentYellow,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        CircularGlassButton(
                            size = 48.dp,
                            backgroundColor = Color.Transparent,
                            borderColor = Color.Transparent,
                            borderWidth = 0.dp,
                            rippleColorOverride = palette.accentBlue,
                            soundEvent = SoundEvent.BUTTON,
                            onClick = { onCallContact(contact) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call ${contact.displayName}",
                                tint = palette.accentBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (index < favorites.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 78.dp, end = 20.dp),
                            thickness = 0.6.dp,
                            color = palette.separator
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoicemailScreen(modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Text(
            text = "Voicemail",
            style = GlassTextStyles.LargeTitle,
            color = palette.primaryText,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = GlassDimensions.FloatingNavContentClearance),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No Voicemails",
                fontSize = 16.sp,
                color = palette.secondaryText
            )
        }
    }
}
