package com.example.feature.keypad

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.SoundEvent
import com.example.core.design.GlassDimensions
import com.example.core.design.GlassTextStyles
import com.example.core.design.GlassTheme
import com.example.core.ui.CircularGlassButton
import com.example.core.ui.LiquidGlassSurface
import com.example.data.model.ContactItem

private data class KeypadKey(val digit: String, val letters: String = "")

private val KEYPAD_ROWS = listOf(
    listOf(KeypadKey("1"), KeypadKey("2", "ABC"), KeypadKey("3", "DEF")),
    listOf(KeypadKey("4", "GHI"), KeypadKey("5", "JKL"), KeypadKey("6", "MNO")),
    listOf(KeypadKey("7", "PQRS"), KeypadKey("8", "TUV"), KeypadKey("9", "WXYZ")),
    listOf(KeypadKey("*"), KeypadKey("0", "+"), KeypadKey("#"))
)

/**
 * Keypad screen matching Reference 11 (both Classic & Unified layouts):
 * Large formatted number, T9 contact match pill, soft glass circular keys,
 * green Call button, backspace button, and top-right Add Contact icon.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
    dialedNumber: String,
    contacts: List<ContactItem>,
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onClearClick: () -> Unit,
    onCallClick: (String) -> Unit,
    onAddContactClick: (String) -> Unit,
    onPasteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = GlassTheme.palette

    val matchedContact = remember(dialedNumber, contacts) {
        val clean = dialedNumber.filter { it.isDigit() }
        if (clean.length < 2) null
        else contacts.firstOrNull { c ->
            c.phoneNumber.filter { it.isDigit() }.contains(clean)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = GlassDimensions.FloatingNavContentClearance),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top right Add Contact icon button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = { onAddContactClick(dialedNumber) },
                modifier = Modifier.testTag("keypad_add_contact_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonAddAlt1,
                    contentDescription = "Add to Contacts",
                    tint = if (dialedNumber.isNotEmpty()) palette.primaryText else palette.secondaryText
                )
            }
        }

        // Number display & match pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .combinedClickable(
                    onClick = {},
                    onLongClick = onPasteClick
                )
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = formatNumberDisplay(dialedNumber),
                fontSize = 36.sp,
                fontWeight = FontWeight.Normal,
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("keypad_number_display")
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (matchedContact != null) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .height(34.dp)
                        .clickable { onCallClick(matchedContact.phoneNumber) },
                    shape = RoundedCornerShape(17.dp),
                    cornerRadius = 17.dp,
                    shadowElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .height(34.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${matchedContact.displayName}  ${matchedContact.phoneNumber}",
                            fontSize = 13.sp,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 4x3 Soft Glass Keypad Grid
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KEYPAD_ROWS.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEach { key ->
                        CircularGlassButton(
                            size = 78.dp,
                            backgroundColor = if (palette.isDark) palette.glassSurface.copy(alpha = 0.88f) else palette.glassSurface.copy(alpha = 0.96f),
                            borderColor = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.92f),
                            shadowElevation = if (palette.isDark) 0.dp else 5.dp,
                            shadowColor = Color.Black.copy(alpha = 0.08f),
                            rippleColorOverride = if (palette.isDark) Color.White else palette.primaryText,
                            soundEvent = SoundEvent.KEYPAD,
                            modifier = Modifier.testTag("key_${key.digit}"),
                            onClick = { onDigitClick(key.digit) },
                            onLongClick = if (key.digit == "0") {
                                { onDigitClick("+") }
                            } else null
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = key.digit,
                                    style = GlassTextStyles.KeypadDigit,
                                    color = palette.primaryText
                                )
                                if (key.letters.isNotEmpty()) {
                                    Text(
                                        text = key.letters,
                                        style = GlassTextStyles.KeypadLetters,
                                        color = palette.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Call + Backspace row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.size(64.dp))

            // Prominent green Call circle with perfect circular ripple
            CircularGlassButton(
                size = 74.dp,
                backgroundColor = palette.accentGreen,
                borderColor = Color.White.copy(alpha = 0.28f),
                shadowElevation = 8.dp,
                shadowColor = palette.accentGreen.copy(alpha = 0.45f),
                rippleColorOverride = Color.White,
                soundEvent = SoundEvent.BUTTON,
                modifier = Modifier.testTag("keypad_call_button"),
                onClick = { onCallClick(dialedNumber) }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Call",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }

            // Backspace button
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                if (dialedNumber.isNotEmpty()) {
                    CircularGlassButton(
                        size = 54.dp,
                        backgroundColor = Color.Transparent,
                        borderColor = Color.Transparent,
                        borderWidth = 0.dp,
                        rippleColorOverride = if (palette.isDark) Color.White else palette.primaryText,
                        soundEvent = SoundEvent.KEYPAD,
                        modifier = Modifier.testTag("keypad_backspace_button"),
                        onClick = onDeleteClick,
                        onLongClick = onClearClick
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Delete digit",
                            tint = palette.secondaryText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

private fun formatNumberDisplay(raw: String): String {
    if (raw.isEmpty()) return ""
    val digitsOnly = raw.filter { it.isDigit() }
    if (raw.any { !it.isDigit() } || digitsOnly.length > 10) return raw
    return when {
        digitsOnly.length <= 3 -> digitsOnly
        digitsOnly.length <= 7 -> "${digitsOnly.substring(0, 3)}-${digitsOnly.substring(3)}"
        else -> "(${digitsOnly.substring(0, 3)}) ${digitsOnly.substring(3, 6)}-${digitsOnly.substring(6)}"
    }
}
