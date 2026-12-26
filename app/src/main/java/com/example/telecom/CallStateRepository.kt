package com.example.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.DisconnectCause
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class RealCallPhase {
    IDLE,
    NEW,
    CONNECTING,
    DIALING,
    RINGING,
    ACTIVE,
    HOLDING,
    DISCONNECTING,
    DISCONNECTED
}

enum class AudioRouteOption {
    EARPIECE,
    SPEAKER,
    BLUETOOTH,
    WIRED_HEADSET
}

enum class DisconnectReasonType {
    NONE,
    ENDED,
    BUSY,
    REJECTED,
    FAILED,
    DISCONNECTED
}

@Immutable
data class TelecomCallSnapshot(
    val phase: RealCallPhase = RealCallPhase.IDLE,
    val phoneNumber: String = "",
    val callerDisplayName: String = "",
    val isIncoming: Boolean = false,
    val connectTimeMillis: Long = 0L,
    val disconnectCode: Int = DisconnectCause.UNKNOWN,
    val disconnectReason: String = "",
    val isMuted: Boolean = false,
    val isMuteChanging: Boolean = false,
    val audioRoute: AudioRouteOption = AudioRouteOption.EARPIECE,
    val audioEndpointName: String = "",
    val supportedAudioRoutes: Set<AudioRouteOption> = setOf(AudioRouteOption.EARPIECE, AudioRouteOption.SPEAKER),
    val isAudioRouteChanging: Boolean = false,
    val isTelecomServiceConnected: Boolean = false,
    val lastAudioError: String = "",
    val supportsVideoTx: Boolean = false,
    val supportsHold: Boolean = false,
    val lastUpdatedMillis: Long = 0L
) {
    val isInProgress: Boolean
        get() = phase != RealCallPhase.IDLE && phase != RealCallPhase.DISCONNECTED

    val isRingingIncoming: Boolean
        get() = phase == RealCallPhase.RINGING && isIncoming

    val isSpeakerActive: Boolean
        get() = audioRoute == AudioRouteOption.SPEAKER

    val speakerAvailable: Boolean
        get() = AudioRouteOption.SPEAKER in supportedAudioRoutes

    val hasBluetoothEndpoint: Boolean
        get() = AudioRouteOption.BLUETOOTH in supportedAudioRoutes

    val hasWiredHeadsetEndpoint: Boolean
        get() = AudioRouteOption.WIRED_HEADSET in supportedAudioRoutes
}

object CallStateRepository {
    private val _callState = MutableStateFlow(TelecomCallSnapshot())
    val callState: StateFlow<TelecomCallSnapshot> = _callState.asStateFlow()

