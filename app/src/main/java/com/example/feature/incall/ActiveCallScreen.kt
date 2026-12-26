package com.example.feature.incall

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.LocalSoundPlayer
import com.example.core.audio.SoundEvent
import com.example.core.design.GlassTheme
import com.example.core.ui.CircularGlassButton
import com.example.core.ui.ContactPhotoAvatar
import com.example.core.ui.GlassActionDialogOverlay
import com.example.core.ui.GlassDialogAction
import com.example.core.ui.loadContactBitmap
import com.example.data.model.ActiveCallState
import com.example.telecom.AudioRouteOption
import com.example.telecom.CallStateRepository
import com.example.telecom.DisconnectReasonType
import com.example.telecom.GlassInCallService
import com.example.telecom.RealCallPhase
import com.example.telecom.TelecomCallSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ActiveCallOverlay {
    NONE,
    OPTIONS,
    DETAILS,
    LIVE_TRANSLATION
}

/**
 * Active Call screen preserving the exact 2x3 control grid:
 * Row 1: Speaker | Video (honestly disabled unless supported by active call) | Mute
 * Row 2: More    | End   | Keypad (real DTMF tones)
 *
 * Speaker & Mute reflect real confirmed Android Telecom state ONLY — never fake local overrides.
 * All circular controls use CircularGlassButton for perfect circular touch ripples.
 */
