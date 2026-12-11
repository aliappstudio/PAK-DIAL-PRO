package com.example.ui

import android.Manifest
import android.app.Application
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ContactItem
import com.example.data.DeviceContactsReader
import com.example.data.DialerRepository
import com.example.data.local.CallDirection
import com.example.data.local.CallLogEntity
import com.example.data.local.PakDialDatabase
import com.example.domain.DetectedOperator
import com.example.domain.PakCarrier
import com.example.domain.PakOperatorDetector
import com.example.telecom.CallManager
import com.example.telecom.RealCallUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DialerTab {
    KEYPAD,
    RECENTS,
    CONTACTS,
    USSD_HELP
}

enum class CallLogFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    INCOMING("Incoming"),
    OUTGOING("Outgoing")
}

data class UssdModalState(
    val code: String,
    val carrierLabel: String,
    val isLoading: Boolean = true,
    val message: String = ""
)

sealed class DialerEvent {
    data class LaunchTelDial(val uri: Uri) : DialerEvent()
    data class LaunchDirectCall(val uri: Uri) : DialerEvent()
    data object RequestCallPhonePermission : DialerEvent()
    data object RequestDefaultDialerRole : DialerEvent()
    data class LaunchSms(val phoneNumber: String) : DialerEvent()
    data class LaunchSaveSystemContact(val phoneNumber: String) : DialerEvent()
    data class ShowMessage(val message: String) : DialerEvent()
}

data class DialerUiState(
    val selectedTab: DialerTab = DialerTab.KEYPAD,
    val dialedDigits: String = "",
    val formattedDisplay: String = "",
    val usePlus92Format: Boolean = false,
    val dtmfSoundEnabled: Boolean = true,
    val detectedOperator: DetectedOperator? = null,
    val t9Matches: List<ContactItem> = emptyList(),
    val callLogs: List<CallLogEntity> = emptyList(),
    val callLogFilter: CallLogFilter = CallLogFilter.ALL,
    val contacts: List<ContactItem> = emptyList(),
    val contactSearchQuery: String = "",
    val hasContactsPermission: Boolean = false,
    val isDefaultDialer: Boolean = false,
    val selectedUssdCarrier: PakCarrier? = null,
    val customUssdInput: String = "",
    val activeCall: RealCallUiState? = null,
    val activeCallContactName: String? = null,
    val ussdModal: UssdModalState? = null
)

class DialerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DialerRepository
    private val telecomManager: TelecomManager? =
        application.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager

    private var toneGenerator: ToneGenerator? = null
    private var pendingCallNumber: String? = null

    init {
        val db = PakDialDatabase.getInstance(application)
        val contactsReader = DeviceContactsReader(application)
        repository = DialerRepository(db.dialerDao(), contactsReader)

        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_DTMF, 60)
        } catch (_: Throwable) {
            toneGenerator = null
        }

        if (repository.hasDeviceContactsPermission()) {
            viewModelScope.launch { repository.refreshDeviceContacts() }
        }
    }

    private val selectedTab = MutableStateFlow(DialerTab.KEYPAD)
    private val dialedDigits = MutableStateFlow("")
    private val usePlus92Format = MutableStateFlow(false)
    private val dtmfSoundEnabled = MutableStateFlow(true)
    private val callLogFilter = MutableStateFlow(CallLogFilter.ALL)
    private val contactSearchQuery = MutableStateFlow("")
    private val hasContactsPermission = MutableStateFlow(repository.hasDeviceContactsPermission())
    private val isDefaultDialer = MutableStateFlow(checkIsDefaultDialer())
    private val selectedUssdCarrier = MutableStateFlow<PakCarrier?>(null)
    private val customUssdInput = MutableStateFlow("")
    private val ussdModal = MutableStateFlow<UssdModalState?>(null)

    private val _events = MutableSharedFlow<DialerEvent>()
    val events: SharedFlow<DialerEvent> = _events.asSharedFlow()

    private val keypadStateFlow = combine(
        selectedTab,
        dialedDigits,
        usePlus92Format,
        dtmfSoundEnabled,
        isDefaultDialer
    ) { tab, digits, plus92, sound, defaultDialer ->
        KeypadBundle(tab, digits, plus92, sound, defaultDialer)
    }

    private val filterStateFlow = combine(
        callLogFilter,
        contactSearchQuery,
        hasContactsPermission,
        selectedUssdCarrier,
        customUssdInput
    ) { logFilter, search, hasPerm, ussdCarrier, customUssd ->
        FilterBundle(logFilter, search, hasPerm, ussdCarrier, customUssd)
    }

    private val callOverlayStateFlow = combine(CallManager.activeCall, ussdModal) { call, ussd ->
        call to ussd
    }

    val uiState: StateFlow<DialerUiState> = combine(
        keypadStateFlow,
        filterStateFlow,
        repository.callLogsFlow,
        repository.mergedContactsFlow,
        callOverlayStateFlow
    ) { keypad, filters, logs, allContacts, overlay ->
        val filteredLogs = when (filters.logFilter) {
            CallLogFilter.ALL -> logs
            CallLogFilter.MISSED -> logs.filter { it.callDirection == CallDirection.MISSED }
            CallLogFilter.INCOMING -> logs.filter { it.callDirection == CallDirection.INCOMING }
            CallLogFilter.OUTGOING -> logs.filter { it.callDirection == CallDirection.OUTGOING }
        }

        val query = filters.search.trim()
        val filteredContacts = if (query.isEmpty()) {
            allContacts
        } else {
            allContacts.filter { c ->
                c.name.contains(query, ignoreCase = true) ||
                    c.phoneNumber.contains(query, ignoreCase = true) ||
                    PakOperatorDetector.normalizeToLocal(c.phoneNumber).contains(query) ||
                    (c.detectedOperator?.title?.contains(query, ignoreCase = true) == true)
            }
        }

        val t9Suggestions = if (keypad.digits.isEmpty()) {
            emptyList()
        } else {
            allContacts.filter { c ->
                PakOperatorDetector.matchesT9(keypad.digits, c.name, c.phoneNumber)
            }.take(6)
        }

        val realCall = overlay.first
        val resolvedCallName = realCall?.let { call ->
            allContacts.firstOrNull {
                PakOperatorDetector.normalizeToLocal(it.phoneNumber) ==
                    PakOperatorDetector.normalizeToLocal(call.phoneNumber)
            }?.name
        }

        DialerUiState(
            selectedTab = keypad.tab,
            dialedDigits = keypad.digits,
            formattedDisplay = PakOperatorDetector.formatForDisplay(keypad.digits),
            usePlus92Format = keypad.plus92,
            dtmfSoundEnabled = keypad.sound,
            detectedOperator = PakOperatorDetector.detect(keypad.digits),
            t9Matches = t9Suggestions,
            callLogs = filteredLogs,
            callLogFilter = filters.logFilter,
            contacts = filteredContacts,
            contactSearchQuery = filters.search,
            hasContactsPermission = filters.hasPerm,
            isDefaultDialer = keypad.isDefaultDialer,
            selectedUssdCarrier = filters.ussdCarrier,
            customUssdInput = filters.customUssd,
            activeCall = realCall,
            activeCallContactName = resolvedCallName,
            ussdModal = overlay.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DialerUiState(
            hasContactsPermission = repository.hasDeviceContactsPermission(),
            isDefaultDialer = checkIsDefaultDialer()
        )
    )

    fun refreshDefaultDialerStatus() {
        isDefaultDialer.value = checkIsDefaultDialer()
    }

    fun requestDefaultDialerRole() {
        viewModelScope.launch {
            _events.emit(DialerEvent.RequestDefaultDialerRole)
        }
    }

    fun selectTab(tab: DialerTab) {
        selectedTab.value = tab
    }

    fun onKeyPress(symbol: String) {
        if (dtmfSoundEnabled.value) {
            playDtmfTone(symbol)
        }
        val current = dialedDigits.value
        if (current.length >= 24) return
        dialedDigits.value = current + symbol
    }

    fun onZeroLongPress() {
        if (dtmfSoundEnabled.value) {
            playDtmfTone("0")
        }
        val current = dialedDigits.value
        if (current.isEmpty()) {
            dialedDigits.value = "+"
            usePlus92Format.value = true
        } else if (!current.contains("+")) {
            dialedDigits.value = "+$current"
            usePlus92Format.value = true
        }
    }

    fun onBackspace() {
        val current = dialedDigits.value
        if (current.isNotEmpty()) {
            dialedDigits.value = current.dropLast(1)
        }
    }

    fun onClearDigits() {
        dialedDigits.value = ""
    }

    fun setDialedNumber(number: String) {
        dialedDigits.value = PakOperatorDetector.stripFormatting(number)
        usePlus92Format.value = PakOperatorDetector.isPlus92Formatted(number)
    }

    fun togglePlus92Formatting() {
        val next = !usePlus92Format.value
        usePlus92Format.value = next
        val current = dialedDigits.value
        if (current.isNotEmpty()) {
            dialedDigits.value = PakOperatorDetector.convertPlus92Preference(current, next)
        } else if (next) {
            dialedDigits.value = "+92"
        }
    }

    fun toggleDtmfSound() {
        dtmfSoundEnabled.value = !dtmfSoundEnabled.value
    }

    fun dialCurrentNumber() {
        val raw = dialedDigits.value.trim()
        if (raw.isEmpty()) {
            viewModelScope.launch {
                _events.emit(DialerEvent.ShowMessage("Enter a number or USSD code to call"))
            }
            return
        }
        dialNumber(raw)
    }

    fun dialNumber(rawNumber: String, explicitName: String? = null) {
        val cleaned = PakOperatorDetector.stripFormatting(rawNumber)
        if (cleaned.isEmpty()) return

        val matchedName = explicitName ?: uiState.value.contacts.firstOrNull {
            PakOperatorDetector.normalizeToLocal(it.phoneNumber) ==
                PakOperatorDetector.normalizeToLocal(cleaned)
        }?.name

        val detected = PakOperatorDetector.detect(cleaned)

        viewModelScope.launch {
            repository.logCall(
                phoneNumber = cleaned,
                contactName = matchedName,
                direction = CallDirection.OUTGOING
            )
        }

        if (cleaned.startsWith("*") || cleaned.contains("#")) {
            executeRealUssd(cleaned, detected)
            return
        }

        placeRealPhoneCall(cleaned)
    }

    private fun placeRealPhoneCall(cleanedNumber: String) {
        val app = getApplication<Application>()
        val hasCallPermission = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCallPermission) {
            pendingCallNumber = cleanedNumber
            viewModelScope.launch {
                _events.emit(DialerEvent.RequestCallPhonePermission)
            }
            return
        }

        executeVerifiedRealCall(cleanedNumber)
    }

    private fun executeVerifiedRealCall(cleanedNumber: String) {
        val telUri = PakOperatorDetector.buildTelUri(cleanedNumber)
        val defaultDialer = checkIsDefaultDialer()
        isDefaultDialer.value = defaultDialer
        val isEmergency = PakOperatorDetector.detect(cleanedNumber)?.carrier == PakCarrier.EMERGENCY

        if (defaultDialer && telecomManager != null) {
            try {
                telecomManager.placeCall(telUri, Bundle())
                return
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
        }

        viewModelScope.launch {
            if (isEmergency && !defaultDialer) {
                _events.emit(DialerEvent.LaunchTelDial(telUri))
            } else {
                _events.emit(DialerEvent.LaunchDirectCall(telUri))
            }
        }
    }

    fun onCallPhonePermissionResult(granted: Boolean) {
        val number = pendingCallNumber ?: return
        pendingCallNumber = null
        if (granted) {
            executeVerifiedRealCall(number)
        } else {
            val telUri = PakOperatorDetector.buildTelUri(number)
            viewModelScope.launch {
                _events.emit(DialerEvent.LaunchTelDial(telUri))
            }
        }
    }

    private fun executeRealUssd(code: String, detected: DetectedOperator?) {
        val app = getApplication<Application>()
        val hasCallPermission = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        val telephonyManager =
            app.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasCallPermission && telephonyManager != null) {
            val carrierLabel = detected?.subtitle ?: "Network Service"
            ussdModal.value = UssdModalState(
                code = code,
                carrierLabel = carrierLabel,
                isLoading = true
            )
            try {
                telephonyManager.sendUssdRequest(
                    code,
                    object : TelephonyManager.UssdResponseCallback() {
                        override fun onReceiveUssdResponse(
                            telephonyManager: TelephonyManager,
                            request: String,
                            response: CharSequence
                        ) {
                            ussdModal.update {
                                it?.copy(isLoading = false, message = response.toString())
                            }
                        }

                        override fun onReceiveUssdResponseFailed(
                            telephonyManager: TelephonyManager,
                            request: String,
                            failureCode: Int
                        ) {
                            ussdModal.update {
                                it?.copy(
                                    isLoading = false,
                                    message = "Carrier SIM unavailable or returned code $failureCode. Tap Dial via SIM to execute $code directly."
                                )
                            }
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
                return
            } catch (_: Throwable) {
                ussdModal.value = null
            }
        }

        // Direct carrier call/dial fallback with %23 encoding
        val telUri = PakOperatorDetector.buildTelUri(code)
        viewModelScope.launch {
            if (hasCallPermission) {
                _events.emit(DialerEvent.LaunchDirectCall(telUri))
            } else {
                _events.emit(DialerEvent.LaunchTelDial(telUri))
            }
        }
    }

    fun dismissUssdModal() {
        ussdModal.value = null
    }

    fun dialUssdViaSim() {
        val code = ussdModal.value?.code ?: return
        ussdModal.value = null
        val telUri = PakOperatorDetector.buildTelUri(code)
        val hasCallPermission = ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        viewModelScope.launch {
            if (hasCallPermission) {
                _events.emit(DialerEvent.LaunchDirectCall(telUri))
            } else {
                _events.emit(DialerEvent.LaunchTelDial(telUri))
            }
        }
    }

    // Real android.telecom.Call controls delegated to CallManager
    fun answerIncomingCall() = CallManager.answer()
    fun rejectIncomingCall() = CallManager.reject()
    fun toggleInCallMute() = CallManager.toggleMute()
    fun toggleInCallSpeaker() = CallManager.toggleSpeaker()
    fun toggleInCallHold() = CallManager.toggleHold()
    fun toggleInCallKeypad() = CallManager.toggleKeypad()
    fun pressInCallDtmf(digit: String) = CallManager.pressDtmf(digit)
    fun endActiveCall() = CallManager.disconnect()

    fun sendSms(phoneNumber: String) {
        val cleaned = PakOperatorDetector.stripFormatting(phoneNumber)
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            _events.emit(DialerEvent.LaunchSms(cleaned))
        }
    }

    fun openSystemSaveContact() {
        val cleaned = PakOperatorDetector.stripFormatting(dialedDigits.value)
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            _events.emit(DialerEvent.LaunchSaveSystemContact(cleaned))
        }
    }

    fun setCallLogFilter(filter: CallLogFilter) {
        callLogFilter.value = filter
    }

    fun deleteCallLog(id: Long) {
        viewModelScope.launch {
            repository.deleteCallLog(id)
        }
    }

    fun clearAllCallLogs() {
        viewModelScope.launch {
            repository.clearAllCallLogs()
            _events.emit(DialerEvent.ShowMessage("Call history cleared"))
        }
    }

    fun updateContactSearch(query: String) {
        contactSearchQuery.value = query
    }

    fun onContactsPermissionResult(granted: Boolean) {
        hasContactsPermission.value = granted
        if (granted) {
            viewModelScope.launch {
                repository.refreshDeviceContacts()
                _events.emit(DialerEvent.ShowMessage("Device contacts synced"))
            }
        } else {
            viewModelScope.launch {
                _events.emit(DialerEvent.ShowMessage("Contacts permission denied. You can still add contacts directly in PakDial Pro."))
            }
        }
    }

    fun addLocalContact(name: String, phoneNumber: String) {
        viewModelScope.launch {
            repository.addContact(name = name, phoneNumber = phoneNumber)
            _events.emit(DialerEvent.ShowMessage("Contact saved"))
        }
    }

    fun toggleFavorite(contact: ContactItem) {
        viewModelScope.launch {
            repository.toggleFavorite(contact)
        }
    }

    fun deleteLocalContact(localDbId: Long) {
        viewModelScope.launch {
            repository.deleteSavedContact(localDbId)
            _events.emit(DialerEvent.ShowMessage("Contact removed"))
        }
    }

    fun selectUssdCarrier(carrier: PakCarrier?) {
        selectedUssdCarrier.value = carrier
    }

    fun updateCustomUssdInput(input: String) {
        customUssdInput.value = input
    }

    fun dialCustomUssd() {
        val code = PakOperatorDetector.stripFormatting(customUssdInput.value)
        if (code.isEmpty()) {
            viewModelScope.launch {
                _events.emit(DialerEvent.ShowMessage("Enter a USSD code such as *101#"))
            }
            return
        }
        dialNumber(code, explicitName = "Custom USSD")
    }

    private fun checkIsDefaultDialer(): Boolean {
        val app = getApplication<Application>()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = app.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            telecomManager?.defaultDialerPackage == app.packageName
        }
    }

    private fun playDtmfTone(symbol: String) {
        val tone = when (symbol) {
            "0" -> ToneGenerator.TONE_DTMF_0
            "1" -> ToneGenerator.TONE_DTMF_1
            "2" -> ToneGenerator.TONE_DTMF_2
            "3" -> ToneGenerator.TONE_DTMF_3
            "4" -> ToneGenerator.TONE_DTMF_4
            "5" -> ToneGenerator.TONE_DTMF_5
            "6" -> ToneGenerator.TONE_DTMF_6
            "7" -> ToneGenerator.TONE_DTMF_7
            "8" -> ToneGenerator.TONE_DTMF_8
            "9" -> ToneGenerator.TONE_DTMF_9
            "*" -> ToneGenerator.TONE_DTMF_S
            "#" -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        try {
            toneGenerator?.startTone(tone, 90)
        } catch (_: Throwable) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
        }
        toneGenerator = null
    }

    private data class KeypadBundle(
        val tab: DialerTab,
        val digits: String,
        val plus92: Boolean,
        val sound: Boolean,
        val isDefaultDialer: Boolean
    )

    private data class FilterBundle(
        val logFilter: CallLogFilter,
        val search: String,
        val hasPerm: Boolean,
        val ussdCarrier: PakCarrier?,
        val customUssd: String
    )
}