    fun setServiceConnected(connected: Boolean) {
        _callState.update { current ->
            current.copy(
                isTelecomServiceConnected = connected,
                isAudioRouteChanging = if (!connected) false else current.isAudioRouteChanging,
                isMuteChanging = if (!connected) false else current.isMuteChanging,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
    }

    fun updateFromCall(call: Call, stateOverride: Int? = null) {
        val details = runCatching { call.details }.getOrNull()
        val rawState = stateOverride ?: readCallStateCompat(call)
        val phase = mapTelecomState(rawState)
        val handleNumber = details?.handle?.schemeSpecificPart?.trim().orEmpty()
        val displayName = details?.callerDisplayName?.trim().orEmpty()
            .ifBlank { details?.contactDisplayName?.trim().orEmpty() }
            .ifBlank { handleNumber }

        val direction = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            details?.callDirection ?: Call.Details.DIRECTION_UNKNOWN
        } else {
            Call.Details.DIRECTION_UNKNOWN
        }
        val isIncoming = direction == Call.Details.DIRECTION_INCOMING ||
            (direction == Call.Details.DIRECTION_UNKNOWN && phase == RealCallPhase.RINGING)

        val capabilities = details?.callCapabilities ?: 0
        val supportsVideoTx = (capabilities and Call.Details.CAPABILITY_SUPPORTS_VT_LOCAL_TX) != 0
        val supportsHold = (capabilities and Call.Details.CAPABILITY_HOLD) != 0 ||
            (capabilities and Call.Details.CAPABILITY_SUPPORT_HOLD) != 0

        val cause = details?.disconnectCause
        val disconnectCode = cause?.code ?: DisconnectCause.UNKNOWN
        val disconnectReason = cause?.label?.toString().orEmpty()
            .ifBlank { cause?.description?.toString().orEmpty() }

        _callState.update { current ->
            val connectTime = details?.connectTimeMillis ?: 0L
            current.copy(
                phase = phase,
                phoneNumber = handleNumber.ifBlank { current.phoneNumber },
                callerDisplayName = displayName.ifBlank { current.callerDisplayName },
                isIncoming = if (direction != Call.Details.DIRECTION_UNKNOWN) isIncoming else (current.isIncoming || phase == RealCallPhase.RINGING),
                connectTimeMillis = if (connectTime > 0L) connectTime else current.connectTimeMillis,
                disconnectCode = disconnectCode,
                disconnectReason = disconnectReason,
                supportsVideoTx = supportsVideoTx,
                supportsHold = supportsHold,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
    }

    fun updateAudioState(audioState: CallAudioState) {
        val route = when (audioState.route) {
            CallAudioState.ROUTE_SPEAKER -> AudioRouteOption.SPEAKER
            CallAudioState.ROUTE_BLUETOOTH -> AudioRouteOption.BLUETOOTH
            CallAudioState.ROUTE_WIRED_HEADSET -> AudioRouteOption.WIRED_HEADSET
            else -> AudioRouteOption.EARPIECE
        }
        val supported = buildSet {
            val mask = audioState.supportedRouteMask
            if ((mask and CallAudioState.ROUTE_EARPIECE) != 0) add(AudioRouteOption.EARPIECE)
            if ((mask and CallAudioState.ROUTE_SPEAKER) != 0) add(AudioRouteOption.SPEAKER)
            if ((mask and CallAudioState.ROUTE_BLUETOOTH) != 0) add(AudioRouteOption.BLUETOOTH)
            if ((mask and CallAudioState.ROUTE_WIRED_HEADSET) != 0) add(AudioRouteOption.WIRED_HEADSET)
        }
        updateAudioSnapshot(
            route = route,
            endpointName = "",
            supportedRoutes = supported,
            isMuted = audioState.isMuted
        )
    }

    /**
     * Updates confirmed audio endpoint state from Telecom (API 34+ CallEndpoint or legacy CallAudioState).
     * Clears pending transition flags and errors because this represents confirmed system truth.
     */
    fun updateAudioSnapshot(
        route: AudioRouteOption? = null,
        endpointName: String? = null,
        supportedRoutes: Set<AudioRouteOption>? = null,
        isMuted: Boolean? = null
    ) {
        _callState.update { current ->
            current.copy(
                audioRoute = route ?: current.audioRoute,
                audioEndpointName = endpointName ?: current.audioEndpointName,
                supportedAudioRoutes = supportedRoutes?.takeIf { it.isNotEmpty() } ?: current.supportedAudioRoutes,
                isMuted = isMuted ?: current.isMuted,
                isAudioRouteChanging = if (route != null) false else current.isAudioRouteChanging,
                isMuteChanging = if (isMuted != null) false else current.isMuteChanging,
                lastAudioError = if (route != null || isMuted != null) "" else current.lastAudioError,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
    }

    fun setAudioRoutePending(pending: Boolean, error: String = "") {
        _callState.update { current ->
            current.copy(
                isAudioRouteChanging = pending,
                lastAudioError = if (error.isNotEmpty()) error else if (pending) "" else current.lastAudioError,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
    }

    fun setMutePending(pending: Boolean, error: String = "") {
        _callState.update { current ->
            current.copy(
                isMuteChanging = pending,
                lastAudioError = if (error.isNotEmpty()) error else if (pending) "" else current.lastAudioError,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
    }

    fun markDisconnected(code: Int = DisconnectCause.LOCAL, reason: String = "") {
        _callState.update { current ->
            current.copy(
                phase = RealCallPhase.DISCONNECTED,
                disconnectCode = code,
                disconnectReason = reason,
                isAudioRouteChanging = false,
                isMuteChanging = false,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        }
    }

    fun resetToIdle() {
        val keepConnected = _callState.value.isTelecomServiceConnected
        _callState.value = TelecomCallSnapshot(isTelecomServiceConnected = keepConnected)
    }

    /**
     * Computes the preferred route when toggling the Speaker button during an active call.
     * Respects connected Bluetooth or wired headsets when turning speaker OFF.
     */
    fun computeSpeakerToggleTarget(
        currentRoute: AudioRouteOption,
        supportedRoutes: Set<AudioRouteOption>
    ): AudioRouteOption? {
        return if (currentRoute != AudioRouteOption.SPEAKER) {
            if (AudioRouteOption.SPEAKER in supportedRoutes) AudioRouteOption.SPEAKER else null
        } else {
            when {
                AudioRouteOption.BLUETOOTH in supportedRoutes -> AudioRouteOption.BLUETOOTH
                AudioRouteOption.WIRED_HEADSET in supportedRoutes -> AudioRouteOption.WIRED_HEADSET
                AudioRouteOption.EARPIECE in supportedRoutes -> AudioRouteOption.EARPIECE
                else -> supportedRoutes.firstOrNull { it != AudioRouteOption.SPEAKER }
            }
        }
    }

    fun mapTelecomState(state: Int): RealCallPhase {
        return when (state) {
            Call.STATE_NEW -> RealCallPhase.NEW
            Call.STATE_CONNECTING -> RealCallPhase.CONNECTING
            Call.STATE_DIALING -> RealCallPhase.DIALING
            Call.STATE_RINGING -> RealCallPhase.RINGING
            Call.STATE_ACTIVE -> RealCallPhase.ACTIVE
            Call.STATE_HOLDING -> RealCallPhase.HOLDING
            Call.STATE_DISCONNECTING -> RealCallPhase.DISCONNECTING
            Call.STATE_DISCONNECTED -> RealCallPhase.DISCONNECTED
            else -> RealCallPhase.NEW
        }
    }

    fun mapDisconnectCause(code: Int): DisconnectReasonType {
        return when (code) {
            DisconnectCause.BUSY -> DisconnectReasonType.BUSY
            DisconnectCause.REJECTED, DisconnectCause.MISSED -> DisconnectReasonType.REJECTED
            DisconnectCause.ERROR, DisconnectCause.RESTRICTED, DisconnectCause.CONNECTION_MANAGER_NOT_SUPPORTED -> DisconnectReasonType.FAILED
            DisconnectCause.LOCAL, DisconnectCause.REMOTE, DisconnectCause.CANCELED -> DisconnectReasonType.ENDED
            DisconnectCause.UNKNOWN, DisconnectCause.OTHER -> DisconnectReasonType.DISCONNECTED
            else -> DisconnectReasonType.ENDED
        }
    }

    @Suppress("DEPRECATION")
    private fun readCallStateCompat(call: Call): Int {
        return runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                call.details?.state ?: call.state
            } else {
                call.state
            }
        }.getOrDefault(Call.STATE_NEW)
    }
}