@Composable
fun ActiveCallScreen(
    callState: ActiveCallState,
    telecomSnapshot: TelecomCallSnapshot = TelecomCallSnapshot(),
    contactPhotoUri: String? = null,
    initialShowOptions: Boolean = false,
    onToggleHold: () -> Unit,
    onEndCall: () -> Unit,
    onShowFeedback: (String) -> Unit
) {
    val palette = GlassTheme.palette
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val playSound = LocalSoundPlayer.current
    val mediaController = remember(context) { CallMediaController(context) }

    var overlay by remember(initialShowOptions) {
        mutableStateOf(if (initialShowOptions) ActiveCallOverlay.OPTIONS else ActiveCallOverlay.NONE)
    }
    var showDtmfPad by remember { mutableStateOf(false) }
    var dtmfDigits by remember { mutableStateOf("") }

    // Local preview-only states (ignored completely during live Telecom calls!)
    var previewSpeakerOn by remember { mutableStateOf(false) }
    var previewMuted by remember { mutableStateOf(false) }

    var savedRecordings by remember { mutableStateOf(mediaController.listRecordings()) }
    var playingPath by remember { mutableStateOf<String?>(null) }

    var callElapsedSeconds by remember { mutableIntStateOf(0) }
    var holdElapsedSeconds by remember { mutableIntStateOf(0) }

    var isHoldAssistActive by remember { mutableStateOf(false) }
    var holdAssistSeconds by remember { mutableIntStateOf(0) }
    var holdAssistAlerted by remember { mutableStateOf(false) }

    var isScreenSharing by remember { mutableStateOf(false) }
    var screenShareSeconds by remember { mutableIntStateOf(0) }

    var translationLang by remember { mutableStateOf(TranslationLanguage.SPANISH) }
    var translationHistory by remember { mutableStateOf<List<TranslationEntry>>(emptyList()) }

    val isLiveTelecomCall = telecomSnapshot.isInProgress
    val coroutineScope = rememberCoroutineScope()
    var dtmfStopJob by remember { mutableStateOf<Job?>(null) }

    val displayCallerName = if (isLiveTelecomCall) {
        telecomSnapshot.callerDisplayName.ifBlank {
            telecomSnapshot.phoneNumber.ifBlank { stringResource(R.string.call_unknown_caller) }
        }
    } else callState.callerName
    val displayPhoneNumber = if (isLiveTelecomCall) telecomSnapshot.phoneNumber else callState.phoneNumber
    val effectiveOnHold = if (isLiveTelecomCall) telecomSnapshot.phase == RealCallPhase.HOLDING else callState.isOnHold

    // Single source of truth: real Telecom callbacks during live calls, preview state only in Settings preview.
    val effectiveAudioRoute = if (isLiveTelecomCall) {
        telecomSnapshot.audioRoute
    } else if (previewSpeakerOn) {
        AudioRouteOption.SPEAKER
    } else {
        AudioRouteOption.EARPIECE
    }
    val effectiveSpeakerOn = if (isLiveTelecomCall) {
        telecomSnapshot.isSpeakerActive
    } else {
        previewSpeakerOn
    }
    val effectiveMuted = if (isLiveTelecomCall) {
        telecomSnapshot.isMuted
    } else {
        previewMuted
    }
    val speakerEnabled = !isLiveTelecomCall || telecomSnapshot.speakerAvailable

    val disconnectStatusRes = when (CallStateRepository.mapDisconnectCause(telecomSnapshot.disconnectCode)) {
        DisconnectReasonType.BUSY -> R.string.call_status_busy
        DisconnectReasonType.REJECTED -> R.string.call_status_rejected
        DisconnectReasonType.FAILED -> R.string.call_status_failed
        DisconnectReasonType.DISCONNECTED -> R.string.call_status_disconnected
        else -> R.string.call_status_ended
    }
    val realStatusText = when (telecomSnapshot.phase) {
        RealCallPhase.NEW, RealCallPhase.DIALING -> stringResource(R.string.call_status_calling)
        RealCallPhase.CONNECTING -> stringResource(R.string.call_status_connecting)
        RealCallPhase.RINGING -> stringResource(R.string.call_status_ringing)
        RealCallPhase.ACTIVE -> stringResource(R.string.call_status_connected)
        RealCallPhase.HOLDING -> stringResource(R.string.call_status_on_hold)
        RealCallPhase.DISCONNECTING -> stringResource(R.string.call_status_ending)
        RealCallPhase.DISCONNECTED -> telecomSnapshot.disconnectReason.ifBlank { stringResource(disconnectStatusRes) }
        RealCallPhase.IDLE -> callState.statusText
    }

    val contactBitmap by produceState<ImageBitmap?>(initialValue = null, contactPhotoUri) {
        value = if (!contactPhotoUri.isNullOrBlank()) loadContactBitmap(context, contactPhotoUri) else null
    }
    val callerInitials = remember(displayCallerName) {
        val parts = displayCallerName.trim().split(" ").filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.isNotEmpty() -> parts[0].take(2).uppercase()
            else -> "#"
        }
    }

    // Lazily create TextToSpeech ONLY when Live Translation overlay opens to prevent call-entry crashes/hangs
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(overlay == ActiveCallOverlay.LIVE_TRANSLATION, context) {
        var createdEngine: TextToSpeech? = null
        if (overlay == ActiveCallOverlay.LIVE_TRANSLATION) {
            runCatching {
                createdEngine = TextToSpeech(context.applicationContext) { }
                ttsEngine = createdEngine
            }
        }
        onDispose {
            createdEngine?.let { engine ->
                runCatching {
                    engine.stop()
                    engine.shutdown()
                }
            }
            if (ttsEngine === createdEngine) {
                ttsEngine = null
            }
        }
    }

    DisposableEffect(mediaController) {
        onDispose {
            dtmfStopJob?.cancel()
            mediaController.release()
        }
    }

    // Timers for real connected duration, hold, Hold Assist, and screen sharing
    LaunchedEffect(
        isLiveTelecomCall,
        telecomSnapshot.connectTimeMillis,
        telecomSnapshot.phase,
        effectiveOnHold,
        isHoldAssistActive,
        isScreenSharing
    ) {
        while (true) {
            if (isLiveTelecomCall && telecomSnapshot.connectTimeMillis > 0L && telecomSnapshot.phase == RealCallPhase.ACTIVE) {
                callElapsedSeconds = ((System.currentTimeMillis() - telecomSnapshot.connectTimeMillis) / 1000L).toInt().coerceAtLeast(0)
            }
            delay(1_000L)
            if (effectiveOnHold) {
                holdElapsedSeconds++
            } else if (!isLiveTelecomCall) {
                callElapsedSeconds++
            } else if (telecomSnapshot.connectTimeMillis <= 0L && telecomSnapshot.phase == RealCallPhase.ACTIVE) {
                callElapsedSeconds++
            }
            if (isHoldAssistActive && !holdAssistAlerted) holdAssistSeconds++
            if (isScreenSharing) screenShareSeconds++
        }
    }

    val screenShareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            isScreenSharing = true
            screenShareSeconds = 0
            onShowFeedback("Screen sharing permission granted.")
        } else {
            isScreenSharing = false
            onShowFeedback("Screen sharing cancelled.")
        }
    }

    fun toggleScreenSharing() {
        if (isScreenSharing) {
            isScreenSharing = false
            screenShareSeconds = 0
            onShowFeedback("Screen sharing stopped.")
            return
        }
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpm == null) {
            onShowFeedback("Screen sharing unavailable on this device.")
            return
        }
        runCatching {
            screenShareLauncher.launch(mpm.createScreenCaptureIntent())
        }.onFailure {
            onShowFeedback("Could not open screen sharing prompt.")
        }
    }

    fun speakTranslated(text: String, lang: TranslationLanguage) {
        val engine = ttsEngine ?: return
        runCatching {
            engine.language = lang.locale
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tx_${System.currentTimeMillis()}")
        }.onFailure {
            onShowFeedback("Text-to-Speech unavailable for ${lang.displayName}.")
        }
    }

    fun addTranslation(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val translated = OnDevicePhraseTranslator.translate(trimmed, translationLang)
        translationHistory = listOf(
            TranslationEntry(
                id = System.currentTimeMillis(),
                original = trimmed,
                translated = translated,
                targetLang = translationLang
            )
        ) + translationHistory
        speakTranslated(translated, translationLang)
    }

    val speechInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) addTranslation(spoken)
        }
    }

    fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak phrase to translate")
        }
        runCatching { speechInputLauncher.launch(intent) }
            .onFailure { onShowFeedback("Voice input unavailable; type a phrase or tap a quick chip.") }
    }

    fun triggerHoldAssistAlert() {
        holdAssistAlerted = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        // Safely create and release ToneGenerator so native AudioTrack instances never leak
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { tone.release() }
            }, 420L)
        }
        onShowFeedback("Hold Assist alert: representative ready.")
    }

    fun performEndCall() {
        dtmfStopJob?.cancel()
        isScreenSharing = false
        isHoldAssistActive = false
        mediaController.release()
        GlassInCallService.disconnectCurrent()
        onEndCall()
    }

    BackHandler {
        when {
            overlay != ActiveCallOverlay.NONE -> {
                playSound(SoundEvent.MENU_CLOSE)
                overlay = ActiveCallOverlay.NONE
            }
            showDtmfPad -> {
                playSound(SoundEvent.KEYPAD_CLOSE)
                showDtmfPad = false
            }
            else -> performEndCall()
        }
    }

    val holdLabel = stringResource(if (effectiveOnHold) R.string.call_option_resume else R.string.call_option_hold)
    val detailsLabel = stringResource(R.string.call_option_details)
    val liveTranslationLabel = stringResource(R.string.call_option_live_translation)
    val holdAssistLabel = stringResource(if (isHoldAssistActive) R.string.call_option_stop_hold_assist else R.string.call_option_hold_assist)
    val screenShareLabel = stringResource(if (isScreenSharing) R.string.call_option_stop_screen_sharing else R.string.call_option_screen_sharing)
    val cancelLabel = stringResource(R.string.action_cancel)

    val callOptions = remember(
        effectiveOnHold,
        isHoldAssistActive,
        isScreenSharing,
        holdLabel,
        detailsLabel,
        liveTranslationLabel,
        holdAssistLabel,
        screenShareLabel,
        cancelLabel
    ) {
        listOf(
            GlassDialogAction(
                id = "hold_call",
                label = holdLabel,
                icon = if (effectiveOnHold) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                isSelected = effectiveOnHold
            ),
            GlassDialogAction(
                id = "call_details",
                label = detailsLabel,
                icon = Icons.Outlined.Info
            ),
            GlassDialogAction(
                id = "live_translation",
                label = liveTranslationLabel,
                icon = Icons.Outlined.Chat
            ),
            GlassDialogAction(
                id = "hold_assist",
                label = holdAssistLabel,
                icon = Icons.Rounded.AutoAwesome,
                isSelected = isHoldAssistActive
            ),
            GlassDialogAction(
                id = "screen_sharing",
                label = screenShareLabel,
                icon = Icons.Rounded.ScreenShare,
                isSelected = isScreenSharing
            ),
            GlassDialogAction(
                id = "cancel",
                label = cancelLabel,
                isCancel = true
            )
        )
    }

    BoxWithConstraints(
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
        val isCompactHeight = maxHeight < 520.dp
        val scrollModifier = if (isCompactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(scrollModifier)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 8.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: audio route pill + active Screen Sharing badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (telecomSnapshot.isAudioRouteChanging) {
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), RoundedCornerShape(18.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.audio_switching),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(36.dp))
                }

                if (isScreenSharing) {
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF0A84FF).copy(alpha = 0.85f))
                            .clickable { toggleScreenSharing() }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ScreenShare,
                            contentDescription = "Stop sharing",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Sharing ${formatElapsed(screenShareSeconds)}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 18.dp))

            if (!isCompactHeight) {
                ContactPhotoAvatar(
                    bitmap = contactBitmap,
                    initials = callerInitials,
                    color = Color.White.copy(alpha = 0.20f),
                    accentBorder = Color.White,
                    sizeDp = 76
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            val statusDisplay = when {
                effectiveOnHold -> "${stringResource(R.string.call_status_on_hold)} · ${formatElapsed(holdElapsedSeconds)}"
                isLiveTelecomCall && telecomSnapshot.phase == RealCallPhase.ACTIVE -> "$realStatusText · ${formatElapsed(callElapsedSeconds)}"
                isLiveTelecomCall -> realStatusText
                else -> "${callState.statusText} ${formatElapsed(callElapsedSeconds)}"
            }
            Text(
                text = statusDisplay,
                color = if (effectiveOnHold) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.78f),
                fontSize = 16.sp,
                fontWeight = if (effectiveOnHold) FontWeight.Medium else FontWeight.Normal
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = displayCallerName,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (displayPhoneNumber.isNotBlank() && displayPhoneNumber != displayCallerName) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = displayPhoneNumber,
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 15.sp
                )
            }

            // Resume Hold pill if on hold
            if (effectiveOnHold) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), RoundedCornerShape(18.dp))
                        .clickable {
                            GlassInCallService.toggleHoldCurrent(false)
                            onToggleHold()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.call_option_resume), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }

            // Hold Assist active banner
            if (isHoldAssistActive) {
                Spacer(modifier = Modifier.height(14.dp))
                HoldAssistBanner(
                    elapsedSeconds = holdAssistSeconds,
                    agentAlertTriggered = holdAssistAlerted,
                    onTriggerAlert = { triggerHoldAssistAlert() },
                    onDismiss = {
                        isHoldAssistActive = false
                        holdAssistSeconds = 0
                        holdAssistAlerted = false
                    }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // In-call DTMF Keypad with perfectly circular ripples & canceled previous stop job
            if (showDtmfPad) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 18.dp)
                ) {
                    if (dtmfDigits.isNotEmpty()) {
                        Text(dtmfDigits, color = Color.White, fontSize = 24.sp, maxLines = 1)
                    }
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("*", "0", "#")
                    ).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                            row.forEach { d ->
                                CircularGlassButton(
                                    size = 62.dp,
                                    backgroundColor = Color.White.copy(alpha = 0.16f),
                                    borderColor = Color.White.copy(alpha = 0.28f),
                                    borderWidth = 0.8.dp,
                                    // Never play local keypad UI tone on top of real Telecom DTMF
                                    soundEvent = if (isLiveTelecomCall) null else SoundEvent.KEYPAD,
                                    onClick = {
                                        dtmfDigits += d
                                        if (isLiveTelecomCall && d.isNotEmpty()) {
                                            val digit = d.first()
                                            dtmfStopJob?.cancel()
                                            GlassInCallService.stopDtmf()
                                            if (GlassInCallService.playDtmf(digit)) {
                                                dtmfStopJob = coroutineScope.launch {
                                                    delay(160L)
                                                    GlassInCallService.stopDtmf()
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    Text(d, color = Color.White, fontSize = 24.sp)
                                }
                            }
                        }
                    }
                }
            }

            // 2x3 control grid:
            // Row 1: Speaker | Video (disabled unless active call supports video) | Mute
            // Row 2: More    | End                                                | Keypad
            val speakerLabel = stringResource(R.string.call_speaker)
            val videoLabel = stringResource(R.string.call_video)
            val videoUnavailableMsg = stringResource(R.string.call_video_unavailable)
            val muteLabel = stringResource(R.string.call_mute)
            val moreLabel = stringResource(R.string.call_more)
            val endLabel = stringResource(R.string.call_end)
            val keypadLabel = stringResource(R.string.call_keypad)
            val routeBluetoothMsg = stringResource(R.string.call_route_bluetooth)
            val routeHeadsetMsg = stringResource(R.string.call_route_headset)
            val speakerUnavailableMsg = stringResource(R.string.audio_speaker_unavailable)
            val serviceUnavailableMsg = stringResource(R.string.audio_service_unavailable)

            val audioIcon = when (effectiveAudioRoute) {
                AudioRouteOption.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                AudioRouteOption.WIRED_HEADSET -> Icons.Rounded.HeadsetMic
                else -> Icons.AutoMirrored.Rounded.VolumeUp
            }
            val audioLabel = when (effectiveAudioRoute) {
                AudioRouteOption.BLUETOOTH -> routeBluetoothMsg
                AudioRouteOption.WIRED_HEADSET -> routeHeadsetMsg
                else -> speakerLabel
            }
            val audioHighlighted = effectiveAudioRoute != AudioRouteOption.EARPIECE

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CallCircleControl(
                        icon = audioIcon,
                        label = audioLabel,
                        isActive = audioHighlighted,
                        enabled = speakerEnabled && !telecomSnapshot.isAudioRouteChanging,
                        activeTint = Color(0xFF142A36),
                        soundEvent = SoundEvent.SPEAKER_TOGGLE,
                        onClick = {
                            if (isLiveTelecomCall) {
                                val sent = GlassInCallService.toggleSpeaker { ok ->
                                    if (!ok) onShowFeedback(serviceUnavailableMsg)
                                }
                                if (!sent && !telecomSnapshot.speakerAvailable) {
                                    onShowFeedback(speakerUnavailableMsg)
                                }
                            } else {
                                previewSpeakerOn = !previewSpeakerOn
                            }
                        },
                        testTag = "call_speaker_button"
                    )
                    CallCircleControl(
                        icon = Icons.Rounded.Videocam,
                        label = videoLabel,
                        isActive = false,
                        enabled = true,
                        dimmed = !telecomSnapshot.supportsVideoTx,
                        soundEvent = SoundEvent.BUTTON,
                        onClick = { onShowFeedback(videoUnavailableMsg) },
                        testTag = "call_video_button"
                    )
                    CallCircleControl(
                        icon = Icons.Rounded.MicOff,
                        label = muteLabel,
                        isActive = effectiveMuted,
                        enabled = !telecomSnapshot.isMuteChanging,
                        activeTint = Color(0xFF142A36),
                        soundEvent = SoundEvent.MUTE_TOGGLE,
                        onClick = {
                            if (isLiveTelecomCall) {
                                val nextMuted = !telecomSnapshot.isMuted
                                val sent = GlassInCallService.setMicrophoneMuted(nextMuted) { ok ->
                                    if (!ok) onShowFeedback(serviceUnavailableMsg)
                                }
                                if (!sent && !GlassInCallService.isServiceConnected()) {
                                    onShowFeedback(serviceUnavailableMsg)
                                }
                            } else {
                                previewMuted = !previewMuted
                            }
                        },
                        testTag = "call_mute_button"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CallCircleControl(
                        icon = Icons.Rounded.MoreHoriz,
                        label = moreLabel,
                        soundEvent = SoundEvent.MENU_OPEN,
                        onClick = { overlay = ActiveCallOverlay.OPTIONS },
                        testTag = "call_more_button"
                    )
                    CallCircleControl(
                        icon = Icons.Rounded.CallEnd,
                        label = endLabel,
                        forceBgColor = Color(0xFFE54237),
                        forceIconTint = Color.White,
                        forceBorderColor = Color(0xFFFF7A70).copy(alpha = 0.45f),
                        hasGlow = true,
                        soundEvent = SoundEvent.CANCEL_CALL,
                        onClick = { performEndCall() },
                        testTag = "call_end_button"
                    )
                    CallCircleControl(
                        icon = Icons.Rounded.Dialpad,
                        label = keypadLabel,
                        isActive = showDtmfPad,
                        activeTint = Color(0xFF142A36),
                        soundEvent = if (showDtmfPad) SoundEvent.KEYPAD_CLOSE else SoundEvent.KEYPAD_OPEN,
                        onClick = { showDtmfPad = !showDtmfPad },
                        testTag = "call_keypad_button"
                    )
                }
            }
        }

        // Call Options Glass Modal
        GlassActionDialogOverlay(
            visible = overlay == ActiveCallOverlay.OPTIONS,
            title = stringResource(R.string.dialog_call_options),
            actions = callOptions,
            scrimColor = Color.Black.copy(alpha = 0.16f),
            onActionClick = { action ->
                overlay = ActiveCallOverlay.NONE
                when (action.id) {
                    "hold_call" -> {
                        val nextHold = !effectiveOnHold
                        GlassInCallService.toggleHoldCurrent(nextHold)
                        onToggleHold()
                        if (!nextHold) holdElapsedSeconds = 0
                    }
                    "call_details" -> {
                        savedRecordings = mediaController.listRecordings()
                        overlay = ActiveCallOverlay.DETAILS
                    }
                    "live_translation" -> overlay = ActiveCallOverlay.LIVE_TRANSLATION
                    "hold_assist" -> {
                        if (isHoldAssistActive) {
                            isHoldAssistActive = false
                            holdAssistSeconds = 0
                            holdAssistAlerted = false
                            onShowFeedback("Hold Assist stopped.")
                        } else {
                            isHoldAssistActive = true
                            holdAssistSeconds = 0
                            holdAssistAlerted = false
                            onShowFeedback("Hold Assist active · monitoring hold timer.")
                        }
                    }
                    "screen_sharing" -> toggleScreenSharing()
                }
            },
            onDismiss = {
                playSound(SoundEvent.MENU_CLOSE)
                overlay = ActiveCallOverlay.NONE
            }
        )

        // Call Details Modal
        if (overlay == ActiveCallOverlay.DETAILS) {
            CallDetailsModal(
                callerName = displayCallerName,
                phoneNumber = displayPhoneNumber,
                statusLabel = if (effectiveOnHold) stringResource(R.string.call_status_on_hold) else realStatusText,
                elapsedSeconds = callElapsedSeconds,
                isSpeakerOn = effectiveSpeakerOn,
                isMuted = effectiveMuted,
                recordings = savedRecordings,
                playingPath = playingPath,
                onTogglePlay = { file ->
                    val nowPlaying = mediaController.togglePlayback(file) {
                        playingPath = null
                    }
                    playingPath = if (nowPlaying) file.absolutePath else null
                },
                onDeleteRecording = { file ->
                    mediaController.deleteRecording(file)
                    if (playingPath == file.absolutePath) playingPath = null
                    savedRecordings = mediaController.listRecordings()
                },
                onDismiss = {
                    mediaController.stopPlayback()
                    playingPath = null
                    overlay = ActiveCallOverlay.NONE
                }
            )
        }

        // Live Translation Panel
        if (overlay == ActiveCallOverlay.LIVE_TRANSLATION) {
            LiveTranslationModal(
                selectedLanguage = translationLang,
                entries = translationHistory,
                onSelectLanguage = { translationLang = it },
                onTranslateText = { addTranslation(it) },
                onSpeakText = { text, lang -> speakTranslated(text, lang) },
                onVoiceInputClick = { launchSpeechRecognizer() },
                onDismiss = { overlay = ActiveCallOverlay.NONE }
            )
        }
    }
}

