package com.example.feature

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.audio.SoundEffectsManager
import com.example.core.audio.SoundEvent
import com.example.core.audio.SoundSettings
import com.example.core.audio.SoundTheme
import com.example.core.design.AppearanceMode
import com.example.core.glass.GlassDefaults
import com.example.core.glass.GlassOptics
import com.example.core.glass.GlassPreset
import com.example.core.glass.RenderQuality
import com.example.core.glass.RimGlow
import com.example.core.ui.LayoutMode
import com.example.core.ui.MainTab
import com.example.core.ui.TouchEffectSettings
import com.example.data.calls.CallLogRepository
import com.example.data.contacts.ContactsRepository
import com.example.data.model.ActiveCallState
import com.example.data.model.AnnounceCallsMode
import com.example.data.model.AppIconStyle
import com.example.data.model.CallDirection
import com.example.data.model.CustomIconStorage
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactItem
import com.example.data.model.IncomingCallPresentation
import com.example.data.model.ScreenUnknownCallersMode
import com.example.data.preferences.GlassPhonePreferences
import com.example.data.preferences.PreferencesRepository
import com.example.telecom.TelecomHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.example.R
import com.example.core.ui.PendingCallRequest
import com.example.data.preferences.CallConfirmationSettings
import com.example.telecom.CallLaunchResult
import com.example.telecom.CallStateRepository
import com.example.telecom.TelecomCallSnapshot
import java.util.concurrent.atomic.AtomicLong

data class GlassPhoneUiState(
    val prefs: GlassPhonePreferences = GlassPhonePreferences(),
    val selectedTab: MainTab = MainTab.CALLS,
    val selectedFilter: CallFilter = CallFilter.CALLS,
    val isDefaultDialer: Boolean = false,
    val hasCallPhonePermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val hasCallLogPermission: Boolean = false,
    val contacts: List<ContactItem> = emptyList(),
    val callLog: List<CallLogEntry> = emptyList(),
    val isUsingSampleCallLog: Boolean = false,
    val isUsingSampleContacts: Boolean = false,
    val dialedNumber: String = "",
    val searchQuery: String = "",
    val activeCall: ActiveCallState = ActiveCallState(),
    val telecomCall: TelecomCallSnapshot = TelecomCallSnapshot(),
    val pendingCallRequest: PendingCallRequest? = null,
    val isCallScreenVisible: Boolean = false,
    val feedbackMessage: String? = null
)

class GlassPhoneViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val contactsRepo = ContactsRepository(application)
    private val callLogRepo = CallLogRepository(application)
    private val soundManager = SoundEffectsManager(application)

    private val _selectedTab = MutableStateFlow(MainTab.CALLS)
    private val _selectedFilter = MutableStateFlow(CallFilter.CALLS)
    private val _isDefaultDialer = MutableStateFlow(TelecomHelper.isDefaultDialer(application))
    private val _contacts = MutableStateFlow<List<ContactItem>>(emptyList())
    private val _callLog = MutableStateFlow<List<CallLogEntry>>(emptyList())
    private val _useSampleData = MutableStateFlow(false)
    private val _dialedNumber = MutableStateFlow("")
    private val _searchQuery = MutableStateFlow("")
    private val _activeCall = MutableStateFlow(ActiveCallState())
    private val _pendingCallRequest = MutableStateFlow<PendingCallRequest?>(null)
    private val _isCallScreenVisible = MutableStateFlow(false)
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    private val lastCallLaunchAtMs = AtomicLong(0L)

    private var callTimerJob: Job? = null

    val uiState: StateFlow<GlassPhoneUiState> = combine(
        prefsRepo.preferencesFlow,
        _selectedTab,
        _selectedFilter,
        _isDefaultDialer,
        _contacts,
        _callLog,
        _useSampleData,
        _dialedNumber,
        _searchQuery,
        _activeCall,
        CallStateRepository.callState,
        _pendingCallRequest,
        _isCallScreenVisible,
        _feedbackMessage
    ) { values ->
        val prefs = values[0] as GlassPhonePreferences
        val tab = values[1] as MainTab
        val filter = values[2] as CallFilter
        val defaultDialer = values[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        val deviceContacts = values[4] as List<ContactItem>
        @Suppress("UNCHECKED_CAST")
        val deviceCalls = values[5] as List<CallLogEntry>
        val useSample = values[6] as Boolean
        val dialed = values[7] as String
        val query = values[8] as String
        val activeCall = values[9] as ActiveCallState
        val telecomCall = values[10] as TelecomCallSnapshot
        val pendingRequest = values[11] as PendingCallRequest?
        val callVisible = values[12] as Boolean
        val feedback = values[13] as String?

        val app = getApplication<Application>()
        val hasContactsPerm = contactsRepo.hasReadPermission()
        val hasCallLogPerm = callLogRepo.hasReadCallLogPermission()
        val hasCallPerm = TelecomHelper.hasCallPhonePermission(app)

        val displayContacts = when {
            deviceContacts.isNotEmpty() -> deviceContacts
            useSample -> SAMPLE_CONTACTS
            else -> emptyList()
        }
        val displayCalls = when {
            deviceCalls.isNotEmpty() -> deviceCalls
            useSample -> SAMPLE_CALL_LOG
            else -> emptyList()
        }

        GlassPhoneUiState(
            prefs = prefs,
            selectedTab = tab,
            selectedFilter = filter,
            isDefaultDialer = defaultDialer,
            hasCallPhonePermission = hasCallPerm,
            hasContactsPermission = hasContactsPerm,
            hasCallLogPermission = hasCallLogPerm,
            contacts = displayContacts,
            callLog = displayCalls,
            isUsingSampleCallLog = deviceCalls.isEmpty() && useSample,
            isUsingSampleContacts = deviceContacts.isEmpty() && useSample,
            dialedNumber = dialed,
            searchQuery = query,
            activeCall = activeCall,
            telecomCall = telecomCall,
            pendingCallRequest = pendingRequest,
            isCallScreenVisible = callVisible,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GlassPhoneUiState(
            isDefaultDialer = TelecomHelper.isDefaultDialer(application),
            hasCallPhonePermission = TelecomHelper.hasCallPhonePermission(application),
            hasContactsPermission = contactsRepo.hasReadPermission(),
            hasCallLogPermission = callLogRepo.hasReadCallLogPermission()
        )
    )

    init {
        refreshPermissionsAndData()
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                soundManager.applySettings(prefs.soundSettings)
            }
        }
    }

    fun refreshPermissionsAndData() {
        _isDefaultDialer.value = TelecomHelper.isDefaultDialer(getApplication())
        viewModelScope.launch {
            if (contactsRepo.hasReadPermission()) {
                _contacts.value = contactsRepo.loadDeviceContacts()
            }
            if (callLogRepo.hasReadCallLogPermission()) {
                _callLog.value = callLogRepo.loadDeviceCallLog()
            }
        }
    }

    fun setSampleDataEnabled(enabled: Boolean) {
        _useSampleData.value = enabled
        showFeedback(if (enabled) "Showing clearly labeled sample data." else "Sample data hidden.")
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun selectFilter(filter: CallFilter) {
        _selectedFilter.value = filter
    }

    fun setLayoutMode(mode: LayoutMode) {
        viewModelScope.launch {
            prefsRepo.setLayoutMode(mode)
            val currentTab = _selectedTab.value
            if (mode == LayoutMode.UNIFIED && (currentTab == MainTab.FAVORITES || currentTab == MainTab.VOICEMAIL || currentTab == MainTab.RECENTS)) {
                _selectedTab.value = MainTab.CALLS
            } else if (mode == LayoutMode.CLASSIC && currentTab == MainTab.CALLS) {
                _selectedTab.value = MainTab.RECENTS
            }
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        viewModelScope.launch { prefsRepo.setAppearanceMode(mode) }
    }

    fun setIncomingCallsMode(mode: IncomingCallPresentation) {
        viewModelScope.launch { prefsRepo.setIncomingCallsMode(mode) }
    }

    fun setScreenUnknownMode(mode: ScreenUnknownCallersMode) {
        viewModelScope.launch { prefsRepo.setScreenUnknownMode(mode) }
    }

    fun setAnnounceCallsMode(mode: AnnounceCallsMode) {
        viewModelScope.launch {
            prefsRepo.setAnnounceCallsMode(mode)
            if (mode != AnnounceCallsMode.NEVER) {
                // Verify TTS availability honestly
                var ttsRef: TextToSpeech? = null
                runCatching {
                    ttsRef = TextToSpeech(getApplication()) { status ->
                        if (status != TextToSpeech.SUCCESS) {
                            showFeedback("Text-to-Speech unavailable on this device.")
                        }
                        ttsRef?.shutdown()
                    }
                }
            }
        }
    }

    fun setFilterUnknownCallers(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFilterUnknownCallers(enabled) }
    }

    fun setFilterSpam(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFilterSpam(enabled) }
    }

    fun setTapRecentsToCall(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setTapRecentsToCall(enabled) }
    }

    fun setHoldAssistDetection(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHoldAssistDetection(enabled) }
    }

    fun setLiveVoicemail(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setLiveVoicemail(enabled) }
    }

    fun setShareNameAndPhoto(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShareNameAndPhoto(enabled) }
    }

    // ---- Glass Lab ----
    fun selectGlassPreset(preset: GlassPreset) {
        viewModelScope.launch {
            prefsRepo.saveGlassOptics(GlassDefaults.forPreset(preset))
        }
    }

    fun updateGlassOptics(transform: (GlassOptics) -> GlassOptics) {
        val current = uiState.value.prefs.glassOptics
        val updated = transform(current)
        viewModelScope.launch { prefsRepo.saveGlassOptics(updated) }
    }

    fun resetGlassOptics() {
        viewModelScope.launch {
            prefsRepo.saveGlassOptics(GlassDefaults.Balanced)
            showFeedback("Reset to Balanced Glass.")
        }
    }

    fun copyOpticsJsonToClipboard() {
        val json = uiState.value.prefs.glassOptics.toPrettyJson()
        val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Glass Optics JSON", json))
        showFeedback("Optics JSON copied to clipboard.")
    }

    fun importOpticsJsonFromClipboard() {
        val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val raw = clipboard.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString()
        if (raw.isNullOrBlank()) {
            showFeedback("Clipboard is empty.")
            return
        }
        GlassOptics.fromJson(raw)
            .onSuccess { imported ->
                viewModelScope.launch {
                    prefsRepo.saveGlassOptics(imported)
                    showFeedback("Imported ${imported.preset.displayName} optics.")
                }
            }
            .onFailure { error ->
                showFeedback("Invalid JSON: ${error.message ?: "check values"}")
            }
    }

    // ---- Keypad & Search ----
    fun appendDigit(digit: String) {
        if (_dialedNumber.value.length < 20) {
            _dialedNumber.value += digit
        }
    }

    fun deleteLastDigit() {
        if (_dialedNumber.value.isNotEmpty()) {
            _dialedNumber.value = _dialedNumber.value.dropLast(1)
        }
    }

    fun clearDialedNumber() {
        _dialedNumber.value = ""
    }

    fun setDialedNumber(number: String) {
        _dialedNumber.value = number.take(20)
    }

    fun pasteNumberFromClipboard() {
        val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString().orEmpty()
        val digits = text.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (digits.isNotEmpty()) {
            _dialedNumber.value = digits.take(20)
            showFeedback("Pasted number.")
        } else {
            showFeedback("No valid phone number in clipboard.")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // ---- Contacts & Blocking & Replies ----
    fun saveNewContact(
        firstName: String,
        lastName: String,
        company: String,
        phone: String,
        email: String,
        notes: String,
        onSaved: () -> Unit
    ) {
        if (firstName.isBlank() && lastName.isBlank() && company.isBlank() && phone.isBlank()) {
            showFeedback("Please enter a name or phone number.")
            return
        }
        if (contactsRepo.hasWritePermission()) {
            viewModelScope.launch {
                contactsRepo.saveDeviceContact(firstName, lastName, company, phone, email, notes)
                    .onSuccess {
                        refreshPermissionsAndData()
                        showFeedback("Contact saved to device.")
                        onSaved()
                    }
                    .onFailure {
                        showFeedback("Could not save contact: ${it.message}")
                    }
            }
        } else {
            // Add to in-memory local list with sample marker so user flow completes smoothly
            val newContact = ContactItem(
                id = "local_${System.currentTimeMillis()}",
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                company = company.trim(),
                phoneNumber = phone.trim().ifBlank { "No number" },
                email = email.trim(),
                notes = notes.trim(),
                avatarColorHex = ContactsRepository.AVATAR_COLORS.random(),
                isSample = true
            )
            _contacts.update { listOf(newContact) + it }
            showFeedback("Saved locally (grant Contacts permission to sync to device).")
            onSaved()
        }
    }

    fun toggleFavorite(contactId: String) {
        viewModelScope.launch { prefsRepo.toggleFavorite(contactId) }
    }

    fun addBlockedNumber(number: String) {
        if (number.isBlank()) {
            showFeedback("Enter a valid number to block.")
            return
        }
        viewModelScope.launch {
            prefsRepo.addBlockedNumber(number)
            showFeedback("Added to local block list.")
        }
    }

    fun removeBlockedNumber(number: String) {
        viewModelScope.launch { prefsRepo.removeBlockedNumber(number) }
    }

    fun saveQuickResponse(index: Int, message: String) {
        val trimmed = message.trim().take(160)
        if (trimmed.isEmpty()) {
            showFeedback("Message cannot be empty.")
            return
        }
        viewModelScope.launch {
            prefsRepo.saveQuickResponse(index, trimmed)
            showFeedback("Quick reply saved.")
        }
    }

    fun resetQuickResponses() {
        viewModelScope.launch {
            prefsRepo.resetQuickResponses()
            showFeedback("Quick replies reset to default.")
        }
    }

    // ---- App Icon ----
    fun selectAppIconStyle(style: AppIconStyle) {
        viewModelScope.launch {
            prefsRepo.setAppIconStyle(style)
            showFeedback("Selected ${style.label} icon.")
        }
    }

    fun setCustomAppIcon(path: String) {
        viewModelScope.launch {
            prefsRepo.setCustomIconPath(path)
        }
    }

    fun resetAppIcon() {
        viewModelScope.launch {
            CustomIconStorage.deleteCustomIcon(getApplication())
            prefsRepo.setCustomIconPath(null)
            prefsRepo.setAppIconStyle(AppIconStyle.LIQUID_BLUE)
            showFeedback("App icon reset to Liquid Blue.")
        }
    }

    // ---- Call Confirmation Settings & Onboarding ----
    fun saveCallConfirmationSettings(settings: CallConfirmationSettings) {
        viewModelScope.launch {
            prefsRepo.saveCallConfirmation(settings)
        }
    }

    fun resetCallConfirmationAppearance() {
        viewModelScope.launch {
            prefsRepo.resetCallConfirmationAppearance()
            showFeedback(getApplication<Application>().getString(R.string.confirm_settings_reset_done))
        }
    }

    fun showCallConfirmationPreview() {
        _pendingCallRequest.value = PendingCallRequest(
            displayName = "Alexandru Popescu",
            phoneNumber = "+40 712 345 678",
            avatarColorHex = 0xFF1F3B63
        )
    }

    fun dismissOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingDismissed(true) }
    }

    // ---- Sound Effects & Touch Effects ----
    fun playSound(event: SoundEvent) {
        soundManager.play(
            event = event,
            isLiveTelecomCall = CallStateRepository.callState.value.isInProgress
        )
    }

    fun previewSound(event: SoundEvent, themeOverride: SoundTheme? = null) {
        soundManager.preview(event = event, themeOverride = themeOverride)
    }

    fun validateCustomSoundUri(uri: String): Boolean {
        return soundManager.isCustomUriReadable(uri)
    }

    fun saveSoundSettings(settings: SoundSettings) {
        soundManager.applySettings(settings)
        viewModelScope.launch {
            prefsRepo.saveSoundSettings(settings)
        }
    }

    fun resetSoundSettings() {
        val defaults = SoundSettings()
        soundManager.applySettings(defaults)
        viewModelScope.launch {
            prefsRepo.resetSoundSettings()
            showFeedback(getApplication<Application>().getString(R.string.sound_reset_all))
        }
    }

    fun saveTouchEffects(settings: TouchEffectSettings) {
        viewModelScope.launch {
            prefsRepo.saveTouchEffects(settings)
        }
    }

    fun resetTouchEffects() {
        viewModelScope.launch {
            prefsRepo.resetTouchEffects()
            showFeedback(getApplication<Application>().getString(R.string.touch_reset_all))
        }
    }

    // ---- Real Outgoing Calling Flow (Emergency bypass + Confirmation + Telecom) ----
    fun requestOutgoingCall(
        displayName: String,
        rawNumber: String,
        avatarColorHex: Long = 0xFF1F3B63,
        photoUri: String? = null
    ) {
        val app = getApplication<Application>()
        val sanitized = TelecomHelper.sanitizeDialNumber(rawNumber)
        if (!TelecomHelper.isValidDialNumber(sanitized)) {
            showFeedback(app.getString(R.string.error_invalid_number))
            return
        }

        // SAFETY: Emergency numbers always bypass confirmation popup immediately.
        if (TelecomHelper.isEmergencyNumber(app, sanitized)) {
            _pendingCallRequest.value = null
            executeRealCall(sanitized, isEmergency = true)
            return
        }

        // Prevent duplicate confirmation dialogs caused by rapid repeated button presses.
        if (_pendingCallRequest.value != null) {
            return
        }

        // Resolve matching contact photo/name if not explicitly supplied
        val matchedContact = findContactByNumber(sanitized)
        val finalName = displayName.ifBlank { matchedContact?.displayName ?: sanitized }
        val finalPhoto = photoUri ?: matchedContact?.photoUri
        val finalColor = matchedContact?.avatarColorHex ?: avatarColorHex

        val request = PendingCallRequest(
            displayName = finalName,
            phoneNumber = sanitized,
            avatarColorHex = finalColor,
            photoUri = finalPhoto
        )

        if (uiState.value.prefs.callConfirmation.confirmBeforeCalling) {
            _pendingCallRequest.value = request
        } else {
            confirmAndPlaceCall(request)
        }
    }

    fun cancelPendingCall() {
        _pendingCallRequest.value = null
    }

    fun confirmAndPlaceCall(request: PendingCallRequest) {
        _pendingCallRequest.value = null
        // Prevent duplicate calls caused by rapid repeated button presses
        val now = System.currentTimeMillis()
        val prev = lastCallLaunchAtMs.get()
        if (now - prev < 1_500L) return
        if (!lastCallLaunchAtMs.compareAndSet(prev, now)) return

        executeRealCall(request.phoneNumber, isEmergency = false)
    }

    private fun executeRealCall(number: String, isEmergency: Boolean) {
        val app = getApplication<Application>()
        when (val result = TelecomHelper.placeRealCall(app, number)) {
            CallLaunchResult.PlacedViaTelecom -> {
                if (isEmergency) {
                    showFeedback(app.getString(R.string.call_status_calling))
                }
            }
            CallLaunchResult.OpenedSystemDialer -> {
                if (!isEmergency) {
                    showFeedback(app.getString(R.string.info_opened_system_dialer))
                }
            }
            CallLaunchResult.InvalidNumber -> {
                showFeedback(app.getString(R.string.error_invalid_number))
            }
            CallLaunchResult.NoTelephonyHardware -> {
                showFeedback(app.getString(R.string.error_no_telephony))
            }
            CallLaunchResult.NoActiveSim -> {
                showFeedback(app.getString(R.string.error_no_sim))
            }
            CallLaunchResult.AirplaneModeOn -> {
                showFeedback(app.getString(R.string.error_airplane_mode))
            }
            CallLaunchResult.MissingCallPermission -> {
                showFeedback(app.getString(R.string.error_missing_call_permission))
            }
            is CallLaunchResult.Error -> {
                showFeedback(app.getString(R.string.error_call_failed, result.message))
            }
        }
    }

    fun findContactByNumber(rawNumber: String): ContactItem? {
        val targetDigits = rawNumber.filter { it.isDigit() }
        if (targetDigits.isEmpty()) return null
        return uiState.value.contacts.firstOrNull { contact ->
            val contactDigits = contact.phoneNumber.filter { it.isDigit() }
            contactDigits.isNotEmpty() && (contactDigits == targetDigits ||
                (contactDigits.length >= 7 && targetDigits.length >= 7 && contactDigits.takeLast(7) == targetDigits.takeLast(7)))
        }
    }

    // ---- Explicit Settings Slide Preview (never replaces real calling) ----
    fun placeCallOrOpenPreview(name: String, number: String, openPreviewDirectly: Boolean = false) {
        if (openPreviewDirectly) {
            startCallPreview(name = name.ifBlank { number.ifBlank { "Preview" } }, number = number)
        } else {
            requestOutgoingCall(name, number)
        }
    }

    fun startCallPreview(name: String, number: String) {
        callTimerJob?.cancel()
        _activeCall.value = ActiveCallState(
            callerName = name,
            phoneNumber = number,
            statusText = getApplication<Application>().getString(R.string.call_preview_label),
            isConnected = false,
            isOnHold = false,
            isRecordingDemo = false,
            elapsedSeconds = 0,
            isSimulation = true
        )
        _isCallScreenVisible.value = true
    }

    fun toggleHoldDemo() {
        _activeCall.update { current ->
            val nextHold = !current.isOnHold
            current.copy(
                isOnHold = nextHold,
                statusText = if (nextHold) getApplication<Application>().getString(R.string.call_status_on_hold)
                else getApplication<Application>().getString(R.string.call_preview_label)
            )
        }
    }

    fun endActiveCall() {
        callTimerJob?.cancel()
        _isCallScreenVisible.value = false
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
        soundManager.release()
    }

    companion object {
        val SAMPLE_CONTACTS = listOf(
            ContactItem("s1", "Jenny", "Thompson", "Northstar Studio", "(555) 867-5309", "jenny@example.com", avatarColorHex = 0xFF1F3B63, isSample = true),
            ContactItem("s2", "Paula", "Alvarez", "Design Lab", "(555) 231-4402", "paula@example.com", avatarColorHex = 0xFF1C355E, isSample = true),
            ContactItem("s3", "Marco", "Ulloa", "Glassworks", "(555) 482-1920", "marco@example.com", avatarColorHex = 0xFF3E6C7A, isSample = true),
            ContactItem("s4", "Nadia", "Amin", "Optics Co", "(555) 904-3318", "nadia@example.com", avatarColorHex = 0xFF3B6B73, isSample = true),
            ContactItem("s5", "David", "Chen", "Soundline", "(555) 773-6210", "david@example.com", avatarColorHex = 0xFF4B5C78, isSample = true)
        )

        val SAMPLE_CALL_LOG = listOf(
            CallLogEntry("c1", "Jenny Thompson", "(555) 867-5309", CallDirection.MISSED, "11:24 AM", "", "mobile", false, false, 0xFF1F3B63, true),
            CallLogEntry("c2", "+9 (555) 018-9921", "+95550189921", CallDirection.INCOMING, "Yesterday", "2m 14s", "Unknown", true, false, 0xFF7D2468, true),
            CallLogEntry("c3", "Paula Alvarez", "(555) 231-4402", CallDirection.OUTGOING, "Yesterday", "4m 30s", "mobile", false, false, 0xFF1C355E, true),
            CallLogEntry("c4", "Marco Ulloa", "(555) 482-1920", CallDirection.OUTGOING, "Yesterday", "1m 05s", "mobile", false, false, 0xFF3E6C7A, true),
            CallLogEntry("c5", "Paula Alvarez", "(555) 231-4402", CallDirection.INCOMING, "Yesterday", "0m 42s", "mobile", false, false, 0xFF1C355E, true),
            CallLogEntry("c6", "Nadia Amin", "(555) 904-3318", CallDirection.INCOMING, "Yesterday", "6m 18s", "mobile", false, false, 0xFF3B6B73, true),
            CallLogEntry("c7", "Suspected Spam", "(555) 999-0014", CallDirection.MISSED, "Mon", "", "Spam", true, true, 0xFF8C3B3B, true)
        )
    }
}
