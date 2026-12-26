package com.example.feature.incall

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.design.GlassTheme
import com.example.core.ui.ContactPhotoAvatar
import com.example.core.ui.GlassSlideButton
import com.example.core.ui.loadContactBitmap
import com.example.telecom.TelecomCallSnapshot

/**
 * Full-screen incoming call UI bound directly to Android Telecom's Call.STATE_RINGING.
 * Never auto-answers; requires explicit Accept or Decline action from the user.
 */
@Composable
fun IncomingCallScreen(
    snapshot: TelecomCallSnapshot,
    photoUri: String?,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val palette = GlassTheme.palette
    val context = LocalContext.current

    // Prevent accidental back press from answering or dropping without explicit intent
    BackHandler(enabled = true) { /* User must explicitly Accept or Decline */ }

    val contactBitmap by produceState<ImageBitmap?>(initialValue = null, photoUri) {
        value = if (!photoUri.isNullOrBlank()) loadContactBitmap(context, photoUri) else null
    }

    val title = snapshot.callerDisplayName.ifBlank {
        snapshot.phoneNumber.ifBlank { stringResource(R.string.call_unknown_caller) }
    }
    val initials = title.trim().split(" ").filter { it.isNotBlank() }.let { parts ->
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.isNotEmpty() -> parts[0].take(2).uppercase()
            else -> "#"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.callGradientTop,
                        palette.callGradientMid,
                        palette.callGradientBottom
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.call_status_incoming),
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(22.dp))

            ContactPhotoAvatar(
                bitmap = contactBitmap,
                initials = initials,
                color = Color.White.copy(alpha = 0.22f),
                accentBorder = Color.White,
                sizeDp = 104
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = title,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (snapshot.phoneNumber.isNotBlank() && snapshot.phoneNumber != title) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = snapshot.phoneNumber,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            GlassSlideButton(
                text = stringResource(R.string.call_slide_to_answer),
                completedText = stringResource(R.string.call_status_connecting),
                thumbIcon = Icons.Rounded.Call,
                accentColor = Color(0xFF28CD41),
                testTag = "incoming_slide_to_answer",
                onSlideComplete = onAccept
            )

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IncomingActionCircle(
                    icon = Icons.Rounded.CallEnd,
                    label = stringResource(R.string.call_action_decline),
                    backgroundColor = Color(0xFFE54237),
                    onClick = onDecline,
                    testTag = "incoming_decline_button"
                )
                IncomingActionCircle(
                    icon = Icons.Rounded.Call,
                    label = stringResource(R.string.call_action_accept),
                    backgroundColor = Color(0xFF28CD41),
                    onClick = onAccept,
                    testTag = "incoming_accept_button"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun IncomingActionCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    backgroundColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        com.example.core.ui.CircularGlassButton(
            size = 72.dp,
            backgroundColor = backgroundColor,
            borderColor = Color.White.copy(alpha = 0.35f),
            shadowElevation = 14.dp,
            shadowColor = backgroundColor.copy(alpha = 0.55f),
            soundEvent = com.example.core.audio.SoundEvent.BUTTON,
            modifier = Modifier.testTag(testTag),
            onClick = onClick
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
