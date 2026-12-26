package com.example

import android.Manifest
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.design.AppearanceMode
import com.example.core.design.GlassPhoneTheme
import com.example.core.ui.GlassBottomNavigation
import com.example.core.ui.LayoutMode
import com.example.core.ui.MainTab
import com.example.data.model.CallDirection
import com.example.feature.GlassPhoneViewModel
import com.example.feature.calls.CallsScreen
import com.example.feature.contacts.ContactsScreen
import com.example.feature.contacts.NewContactBottomSheetOverlay
import com.example.feature.favorites.FavoritesScreen
import com.example.feature.favorites.VoicemailScreen
import com.example.feature.glasslab.GlassLabScreen
import com.example.feature.incall.ActiveCallScreen
import com.example.feature.keypad.KeypadScreen
import com.example.feature.search.SearchScreen
import com.example.feature.settings.AppIconScreen
import com.example.feature.settings.CallBlockingScreen
import com.example.feature.settings.PhoneSettingsScreen
import com.example.feature.settings.RespondWithTextScreen
import com.example.core.audio.LocalSoundPlayer
import com.example.core.audio.LocalSoundSettings
import com.example.core.ui.CallConfirmationDialogOverlay
import com.example.core.ui.LiquidGlassBloomOverlay
import com.example.core.ui.LocalTouchEffectSettings
import com.example.feature.incall.IncomingCallScreen
import com.example.feature.settings.AudioStatusSettingsScreen
import com.example.feature.settings.CallConfirmationSettingsScreen
import com.example.feature.settings.DefaultDialerOnboardingScreen
import com.example.feature.settings.SoundSettingsScreen
import com.example.feature.settings.TouchEffectsSettingsScreen
import com.example.telecom.CallStateRepository
import com.example.telecom.GlassInCallService
import com.example.telecom.RealCallPhase
import com.example.telecom.TelecomHelper
import kotlinx.coroutines.delay

private enum class AppDestination {
    HOME,
    SEARCH,
    SETTINGS,
    GLASS_LAB,
    APP_ICON,
    CALL_CONFIRMATION,
    SOUND_SETTINGS,
    TOUCH_EFFECTS,
    AUDIO_STATUS,
    ONBOARDING,
    BLOCKING,
    RESPOND_WITH_TEXT
}