@Composable
private fun CallCircleControl(
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    enabled: Boolean = true,
    dimmed: Boolean = false,
    activeTint: Color = Color(0xFF142A36),
    forceBgColor: Color? = null,
    forceIconTint: Color? = null,
    forceBorderColor: Color? = null,
    hasGlow: Boolean = false,
    soundEvent: SoundEvent? = SoundEvent.BUTTON,
    onClick: () -> Unit,
    testTag: String
) {
    val targetBg = forceBgColor ?: when {
        isActive -> Color.White
        dimmed -> Color.White.copy(alpha = 0.11f)
        else -> Color.White.copy(alpha = 0.20f)
    }
    val targetTint = forceIconTint ?: when {
        isActive -> activeTint
        dimmed -> Color.White.copy(alpha = 0.38f)
        else -> Color.White
    }
    val borderColor = forceBorderColor ?: if (dimmed) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.34f)

    // Smooth 200ms visual state transitions when Telecom confirms Speaker / Mute
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = 200),
        label = "call_circle_bg"
    )
    val animatedTint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(durationMillis = 200),
        label = "call_circle_tint"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularGlassButton(
            size = 72.dp,
            enabled = enabled,
            backgroundColor = animatedBg,
            borderColor = borderColor,
            shadowElevation = if (hasGlow) 14.dp else 0.dp,
            shadowColor = (forceBgColor ?: Color.White).copy(alpha = 0.65f),
            rippleColorOverride = if (isActive) Color(0xFF142A36) else null,
            soundEvent = soundEvent,
            modifier = Modifier.testTag(testTag),
            onClick = onClick
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = animatedTint,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = label,
            color = Color.White.copy(alpha = if (dimmed) 0.56f else if (isActive) 1f else 0.90f),
            fontSize = 13.sp,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

