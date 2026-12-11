package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ContactItem
import com.example.data.DeviceContactsReader
import com.example.data.DialerRepository
import com.example.data.ThemePreferences
import com.example.data.local.CallDirection
import com.example.data.local.CallLogEntity
import com.example.data.local.PakDialDatabase
import com.example.domain.DetectedOperator
import com.example.domain.PakCarrier
import com.example.domain.PakOperatorDetector
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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

sealed class DialerEvent {
    data class LaunchTelDial(val uri: Uri) : DialerEvent()
    data class LaunchSms(val phoneNumber: String) : DialerEvent()
    data class LaunchSaveSystemContact(val phoneNumber: String) : DialerEvent()
    data class ShowMessage(val message: String) : DialerEvent()
}

data class DialerUiState(
    val isDarkTheme: Boolean = false,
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
    val selectedUssdCarrier: PakCarrier? = null,
    val customUssdInput: String = ""
)

class DialerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DialerRepository
    private val themePreferences = ThemePreferences(application)
    private var toneGenerator: ToneGenerator? = null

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
    private val selectedUssdCarrier = MutableStateFlow<PakCarrier?>(null)
    private val customUssdInput = MutableStateFlow("")

    private val _events = MutableSharedFlow<DialerEvent>()
    val events: SharedFlow<DialerEvent> = _events.asSharedFlow()

    private val keypadStateFlow = combine(
        selectedTab,
        dialedDigits,
        usePlus92Format,
        dtmfSoundEnabled,
        themePreferences.isDarkModeFlow
    ) { tab, digits, plus92, sound, isDark ->
        KeypadBundle(tab, digits, plus92, sound, isDark)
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

    val uiState: StateFlow<DialerUiState> = combine(
        keypadStateFlow,
        filterStateFlow,
        repository.callLogsFlow,
        repository.mergedContactsFlow
    ) { keypad, filters, logs, allContacts ->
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

        DialerUiState(
            isDarkTheme = keypad.isDark,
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
            selectedUssdCarrier = filters.ussdCarrier,
            customUssdInput = filters.customUssd
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DialerUiState(
            hasContactsPermission = repository.hasDeviceContactsPermission()
        )
    )

    fun toggleTheme() {
        val next = !uiState.value.isDarkTheme
        viewModelScope.launch {
            themePreferences.setDarkMode(next)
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

        viewModelScope.launch {
            repository.logCall(
                phoneNumber = cleaned,
                contactName = matchedName,
                direction = CallDirection.OUTGOING
            )
            val telUri = PakOperatorDetector.buildTelUri(cleaned)
            _events.emit(DialerEvent.LaunchTelDial(telUri))
        }
    }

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
        val isDark: Boolean
    )

    private data class FilterBundle(
        val logFilter: CallLogFilter,
        val search: String,
        val hasPerm: Boolean,
        val ussdCarrier: PakCarrier?,
        val customUssd: String
    )
}