@Composable
fun GlassPhoneApp(
    viewModel: GlassPhoneViewModel = viewModel(),
    bypassOpeningAnimation: Boolean = false
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val backStack = remember { mutableStateListOf(AppDestination.HOME) }
    val currentDestination = backStack.lastOrNull() ?: AppDestination.HOME

    var showNewContactSheet by remember { mutableStateOf(false) }
    var newContactInitialPhone by remember { mutableStateOf("") }
    var showOpeningBloom by remember { mutableStateOf(!bypassOpeningAnimation) }
    var hasStartedReveal by remember { mutableStateOf(bypassOpeningAnimation) }

    val hasLiveCall = state.telecomCall.isInProgress
    val isShowingDisconnect = state.telecomCall.phase == RealCallPhase.DISCONNECTED
    val showIncomingOverlay = state.telecomCall.isRingingIncoming
    val showActiveOverlay = (hasLiveCall && !showIncomingOverlay) || isShowingDisconnect || state.isCallScreenVisible

    // Immediately skip opening bloom animation for incoming or active calls (emergency safety)
    LaunchedEffect(bypassOpeningAnimation, hasLiveCall) {
        if (bypassOpeningAnimation || hasLiveCall) {
            showOpeningBloom = false
            hasStartedReveal = true
        }
    }

    // Brief display of real Call Ended / Busy / Failed status before returning smoothly
    LaunchedEffect(isShowingDisconnect) {
        if (isShowingDisconnect) {
            delay(1_800L)
            CallStateRepository.resetToIdle()
        }
    }

    val contentScale by animateFloatAsState(
        targetValue = if (hasStartedReveal) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "opening_ui_scale"
    )
    val navOffsetY by animateDpAsState(
        targetValue = if (hasStartedReveal) 0.dp else 44.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "opening_nav_slide"
    )
    val navAlpha by animateFloatAsState(
        targetValue = if (hasStartedReveal) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "opening_nav_alpha"
    )
    val confirmBlurRadius = if (state.pendingCallRequest != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        state.prefs.callConfirmation.popupBlurStrength.coerceIn(0f, 32f).dp
    } else 0.dp

    // Refresh default dialer role and permissions on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndData()
    }

    val callLogPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionsAndData()
    }

    val defaultDialerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissionsAndData()
    }

    val isDarkTheme = when (state.prefs.appearanceMode) {
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
    }

    // Update Android system status/navigation bar icon brightness dynamically
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            val useLightStatusIcons = showActiveOverlay || showIncomingOverlay || isDarkTheme
            controller.isAppearanceLightStatusBars = !useLightStatusIcons
            controller.isAppearanceLightNavigationBars = !useLightStatusIcons
        }
    }

    // Auto-clear transient toast/feedback messages
    LaunchedEffect(state.feedbackMessage) {
        if (state.feedbackMessage != null) {
            delay(2600)
            viewModel.clearFeedback()
        }
    }

    fun navigateTo(dest: AppDestination) {
        if (backStack.lastOrNull() != dest) {
            backStack.add(dest)
        }
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    BackHandler(enabled = currentDestination != AppDestination.HOME && !state.isCallScreenVisible && !showNewContactSheet) {
        navigateBack()
    }

    val missedBadgeCount = remember(state.callLog) {
        state.callLog.count { it.direction == CallDirection.MISSED }
    }

    GlassPhoneTheme(
        appearanceMode = state.prefs.appearanceMode,
        glassOptics = state.prefs.glassOptics
    ) {
        CompositionLocalProvider(
            LocalSoundPlayer provides { event -> viewModel.playSound(event) },
            LocalSoundSettings provides state.prefs.soundSettings,
            LocalTouchEffectSettings provides state.prefs.touchEffects
        ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = currentDestination,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "main_destination",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = contentScale
                        scaleY = contentScale
                    }
                    .then(if (confirmBlurRadius > 0.dp) Modifier.blur(confirmBlurRadius) else Modifier)
            ) { destination ->
                when (destination) {
                    AppDestination.HOME -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (state.selectedTab) {
                                MainTab.CALLS, MainTab.RECENTS -> {
                                    CallsScreen(
                                        layoutMode = state.prefs.layoutMode,
                                        selectedFilter = state.selectedFilter,
                                        entries = state.callLog,
                                        hasCallLogPermission = state.hasCallLogPermission,
                                        isUsingSampleData = state.isUsingSampleCallLog,
                                        onRequestCallLogPermission = {
                                            callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                                        },
                                        onToggleSampleData = { viewModel.setSampleDataEnabled(it) },
                                        onSelectLayoutMode = { viewModel.setLayoutMode(it) },
                                        onSelectFilter = { viewModel.selectFilter(it) },
                                        onCallClick = { entry ->
                                            viewModel.requestOutgoingCall(
                                                displayName = entry.displayName,
                                                rawNumber = entry.phoneNumber,
                                                avatarColorHex = entry.avatarColorHex
                                            )
                                        },
                                        onOpenSettings = { navigateTo(AppDestination.SETTINGS) },
                                        onOpenFilteringSettings = { navigateTo(AppDestination.SETTINGS) },
                                        onEditToggle = {
                                            viewModel.showFeedback("Tap a call row to place a call or open Filter.")
                                        }
                                    )
                                }
                                MainTab.CONTACTS -> {
                                    ContactsScreen(
                                        contacts = state.contacts,
                                        favoriteIds = state.prefs.favoriteIds,
                                        hasContactsPermission = state.hasContactsPermission,
                                        isUsingSampleData = state.isUsingSampleContacts,
                                        onRequestContactsPermission = {
                                            contactsPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.READ_CONTACTS,
                                                    Manifest.permission.WRITE_CONTACTS
                                                )
                                            )
                                        },
                                        onToggleSampleData = { viewModel.setSampleDataEnabled(it) },
                                        onCallContact = { c ->
                                            viewModel.requestOutgoingCall(
                                                displayName = c.displayName,
                                                rawNumber = c.phoneNumber,
                                                avatarColorHex = c.avatarColorHex,
                                                photoUri = c.photoUri
                                            )
                                        },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onOpenNewContact = {
                                            newContactInitialPhone = ""
                                            showNewContactSheet = true
                                        }
                                    )
                                }
                                MainTab.KEYPAD -> {
                                    KeypadScreen(
                                        dialedNumber = state.dialedNumber,
                                        contacts = state.contacts,
                                        onDigitClick = { viewModel.appendDigit(it) },
                                        onDeleteClick = { viewModel.deleteLastDigit() },
                                        onClearClick = { viewModel.clearDialedNumber() },
                                        onCallClick = { number ->
                                            val matched = viewModel.findContactByNumber(number)
                                            viewModel.requestOutgoingCall(
                                                displayName = matched?.displayName ?: number,
                                                rawNumber = number,
                                                avatarColorHex = matched?.avatarColorHex ?: 0xFF1F3B63,
                                                photoUri = matched?.photoUri
                                            )
                                        },
                                        onAddContactClick = { number ->
                                            newContactInitialPhone = number
                                            showNewContactSheet = true
                                        },
                                        onPasteClick = { viewModel.pasteNumberFromClipboard() }
                                    )
                                }
                                MainTab.FAVORITES -> {
                                    FavoritesScreen(
                                        contacts = state.contacts,
                                        favoriteIds = state.prefs.favoriteIds,
                                        onCallContact = { c ->
                                            viewModel.requestOutgoingCall(
                                                displayName = c.displayName,
                                                rawNumber = c.phoneNumber,
                                                avatarColorHex = c.avatarColorHex,
                                                photoUri = c.photoUri
                                            )
                                        },
                                        onRemoveFavorite = { viewModel.toggleFavorite(it) }
                                    )
                                }
                                MainTab.VOICEMAIL -> {
                                    VoicemailScreen()
                                }
                            }

                            // Floating Liquid Glass bottom navigation + separate circular Search button
                            GlassBottomNavigation(
                                layoutMode = state.prefs.layoutMode,
                                selectedTab = state.selectedTab,
                                missedBadgeCount = missedBadgeCount,
                                onTabSelected = { tab -> viewModel.selectTab(tab) },
                                onSearchClick = { navigateTo(AppDestination.SEARCH) },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .graphicsLayer {
                                        translationY = navOffsetY.toPx()
                                        alpha = navAlpha
                                    }
                            )
                        }
                    }

                    AppDestination.SEARCH -> {
                        SearchScreen(
                            query = state.searchQuery,
                            contacts = state.contacts,
                            callLog = state.callLog,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onCall = { name, number ->
                                viewModel.requestOutgoingCall(displayName = name, rawNumber = number)
                            },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.SETTINGS -> {
                        PhoneSettingsScreen(
                            prefs = state.prefs,
                            isDefaultDialer = state.isDefaultDialer,
                            onRequestDefaultDialer = {
                                val intent = TelecomHelper.createRequestDefaultDialerIntent(context)
                                if (intent != null) {
                                    runCatching { defaultDialerLauncher.launch(intent) }
                                        .onFailure {
                                            viewModel.showFeedback("Default dialer role dialog unavailable on this device.")
                                        }
                                } else {
                                    viewModel.showFeedback("Default dialer role is unavailable on this device.")
                                }
                            },
                            onSelectAppearance = { viewModel.setAppearanceMode(it) },
                            onSelectLayoutMode = { viewModel.setLayoutMode(it) },
                            onSelectIncomingCalls = { viewModel.setIncomingCallsMode(it) },
                            onSelectAnnounceCalls = { viewModel.setAnnounceCallsMode(it) },
                            onSelectScreenUnknown = { viewModel.setScreenUnknownMode(it) },
                            onToggleFilterUnknown = { viewModel.setFilterUnknownCallers(it) },
                            onToggleFilterSpam = { viewModel.setFilterSpam(it) },
                            onToggleTapRecents = { viewModel.setTapRecentsToCall(it) },
                            onToggleHoldAssist = { viewModel.setHoldAssistDetection(it) },
                            onToggleLiveVoicemail = { viewModel.setLiveVoicemail(it) },
                            onToggleShareName = { viewModel.setShareNameAndPhoto(it) },
                            onOpenGlassLab = { navigateTo(AppDestination.GLASS_LAB) },
                            onOpenAppIcon = { navigateTo(AppDestination.APP_ICON) },
                            onOpenCallConfirmation = { navigateTo(AppDestination.CALL_CONFIRMATION) },
                            onOpenSoundSettings = { navigateTo(AppDestination.SOUND_SETTINGS) },
                            onOpenTouchEffects = { navigateTo(AppDestination.TOUCH_EFFECTS) },
                            onOpenAudioStatus = { navigateTo(AppDestination.AUDIO_STATUS) },
                            onOpenOnboarding = { navigateTo(AppDestination.ONBOARDING) },
                            onSlideAnswerPreview = {
                                viewModel.startCallPreview("Preview", "+40 712 345 678")
                            },
                            onOpenBlocking = { navigateTo(AppDestination.BLOCKING) },
                            onOpenRespondWithText = { navigateTo(AppDestination.RESPOND_WITH_TEXT) },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.GLASS_LAB -> {
                        GlassLabScreen(
                            optics = state.prefs.glassOptics,
                            onSelectPreset = { viewModel.selectGlassPreset(it) },
                            onUpdateOptics = { viewModel.updateGlassOptics(it) },
                            onCopyJson = { viewModel.copyOpticsJsonToClipboard() },
                            onImportJson = { viewModel.importOpticsJsonFromClipboard() },
                            onReset = { viewModel.resetGlassOptics() },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.APP_ICON -> {
                        AppIconScreen(
                            selectedStyle = state.prefs.appIconStyle,
                            customIconPath = state.prefs.customIconPath,
                            onSelectBuiltInStyle = { viewModel.selectAppIconStyle(it) },
                            onCustomImagePicked = { viewModel.setCustomAppIcon(it) },
                            onResetDefault = { viewModel.resetAppIcon() },
                            onShowFeedback = { viewModel.showFeedback(it) },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.CALL_CONFIRMATION -> {
                        CallConfirmationSettingsScreen(
                            settings = state.prefs.callConfirmation,
                            onUpdate = { viewModel.saveCallConfirmationSettings(it) },
                            onResetAppearance = { viewModel.resetCallConfirmationAppearance() },
                            onPreviewPopup = { viewModel.showCallConfirmationPreview() },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.SOUND_SETTINGS -> {
                        SoundSettingsScreen(
                            settings = state.prefs.soundSettings,
                            onUpdate = { viewModel.saveSoundSettings(it) },
                            onPreviewSound = { event, themeOverride ->
                                viewModel.previewSound(event, themeOverride)
                            },
                            onValidateCustomUri = { uri -> viewModel.validateCustomSoundUri(uri) },
                            onReset = { viewModel.resetSoundSettings() },
                            onShowFeedback = { viewModel.showFeedback(it) },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.TOUCH_EFFECTS -> {
                        TouchEffectsSettingsScreen(
                            settings = state.prefs.touchEffects,
                            onUpdate = { viewModel.saveTouchEffects(it) },
                            onReset = { viewModel.resetTouchEffects() },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.AUDIO_STATUS -> {
                        AudioStatusSettingsScreen(
                            snapshot = state.telecomCall,
                            isDefaultDialer = state.isDefaultDialer,
                            onRequestDefaultDialer = {
                                val intent = TelecomHelper.createRequestDefaultDialerIntent(context)
                                if (intent != null) {
                                    runCatching { defaultDialerLauncher.launch(intent) }
                                        .onFailure {
                                            viewModel.showFeedback("Default dialer role dialog unavailable on this device.")
                                        }
                                } else {
                                    viewModel.showFeedback("Default dialer role is unavailable on this device.")
                                }
                            },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.ONBOARDING -> {
                        DefaultDialerOnboardingScreen(
                            isDefaultDialer = state.isDefaultDialer,
                            hasCallPhonePermission = state.hasCallPhonePermission,
                            hasContactsPermission = state.hasContactsPermission,
                            hasCallLogPermission = state.hasCallLogPermission,
                            onRequestDefaultDialer = {
                                val intent = TelecomHelper.createRequestDefaultDialerIntent(context)
                                if (intent != null) {
                                    runCatching { defaultDialerLauncher.launch(intent) }
                                        .onFailure {
                                            viewModel.showFeedback("Default dialer role dialog unavailable on this device.")
                                        }
                                } else {
                                    viewModel.showFeedback("Default dialer role is unavailable on this device.")
                                }
                            },
                            onPermissionsChanged = { viewModel.refreshPermissionsAndData() },
                            onBack = {
                                viewModel.dismissOnboarding()
                                navigateBack()
                            }
                        )
                    }

                    AppDestination.BLOCKING -> {
                        CallBlockingScreen(
                            blockedNumbers = state.prefs.blockedNumbers,
                            isDefaultDialer = state.isDefaultDialer,
                            onAddBlocked = { viewModel.addBlockedNumber(it) },
                            onRemoveBlocked = { viewModel.removeBlockedNumber(it) },
                            onBack = { navigateBack() }
                        )
                    }

                    AppDestination.RESPOND_WITH_TEXT -> {
                        RespondWithTextScreen(
                            responses = state.prefs.quickResponses,
                            onSaveResponse = { i, msg -> viewModel.saveQuickResponse(i, msg) },
                            onReset = { viewModel.resetQuickResponses() },
                            onBack = { navigateBack() }
                        )
                    }
                }
            }

            // Reference 07: New Contact Bottom Sheet
            NewContactBottomSheetOverlay(
                visible = showNewContactSheet,
                initialPhone = newContactInitialPhone,
                onDismiss = { showNewContactSheet = false },
                onSave = { first, last, company, phone, email, notes ->
                    viewModel.saveNewContact(
                        firstName = first,
                        lastName = last,
                        company = company,
                        phone = phone,
                        email = email,
                        notes = notes,
                        onSaved = { showNewContactSheet = false }
                    )
                }
            )

            // Liquid Glass Call Confirmation Dialog (never shown for emergency numbers)
            CallConfirmationDialogOverlay(
                request = state.pendingCallRequest,
                settings = state.prefs.callConfirmation,
                onCancel = { viewModel.cancelPendingCall() },
                onConfirmCall = { req -> viewModel.confirmAndPlaceCall(req) }
            )

            // Real Incoming Call Screen (bound to Telecom Call.STATE_RINGING)
            AnimatedVisibility(
                visible = showIncomingOverlay,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180))
            ) {
                val matchedIncoming = remember(state.telecomCall.phoneNumber, state.contacts) {
                    viewModel.findContactByNumber(state.telecomCall.phoneNumber)
                }
                IncomingCallScreen(
                    snapshot = state.telecomCall,
                    photoUri = matchedIncoming?.photoUri,
                    onAccept = { GlassInCallService.answerCurrent() },
                    onDecline = { GlassInCallService.rejectCurrent() }
                )
            }

            // Real Telecom Active Call Screen (or explicit Settings preview)
            AnimatedVisibility(
                visible = showActiveOverlay,
                enter = fadeIn(tween(260)),
                exit = fadeOut(tween(200))
            ) {
                val matchedActive = remember(state.telecomCall.phoneNumber, state.activeCall.phoneNumber, state.contacts) {
                    val number = state.telecomCall.phoneNumber.ifBlank { state.activeCall.phoneNumber }
                    viewModel.findContactByNumber(number)
                }
                ActiveCallScreen(
                    callState = state.activeCall,
                    telecomSnapshot = state.telecomCall,
                    contactPhotoUri = matchedActive?.photoUri,
                    onToggleHold = {
                        if (hasLiveCall) {
                            GlassInCallService.toggleHoldCurrent(state.telecomCall.phase != RealCallPhase.HOLDING)
                        } else {
                            viewModel.toggleHoldDemo()
                        }
                    },
                    onEndCall = {
                        if (isShowingDisconnect) {
                            CallStateRepository.resetToIdle()
                        }
                        viewModel.endActiveCall()
                    },
                    onShowFeedback = { viewModel.showFeedback(it) }
                )
            }

            // Floating Glass Feedback Banner
            AnimatedVisibility(
                visible = state.feedbackMessage != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 96.dp, start = 24.dp, end = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .shadow(10.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xE61C1C22))
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = state.feedbackMessage.orEmpty(),
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }

            // Liquid Glass Bloom Opening Animation (~1000ms, respects reduced-motion, bypassed on incoming/emergency)
            LiquidGlassBloomOverlay(
                visible = showOpeningBloom,
                isDarkTheme = isDarkTheme,
                appIconStyle = state.prefs.appIconStyle,
                customIconPath = state.prefs.customIconPath,
                onRevealStart = { hasStartedReveal = true },
                onFinished = {
                    hasStartedReveal = true
                    showOpeningBloom = false
                }
            )
        }
        }
    }
}
