package com.example.core.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.LocalSoundPlayer
import com.example.core.audio.SoundEvent
import com.example.core.design.GlassTheme
import com.example.data.preferences.CallConfirmationSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Immutable
data class PendingCallRequest(
    val displayName: String,
    val phoneNumber: String,
    val avatarColorHex: Long = 0xFF1F3B63,
    val photoUri: String? = null,
    val requestId: Long = System.nanoTime()
) {
    val initials: String
        get() {
            val words = displayName.trim().split(" ").filter { it.isNotBlank() }
            return when {
                words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
                words.isNotEmpty() -> words[0].take(2).uppercase()
                phoneNumber.isNotBlank() -> phoneNumber.filter { it.isDigit() }.take(2).ifEmpty { "#" }
                else -> "?"
            }
        }
}

/**
 * Pure helper computing whether a countdown tick should cancel the dialog.
 * Never returns an action that initiates a call.
 */
fun shouldAutoCancelCountdown(enableCountdown: Boolean, remainingSeconds: Int): Boolean {
    return enableCountdown && remainingSeconds <= 0
}

@Composable
fun CallConfirmationDialogOverlay(
    request: PendingCallRequest?,
    settings: CallConfirmationSettings,
    onCancel: () -> Unit,
    onConfirmCall: (PendingCallRequest) -> Unit
) {
    val visible = request != null
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val animDuration = remember(settings.popupAnimationSpeed, reducedMotion) {
        if (reducedMotion) 0 else (240f / settings.popupAnimationSpeed.coerceIn(0.5f, 1.8f)).toInt()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(animDuration)),
        exit = fadeOut(tween((animDuration * 0.75f).toInt()))
    ) {
        val currentRequest = request ?: return@AnimatedVisibility
        val palette = GlassTheme.palette
        val isDark = palette.isDark
        val accentColor = Color(settings.popupAccentHex)

        var hasSubmitted by remember(currentRequest.requestId) { mutableStateOf(false) }
        var remainingSeconds by remember(currentRequest.requestId, settings.enableCountdown, settings.countdownSeconds) {
            mutableIntStateOf(settings.countdownSeconds.coerceIn(5, 15))
        }

        val playSound = LocalSoundPlayer.current

        // Play subtle optional feedback when popup appears (uses reused low-latency SoundPool)
        LaunchedEffect(currentRequest.requestId) {
            if (settings.confirmationVibration) {
                triggerConfirmationHaptic(context)
            }
            if (settings.confirmationSound) {
                playSound(SoundEvent.CONFIRM_CALL)
            }
        }

        // Optional auto-cancel countdown — STRICTLY cancels and NEVER auto-calls!
        LaunchedEffect(currentRequest.requestId, settings.enableCountdown, settings.countdownSeconds, hasSubmitted) {
            if (!settings.enableCountdown || hasSubmitted) return@LaunchedEffect
            while (remainingSeconds > 0 && !hasSubmitted) {
                delay(1_000L)
                remainingSeconds -= 1
            }
            if (!hasSubmitted && shouldAutoCancelCountdown(settings.enableCountdown, remainingSeconds)) {
                hasSubmitted = true
                onCancel()
            }
        }

        BackHandler(enabled = true) {
            if (!hasSubmitted) {
                hasSubmitted = true
                onCancel()
            }
        }

        val contactBitmap by produceState<ImageBitmap?>(initialValue = null, currentRequest.photoUri, settings.showContactPicture) {
            value = if (settings.showContactPicture && !currentRequest.photoUri.isNullOrBlank()) {
                loadContactBitmap(context, currentRequest.photoUri)
            } else null
        }

        val surfaceBase = if (isDark) Color(0xFF141821) else Color(0xFFFDFEFF)
        val glassAlpha = settings.popupTransparency.coerceIn(0.45f, 1.0f)
        val cornerRadius = settings.popupCornerRadius.coerceIn(16f, 44f).dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.34f))
                .testTag("call_confirmation_scrim")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (!hasSubmitted) {
                        hasSubmitted = true
                        onCancel()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = if (reducedMotion) fadeIn(tween(0)) else scaleIn(
                            initialScale = 0.88f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = (Spring.StiffnessMediumLow * settings.popupAnimationSpeed).coerceIn(180f, 650f)
                            )
                        ),
                        exit = if (reducedMotion) fadeOut(tween(0)) else scaleOut(
                            targetScale = 0.92f,
                            animationSpec = tween(150)
                        )
                    )
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(cornerRadius),
                        ambientColor = Color.Black.copy(alpha = 0.30f),
                        spotColor = accentColor.copy(alpha = 0.24f)
                    )
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                surfaceBase.copy(alpha = (glassAlpha + 0.06f).coerceAtMost(0.98f)),
                                surfaceBase.copy(alpha = glassAlpha)
                            )
                        )
                    )
                    .border(
                        BorderStroke(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.28f else 0.85f),
                                    Color.White.copy(alpha = if (isDark) 0.08f else 0.32f)
                                )
                            )
                        ),
                        shape = RoundedCornerShape(cornerRadius)
                    )
                    .testTag("call_confirmation_dialog")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* Absorb taps inside card */ }
                    .padding(horizontal = 24.dp, vertical = 26.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (settings.showContactPicture) {
                        ContactPhotoAvatar(
                            bitmap = contactBitmap,
                            initials = currentRequest.initials,
                            color = Color(currentRequest.avatarColorHex),
                            accentBorder = accentColor,
                            sizeDp = 76
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Text(
                        text = currentRequest.displayName.ifBlank { currentRequest.phoneNumber },
                        color = palette.primaryText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("confirm_call_name")
                    )

                    if (settings.showPhoneNumber && currentRequest.phoneNumber.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentRequest.phoneNumber,
                            color = palette.secondaryText,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("confirm_call_number")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.confirm_call_message),
                        color = palette.primaryText.copy(alpha = 0.88f),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp,
                        modifier = Modifier.testTag("confirm_call_message")
                    )

                    if (settings.enableCountdown) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(accentColor.copy(alpha = if (isDark) 0.22f else 0.12f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.confirm_call_countdown_label, remainingSeconds),
                                color = accentColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("confirm_call_countdown")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!hasSubmitted) {
                                    hasSubmitted = true
                                    onCancel()
                                }
                            },
                            enabled = !hasSubmitted,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, palette.separator.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = palette.primaryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("confirm_call_cancel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.action_cancel),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                if (!hasSubmitted) {
                                    hasSubmitted = true
                                    onConfirmCall(currentRequest)
                                }
                            },
                            enabled = !hasSubmitted,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("confirm_call_confirm_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.action_call),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactPhotoAvatar(
    bitmap: ImageBitmap?,
    initials: String,
    color: Color,
    accentBorder: Color,
    sizeDp: Int
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(color)
            .border(BorderStroke(2.dp, accentBorder.copy(alpha = 0.45f)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = initials,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                fontSize = (sizeDp * 0.34f).sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

suspend fun loadContactBitmap(context: Context, uriString: String): ImageBitmap? {
    return withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
}

private fun triggerConfirmationHaptic(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(24L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(24L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(24L)
            }
        }
    }
}


