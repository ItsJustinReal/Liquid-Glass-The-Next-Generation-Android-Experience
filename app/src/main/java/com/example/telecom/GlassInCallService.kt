package com.example.telecom

import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.OutcomeReceiver
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.telecom.DisconnectCause
import android.telecom.InCallService
import android.telecom.VideoProfile
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real Android Telecom InCallService bound by the system whenever this app holds
 * RoleManager.ROLE_DIALER. Bridges live Call callbacks, API 34+ CallEndpoint routing
 * (with API 24-33 CallAudioState fallback), real Telecom mute, DTMF, hold, answer,
 * reject, disconnect, and incoming-call notifications.
 */
class GlassInCallService : InCallService() {

    private val mainHandler = Handler(Looper.getMainLooper())

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            CallStateRepository.updateFromCall(call, stateOverride = state)
            handleStateSideEffects(state)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            CallStateRepository.updateFromCall(call)
        }

        override fun onCallDestroyed(call: Call) {
            CallNotificationHelper.cancelIncomingCallNotification(this@GlassInCallService)
            if (_activeCall.value === call) {
                runCatching { call.unregisterCallback(this) }
                _activeCall.value = null
            }
            routeRequestInFlight.set(false)
            muteRequestInFlight.set(false)
        }
    }

    override fun onCreate() {
        super.onCreate()
        serviceRef = WeakReference(this)
        CallStateRepository.setServiceConnected(true)
        CallNotificationHelper.ensureChannel(this)
    }

    override fun onDestroy() {
        CallNotificationHelper.cancelIncomingCallNotification(this)
        _activeCall.value?.let { existing ->
            runCatching { existing.unregisterCallback(callCallback) }
        }
        _activeCall.value = null
        mainHandler.removeCallbacksAndMessages(null)
        routeRequestInFlight.set(false)
        muteRequestInFlight.set(false)
        if (serviceRef?.get() === this) {
            serviceRef = null
            availableEndpoints = emptyList()
            CallStateRepository.setServiceConnected(false)
        }
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        serviceRef = WeakReference(this)
        CallStateRepository.setServiceConnected(true)

        val previous = _activeCall.value
        if (previous !== call) {
            previous?.let { runCatching { it.unregisterCallback(callCallback) } }
            _activeCall.value = call
            runCatching { call.registerCallback(callCallback) }
        }
        CallStateRepository.updateFromCall(call)

        val snapshot = CallStateRepository.callState.value
        if (snapshot.isRingingIncoming) {
            CallNotificationHelper.showIncomingCallNotification(
                context = this,
                callerName = snapshot.callerDisplayName,
                phoneNumber = snapshot.phoneNumber
            )
            val uiIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(CallNotificationHelper.EXTRA_OPEN_INCOMING_CALL, true)
            }
            runCatching { startActivity(uiIntent) }
        } else if (snapshot.isInProgress) {
            val uiIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            runCatching { startActivity(uiIntent) }
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        runCatching { call.unregisterCallback(callCallback) }
        CallNotificationHelper.cancelIncomingCallNotification(this)
        routeRequestInFlight.set(false)
        muteRequestInFlight.set(false)
        if (_activeCall.value === call) {
            val cause = runCatching { call.details?.disconnectCause }.getOrNull()
            CallStateRepository.markDisconnected(
                code = cause?.code ?: DisconnectCause.LOCAL,
                reason = cause?.label?.toString().orEmpty()
                    .ifBlank { cause?.description?.toString().orEmpty() }
            )
            _activeCall.value = null
        }
    }

    override fun onCallEndpointChanged(callEndpoint: CallEndpoint) {
        super.onCallEndpointChanged(callEndpoint)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            routeRequestInFlight.set(false)
            val route = mapEndpointType(callEndpoint.endpointType)
            CallStateRepository.updateAudioSnapshot(
                route = route,
                endpointName = callEndpoint.endpointName.toString()
            )
        }
    }

    override fun onAvailableCallEndpointsChanged(availableEndpoints: List<CallEndpoint>) {
        super.onAvailableCallEndpointsChanged(availableEndpoints)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Companion.availableEndpoints = availableEndpoints
            val supported = availableEndpoints.mapNotNull { mapEndpointType(it.endpointType) }.toSet()
            CallStateRepository.updateAudioSnapshot(supportedRoutes = supported)
        }
    }

    override fun onMuteStateChanged(isMuted: Boolean) {
        super.onMuteStateChanged(isMuted)
        muteRequestInFlight.set(false)
        CallStateRepository.updateAudioSnapshot(isMuted = isMuted)
    }

    @Deprecated("Deprecated in Android API 34+, kept for broad compatibility across API 24-33")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            routeRequestInFlight.set(false)
            muteRequestInFlight.set(false)
            CallStateRepository.updateAudioState(audioState)
        }
    }

    private fun handleStateSideEffects(state: Int) {
        when (state) {
            Call.STATE_ACTIVE, Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> {
                CallNotificationHelper.cancelIncomingCallNotification(this)
            }
            Call.STATE_RINGING -> {
                val snapshot = CallStateRepository.callState.value
                CallNotificationHelper.showIncomingCallNotification(
                    context = this,
                    callerName = snapshot.callerDisplayName,
                    phoneNumber = snapshot.phoneNumber
                )
            }
        }
    }

    private fun scheduleRouteTimeout() {
        mainHandler.removeCallbacks(routeTimeoutRunnable)
        mainHandler.postDelayed(routeTimeoutRunnable, 2_500L)
    }

    private fun scheduleMuteTimeout() {
        mainHandler.removeCallbacks(muteTimeoutRunnable)
        mainHandler.postDelayed(muteTimeoutRunnable, 1_500L)
    }

    private val routeTimeoutRunnable = Runnable {
        if (routeRequestInFlight.compareAndSet(true, false)) {
            CallStateRepository.setAudioRoutePending(false)
        }
    }

    private val muteTimeoutRunnable = Runnable {
        if (muteRequestInFlight.compareAndSet(true, false)) {
            CallStateRepository.setMutePending(false)
        }
    }

    companion object {
        private val _activeCall = MutableStateFlow<Call?>(null)
        val activeCall: StateFlow<Call?> = _activeCall.asStateFlow()

        @Volatile
        private var serviceRef: WeakReference<GlassInCallService>? = null

        @Volatile
        private var availableEndpoints: List<Any> = emptyList()

        private val routeRequestInFlight = AtomicBoolean(false)
        private val muteRequestInFlight = AtomicBoolean(false)

        fun hasLiveCall(): Boolean = _activeCall.value != null

        fun isServiceConnected(): Boolean = serviceRef?.get() != null

        fun answerCurrent() {
            val call = _activeCall.value ?: return
            runCatching {
                call.answer(VideoProfile.STATE_AUDIO_ONLY)
            }
        }

        fun rejectCurrent() {
            val call = _activeCall.value ?: return
            runCatching {
                call.reject(false, null)
            }
        }

        fun disconnectCurrent() {
            val call = _activeCall.value ?: return
            runCatching {
                call.disconnect()
            }
        }

        fun toggleHoldCurrent(hold: Boolean) {
            val call = _activeCall.value ?: return
            runCatching {
                if (hold) call.hold() else call.unhold()
            }
        }

        /**
         * Requests real Telecom microphone mute. Never fakes local state: UI updates
         * only when Telecom confirms via onMuteStateChanged / onCallAudioStateChanged.
         */
        fun setMicrophoneMuted(muted: Boolean, onResult: ((Boolean) -> Unit)? = null): Boolean {
            val service = serviceRef?.get() ?: run {
                CallStateRepository.setMutePending(false, "InCallService unavailable")
                onResult?.invoke(false)
                return false
            }
            if (!hasLiveCall()) {
                onResult?.invoke(false)
                return false
            }
            if (!muteRequestInFlight.compareAndSet(false, true)) {
                return false
            }
            CallStateRepository.setMutePending(true)
            service.scheduleMuteTimeout()
            return runCatching {
                service.setMuted(muted)
                // Some OEMs don't re-emit if mute already equals requested value
                service.mainHandler.postDelayed({
                    if (muteRequestInFlight.compareAndSet(true, false)) {
                        CallStateRepository.setMutePending(false)
                    }
                }, 800L)
                onResult?.invoke(true)
                true
            }.getOrElse { err ->
                muteRequestInFlight.set(false)
                CallStateRepository.setMutePending(false, err.message.orEmpty())
                onResult?.invoke(false)
                false
            }
        }

        /**
         * Toggles Speakerphone cleanly using official Telecom endpoints, respecting
         * Bluetooth and wired headsets when turning Speaker OFF.
         */
        fun toggleSpeaker(onResult: ((Boolean) -> Unit)? = null): Boolean {
            val snapshot = CallStateRepository.callState.value
            val target = CallStateRepository.computeSpeakerToggleTarget(
                currentRoute = snapshot.audioRoute,
                supportedRoutes = snapshot.supportedAudioRoutes
            ) ?: run {
                onResult?.invoke(false)
                return false
            }
            return setAudioRoute(target, onResult)
        }

        /**
         * Routes active call audio exclusively through official Android Telecom APIs:
         * requestCallEndpointChange (API 34+) or setAudioRoute (API 24-33).
         */
        fun setAudioRoute(route: AudioRouteOption, onResult: ((Boolean) -> Unit)? = null): Boolean {
            val service = serviceRef?.get() ?: run {
                CallStateRepository.setAudioRoutePending(false, "InCallService unavailable")
                onResult?.invoke(false)
                return false
            }
            if (!hasLiveCall()) {
                onResult?.invoke(false)
                return false
            }
            if (!routeRequestInFlight.compareAndSet(false, true)) {
                return false
            }
            CallStateRepository.setAudioRoutePending(true)
            service.scheduleRouteTimeout()

            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                requestCallEndpointApi34(service, route, onResult)
            } else {
                requestLegacyAudioRoute(service, route, onResult)
            }
        }

        @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        private fun requestCallEndpointApi34(
            service: GlassInCallService,
            route: AudioRouteOption,
            onResult: ((Boolean) -> Unit)?
        ): Boolean {
            val targetType = when (route) {
                AudioRouteOption.SPEAKER -> CallEndpoint.TYPE_SPEAKER
                AudioRouteOption.BLUETOOTH -> CallEndpoint.TYPE_BLUETOOTH
                AudioRouteOption.WIRED_HEADSET -> CallEndpoint.TYPE_WIRED_HEADSET
                AudioRouteOption.EARPIECE -> CallEndpoint.TYPE_EARPIECE
            }
            val endpoints = availableEndpoints.filterIsInstance<CallEndpoint>()
            val target = endpoints.firstOrNull { it.endpointType == targetType }
                ?: run {
                    // Fallback to legacy route call only if endpoint list hasn't been populated yet
                    if (endpoints.isEmpty()) {
                        return requestLegacyAudioRoute(service, route, onResult)
                    }
                    routeRequestInFlight.set(false)
                    CallStateRepository.setAudioRoutePending(false, "Audio endpoint unavailable")
                    onResult?.invoke(false)
                    return false
                }

            val executor = ContextCompat.getMainExecutor(service)
            return runCatching {
                service.requestCallEndpointChange(
                    target,
                    executor,
                    object : OutcomeReceiver<Void?, CallEndpointException> {
                        override fun onResult(result: Void?) {
                            routeRequestInFlight.set(false)
                            CallStateRepository.updateAudioSnapshot(
                                route = route,
                                endpointName = target.endpointName.toString()
                            )
                            onResult?.invoke(true)
                        }

                        override fun onError(error: CallEndpointException) {
                            routeRequestInFlight.set(false)
                            CallStateRepository.setAudioRoutePending(
                                pending = false,
                                error = error.message ?: "Route change failed"
                            )
                            onResult?.invoke(false)
                        }
                    }
                )
                true
            }.getOrElse { err ->
                routeRequestInFlight.set(false)
                CallStateRepository.setAudioRoutePending(false, err.message.orEmpty())
                onResult?.invoke(false)
                false
            }
        }

        @Suppress("DEPRECATION")
        private fun requestLegacyAudioRoute(
            service: GlassInCallService,
            route: AudioRouteOption,
            onResult: ((Boolean) -> Unit)?
        ): Boolean {
            val telecomRoute = when (route) {
                AudioRouteOption.SPEAKER -> CallAudioState.ROUTE_SPEAKER
                AudioRouteOption.BLUETOOTH -> CallAudioState.ROUTE_BLUETOOTH
                AudioRouteOption.WIRED_HEADSET -> CallAudioState.ROUTE_WIRED_HEADSET
                AudioRouteOption.EARPIECE -> CallAudioState.ROUTE_EARPIECE
            }
            return runCatching {
                service.setAudioRoute(telecomRoute)
                onResult?.invoke(true)
                true
            }.getOrElse { err ->
                routeRequestInFlight.set(false)
                CallStateRepository.setAudioRoutePending(false, err.message.orEmpty())
                onResult?.invoke(false)
                false
            }
        }

        @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        private fun mapEndpointType(type: Int): AudioRouteOption? {
            return when (type) {
                CallEndpoint.TYPE_SPEAKER -> AudioRouteOption.SPEAKER
                CallEndpoint.TYPE_BLUETOOTH -> AudioRouteOption.BLUETOOTH
                CallEndpoint.TYPE_WIRED_HEADSET -> AudioRouteOption.WIRED_HEADSET
                CallEndpoint.TYPE_EARPIECE -> AudioRouteOption.EARPIECE
                else -> null
            }
        }

        fun playDtmf(digit: Char): Boolean {
            val call = _activeCall.value ?: return false
            return runCatching {
                call.playDtmfTone(digit)
                true
            }.getOrDefault(false)
        }

        fun stopDtmf() {
            val call = _activeCall.value ?: return
            runCatching {
                call.stopDtmfTone()
            }
        }
    }
}

