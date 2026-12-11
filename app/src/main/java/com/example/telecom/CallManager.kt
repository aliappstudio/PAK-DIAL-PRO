package com.example.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import com.example.domain.DetectedOperator
import com.example.domain.PakOperatorDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RealCallPhase {
    DIALING,
    RINGING_INCOMING,
    RINGING_OUTGOING,
    CONNECTING,
    ACTIVE,
    HOLDING,
    DISCONNECTED
}

data class RealCallUiState(
    val phoneNumber: String,
    val callerName: String?,
    val detectedOperator: DetectedOperator?,
    val phase: RealCallPhase,
    val elapsedSeconds: Int = 0,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isKeypadExpanded: Boolean = false,
    val dtmfHistory: String = ""
)

object CallManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var inCallService: InCallService? = null
    private var activeTelecomCall: Call? = null
    private var durationJob: Job? = null

    private val _activeCall = MutableStateFlow<RealCallUiState?>(null)
    val activeCall: StateFlow<RealCallUiState?> = _activeCall.asStateFlow()

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            syncFromTelecomCall(call, state)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            syncFromTelecomCall(call, readCallState(call))
        }
    }

    fun attachService(service: InCallService) {
        inCallService = service
    }

    fun detachService(service: InCallService) {
        if (inCallService === service) {
            inCallService = null
        }
    }

    fun onCallAdded(call: Call) {
        activeTelecomCall?.unregisterCallback(callCallback)
        activeTelecomCall = call
        call.registerCallback(callCallback)
        syncFromTelecomCall(call, readCallState(call))
    }

    fun onCallRemoved(call: Call) {
        if (activeTelecomCall === call) {
            call.unregisterCallback(callCallback)
            activeTelecomCall = null
            durationJob?.cancel()
            durationJob = null
            _activeCall.value = null
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState?) {
        audioState ?: return
        val isSpeaker = (audioState.route and CallAudioState.ROUTE_SPEAKER) != 0
        _activeCall.update { current ->
            current?.copy(
                isMuted = audioState.isMuted,
                isSpeakerOn = isSpeaker
            )
        }
    }

    fun answer() {
        activeTelecomCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun reject() {
        activeTelecomCall?.reject(false, null)
    }

    fun disconnect() {
        activeTelecomCall?.disconnect()
    }

    fun toggleHold() {
        val call = activeTelecomCall ?: return
        val currentState = readCallState(call)
        if (currentState == Call.STATE_HOLDING) {
            call.unhold()
        } else if (currentState == Call.STATE_ACTIVE) {
            call.hold()
        }
    }

    fun toggleMute() {
        val service = inCallService ?: return
        val nextMute = !(_activeCall.value?.isMuted ?: false)
        service.setMuted(nextMute)
        _activeCall.update { it?.copy(isMuted = nextMute) }
    }

    @Suppress("DEPRECATION")
    fun toggleSpeaker() {
        val service = inCallService ?: return
        val nextSpeaker = !(_activeCall.value?.isSpeakerOn ?: false)
        val route = if (nextSpeaker) {
            CallAudioState.ROUTE_SPEAKER
        } else {
            CallAudioState.ROUTE_WIRED_OR_EARPIECE
        }
        service.setAudioRoute(route)
        _activeCall.update { it?.copy(isSpeakerOn = nextSpeaker) }
    }

    fun toggleKeypad() {
        _activeCall.update { it?.copy(isKeypadExpanded = !(it.isKeypadExpanded)) }
    }

    fun pressDtmf(digit: String) {
        val ch = digit.firstOrNull() ?: return
        val call = activeTelecomCall ?: return
        call.playDtmfTone(ch)
        scope.launch {
            delay(180)
            try {
                call.stopDtmfTone()
            } catch (_: Throwable) {
            }
        }
        _activeCall.update { it?.copy(dtmfHistory = (it.dtmfHistory + ch).takeLast(18)) }
    }

    private fun syncFromTelecomCall(call: Call, state: Int) {
        val number = call.details?.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() } ?: "Unknown"
        val displayName = call.details?.callerDisplayName?.takeIf { it.isNotBlank() }
        val detected = PakOperatorDetector.detect(number)

        val phase = when (state) {
            Call.STATE_RINGING -> RealCallPhase.RINGING_INCOMING
            Call.STATE_DIALING, Call.STATE_NEW -> RealCallPhase.DIALING
            Call.STATE_CONNECTING, Call.STATE_SELECT_PHONE_ACCOUNT -> RealCallPhase.CONNECTING
            Call.STATE_ACTIVE -> RealCallPhase.ACTIVE
            Call.STATE_HOLDING -> RealCallPhase.HOLDING
            Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED -> RealCallPhase.DISCONNECTED
            else -> RealCallPhase.RINGING_OUTGOING
        }

        val audio = inCallService?.callAudioState
        val isMuted = audio?.isMuted ?: (_activeCall.value?.isMuted ?: false)
        val isSpeaker = audio?.let { (it.route and CallAudioState.ROUTE_SPEAKER) != 0 }
            ?: (_activeCall.value?.isSpeakerOn ?: false)

        if (phase == RealCallPhase.ACTIVE) {
            startRealDurationTicker(call)
        } else if (phase == RealCallPhase.DISCONNECTED) {
            durationJob?.cancel()
            durationJob = null
        }

        val connectMillis = call.details?.connectTimeMillis ?: 0L
        val initialSeconds = if (phase == RealCallPhase.ACTIVE && connectMillis > 0L) {
            ((System.currentTimeMillis() - connectMillis) / 1000L).toInt().coerceAtLeast(0)
        } else {
            _activeCall.value?.elapsedSeconds ?: 0
        }

        _activeCall.value = RealCallUiState(
            phoneNumber = number,
            callerName = displayName,
            detectedOperator = detected,
            phase = phase,
            elapsedSeconds = initialSeconds,
            isMuted = isMuted,
            isSpeakerOn = isSpeaker,
            isKeypadExpanded = _activeCall.value?.isKeypadExpanded ?: false,
            dtmfHistory = _activeCall.value?.dtmfHistory ?: ""
        )
    }

    private fun startRealDurationTicker(call: Call) {
        if (durationJob?.isActive == true) return
        durationJob = scope.launch {
            while (true) {
                val connectMillis = call.details?.connectTimeMillis ?: 0L
                val secs = if (connectMillis > 0L) {
                    ((System.currentTimeMillis() - connectMillis) / 1000L).toInt().coerceAtLeast(0)
                } else {
                    (_activeCall.value?.elapsedSeconds ?: 0) + 1
                }
                _activeCall.update { current ->
                    current?.copy(elapsedSeconds = secs)
                }
                delay(1000)
            }
        }
    }

    private fun readCallState(call: Call): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details?.state ?: Call.STATE_NEW
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
    }
}
