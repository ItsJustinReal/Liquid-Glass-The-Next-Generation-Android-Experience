package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.audio.SoundSettings
import com.example.core.audio.SoundTheme
import com.example.core.design.AppearanceMode
import com.example.core.glass.GlassDefaults
import com.example.core.glass.GlassOptics
import com.example.core.glass.GlassPreset
import com.example.core.glass.RenderQuality
import com.example.core.glass.RimGlow
import com.example.core.ui.LayoutMode
import com.example.core.ui.TouchEffectSettings
import com.example.core.ui.TouchEffectStyle
import com.example.data.model.AnnounceCallsMode
import com.example.data.model.AppIconStyle
import com.example.data.model.IncomingCallPresentation
import com.example.data.model.ScreenUnknownCallersMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.glassPhoneDataStore: DataStore<Preferences> by preferencesDataStore(name = "glass_phone_prefs")

data class CallConfirmationSettings(
    val confirmBeforeCalling: Boolean = true,
    val enableCountdown: Boolean = false,
    val countdownSeconds: Int = 10,
    val showContactPicture: Boolean = true,
    val showPhoneNumber: Boolean = true,
    val confirmationVibration: Boolean = true,
    val confirmationSound: Boolean = false,
    val popupTransparency: Float = 0.88f,
    val popupBlurStrength: Float = 16f,
    val popupCornerRadius: Float = 32f,
    val popupAnimationSpeed: Float = 1.0f,
    val popupAccentHex: Long = 0xFF087FDC
) {
    companion object {
        val ALLOWED_COUNTDOWN_SECONDS = listOf(5, 10, 15)
        val ACCENT_PRESETS = listOf(
            0xFF087FDC, // Liquid Blue
            0xFF28CD41, // Call Green
            0xFF5E5CE6, // Indigo Glass
            0xFF00B4D8, // Aqua Crystal
            0xFFFF9500  // Warm Amber
        )
    }
}

data class GlassPhonePreferences(
    val appearanceMode: AppearanceMode = AppearanceMode.LIGHT,
    val layoutMode: LayoutMode = LayoutMode.UNIFIED,
    val incomingCallsMode: IncomingCallPresentation = IncomingCallPresentation.BANNER,
    val screenUnknownMode: ScreenUnknownCallersMode = ScreenUnknownCallersMode.NEVER,
    val announceCallsMode: AnnounceCallsMode = AnnounceCallsMode.NEVER,
    val filterUnknownCallers: Boolean = false,
    val filterSpam: Boolean = true,
    val tapRecentsToCall: Boolean = true,
    val holdAssistDetection: Boolean = true,
    val liveVoicemail: Boolean = true,
    val shareNameAndPhoto: Boolean = true,
    val glassOptics: GlassOptics = GlassDefaults.Balanced,
    val blockedNumbers: Set<String> = emptySet(),
    val favoriteIds: Set<String> = emptySet(),
    val quickResponses: List<String> = DEFAULT_QUICK_RESPONSES,
    val appIconStyle: AppIconStyle = AppIconStyle.LIQUID_BLUE,
    val customIconPath: String? = null,
    val callConfirmation: CallConfirmationSettings = CallConfirmationSettings(),
    val soundSettings: SoundSettings = SoundSettings(),
    val touchEffects: TouchEffectSettings = TouchEffectSettings(),
    val onboardingDismissed: Boolean = false
) {
    companion object {
        val DEFAULT_QUICK_RESPONSES = listOf(
            "Can't talk right now.",
            "I'll call you later.",
            "I'm busy at the moment."
        )
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val APPEARANCE = stringPreferencesKey("appearance_mode")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val INCOMING_CALLS = stringPreferencesKey("incoming_calls_mode")
        val SCREEN_UNKNOWN = stringPreferencesKey("screen_unknown_mode")
        val ANNOUNCE_CALLS = stringPreferencesKey("announce_calls_mode")
        val FILTER_UNKNOWN = booleanPreferencesKey("filter_unknown_callers")
        val FILTER_SPAM = booleanPreferencesKey("filter_spam")
        val TAP_RECENTS = booleanPreferencesKey("tap_recents_to_call")
        val HOLD_ASSIST = booleanPreferencesKey("hold_assist_detection")
        val LIVE_VOICEMAIL = booleanPreferencesKey("live_voicemail")
        val SHARE_NAME = booleanPreferencesKey("share_name_photo")

        // Glass Lab Optics
        val OPTICS_PRESET = stringPreferencesKey("optics_preset")
        val OPTICS_FROST = floatPreferencesKey("optics_frost")
        val OPTICS_BLUR = floatPreferencesKey("optics_blur_sigma")
        val OPTICS_REFRACTION = floatPreferencesKey("optics_refraction_depth")
        val OPTICS_DISPERSION = floatPreferencesKey("optics_dispersion")
        val OPTICS_SATURATION = floatPreferencesKey("optics_saturation")
        val OPTICS_INDEX = floatPreferencesKey("optics_refractive_index")
        val OPTICS_LIGHT = floatPreferencesKey("optics_lens_light")
        val OPTICS_DYNAMIC_TINT = booleanPreferencesKey("optics_dynamic_tint")
        val OPTICS_QUALITY = stringPreferencesKey("optics_render_quality")
        val OPTICS_RIM_GLOW = stringPreferencesKey("optics_rim_glow")

        // Lists
        val BLOCKED_NUMBERS = stringSetPreferencesKey("blocked_numbers")
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")
        val QUICK_RESPONSE_1 = stringPreferencesKey("quick_response_1")
        val QUICK_RESPONSE_2 = stringPreferencesKey("quick_response_2")
        val QUICK_RESPONSE_3 = stringPreferencesKey("quick_response_3")
        val APP_ICON_STYLE = stringPreferencesKey("app_icon_style")
        val CUSTOM_ICON_PATH = stringPreferencesKey("custom_icon_path")

        // Call Confirmation
        val CONFIRM_BEFORE_CALLING = booleanPreferencesKey("confirm_before_calling")
        val CONFIRM_COUNTDOWN_ENABLED = booleanPreferencesKey("confirm_countdown_enabled")
        val CONFIRM_COUNTDOWN_SECONDS = intPreferencesKey("confirm_countdown_seconds")
        val CONFIRM_SHOW_PHOTO = booleanPreferencesKey("confirm_show_photo")
        val CONFIRM_SHOW_NUMBER = booleanPreferencesKey("confirm_show_number")
        val CONFIRM_VIBRATION = booleanPreferencesKey("confirm_vibration")
        val CONFIRM_SOUND = booleanPreferencesKey("confirm_sound")
        val CONFIRM_TRANSPARENCY = floatPreferencesKey("confirm_transparency")
        val CONFIRM_BLUR = floatPreferencesKey("confirm_blur")
        val CONFIRM_CORNER_RADIUS = floatPreferencesKey("confirm_corner_radius")
        val CONFIRM_ANIM_SPEED = floatPreferencesKey("confirm_anim_speed")
        val CONFIRM_ACCENT_HEX = longPreferencesKey("confirm_accent_hex")

        // Sound Effects & Haptics
        val SOUND_MASTER = booleanPreferencesKey("sound_master_enabled")
        val SOUND_KEYPAD = booleanPreferencesKey("sound_keypad_enabled")
        val SOUND_BUTTON = booleanPreferencesKey("sound_button_enabled")
        val SOUND_SCREEN_TOUCH = booleanPreferencesKey("sound_screen_touch_enabled")
        val SOUND_NAVIGATION = booleanPreferencesKey("sound_navigation_enabled")
        val SOUND_INCALL = booleanPreferencesKey("sound_incall_enabled")
        val SOUND_HAPTICS = booleanPreferencesKey("sound_haptics_enabled")
        val SOUND_THEME = stringPreferencesKey("sound_theme")
        val SOUND_MASTER_VOL = floatPreferencesKey("sound_master_volume")
        val SOUND_KEYPAD_VOL = floatPreferencesKey("sound_keypad_volume")
        val SOUND_INCALL_VOL = floatPreferencesKey("sound_incall_volume")
        val SOUND_CUSTOM_KEYPAD_URI = stringPreferencesKey("sound_custom_keypad_uri")
        val SOUND_CUSTOM_KEYPAD_NAME = stringPreferencesKey("sound_custom_keypad_name")
        val SOUND_CUSTOM_BUTTON_URI = stringPreferencesKey("sound_custom_button_uri")
        val SOUND_CUSTOM_BUTTON_NAME = stringPreferencesKey("sound_custom_button_name")

        // Circular Touch Effects
        val TOUCH_ENABLED = booleanPreferencesKey("touch_effects_enabled")
        val TOUCH_STYLE = stringPreferencesKey("touch_effects_style")
        val TOUCH_COLOR = longPreferencesKey("touch_effects_color")
        val TOUCH_OPACITY = floatPreferencesKey("touch_effects_opacity")
        val TOUCH_SIZE_SCALE = floatPreferencesKey("touch_effects_size_scale")
        val TOUCH_DURATION_MS = intPreferencesKey("touch_effects_duration_ms")
        val TOUCH_PRESS_SCALE = floatPreferencesKey("touch_effects_press_scale")
        val TOUCH_HIGHLIGHT = floatPreferencesKey("touch_effects_highlight")
        val TOUCH_HAPTIC = booleanPreferencesKey("touch_effects_haptic")

        // Onboarding
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
    }

    val preferencesFlow: Flow<GlassPhonePreferences> = context.glassPhoneDataStore.data.map { prefs ->
        val optics = GlassOptics(
            preset = enumOrDefault(prefs[Keys.OPTICS_PRESET], GlassPreset.BALANCED),
            frost = prefs[Keys.OPTICS_FROST] ?: GlassDefaults.Balanced.frost,
            blurSigma = prefs[Keys.OPTICS_BLUR] ?: GlassDefaults.Balanced.blurSigma,
            refractionDepth = prefs[Keys.OPTICS_REFRACTION] ?: GlassDefaults.Balanced.refractionDepth,
            dispersion = prefs[Keys.OPTICS_DISPERSION] ?: GlassDefaults.Balanced.dispersion,
            saturation = prefs[Keys.OPTICS_SATURATION] ?: GlassDefaults.Balanced.saturation,
            refractiveIndex = prefs[Keys.OPTICS_INDEX] ?: GlassDefaults.Balanced.refractiveIndex,
            lensLight = prefs[Keys.OPTICS_LIGHT] ?: GlassDefaults.Balanced.lensLight,
            dynamicTint = prefs[Keys.OPTICS_DYNAMIC_TINT] ?: GlassDefaults.Balanced.dynamicTint,
            renderQuality = enumOrDefault(prefs[Keys.OPTICS_QUALITY], RenderQuality.MINIMAL),
            rimGlow = enumOrDefault(prefs[Keys.OPTICS_RIM_GLOW], RimGlow.SUBTLE)
        )

        val responses = listOf(
            prefs[Keys.QUICK_RESPONSE_1] ?: GlassPhonePreferences.DEFAULT_QUICK_RESPONSES[0],
            prefs[Keys.QUICK_RESPONSE_2] ?: GlassPhonePreferences.DEFAULT_QUICK_RESPONSES[1],
            prefs[Keys.QUICK_RESPONSE_3] ?: GlassPhonePreferences.DEFAULT_QUICK_RESPONSES[2]
        )

        val savedCountdown = prefs[Keys.CONFIRM_COUNTDOWN_SECONDS] ?: 10
        val validCountdown = if (savedCountdown in CallConfirmationSettings.ALLOWED_COUNTDOWN_SECONDS) savedCountdown else 10

        val callConfirmation = CallConfirmationSettings(
            confirmBeforeCalling = prefs[Keys.CONFIRM_BEFORE_CALLING] ?: true,
            enableCountdown = prefs[Keys.CONFIRM_COUNTDOWN_ENABLED] ?: false,
            countdownSeconds = validCountdown,
            showContactPicture = prefs[Keys.CONFIRM_SHOW_PHOTO] ?: true,
            showPhoneNumber = prefs[Keys.CONFIRM_SHOW_NUMBER] ?: true,
            confirmationVibration = prefs[Keys.CONFIRM_VIBRATION] ?: true,
            confirmationSound = prefs[Keys.CONFIRM_SOUND] ?: false,
            popupTransparency = (prefs[Keys.CONFIRM_TRANSPARENCY] ?: 0.88f).coerceIn(0.45f, 1.0f),
            popupBlurStrength = (prefs[Keys.CONFIRM_BLUR] ?: 16f).coerceIn(0f, 32f),
            popupCornerRadius = (prefs[Keys.CONFIRM_CORNER_RADIUS] ?: 32f).coerceIn(16f, 44f),
            popupAnimationSpeed = (prefs[Keys.CONFIRM_ANIM_SPEED] ?: 1.0f).coerceIn(0.5f, 1.8f),
            popupAccentHex = prefs[Keys.CONFIRM_ACCENT_HEX] ?: 0xFF087FDC
        )

        val soundSettings = SoundSettings(
            masterEnabled = prefs[Keys.SOUND_MASTER] ?: true,
            keypadEnabled = prefs[Keys.SOUND_KEYPAD] ?: true,
            buttonEnabled = prefs[Keys.SOUND_BUTTON] ?: true,
            screenTouchEnabled = prefs[Keys.SOUND_SCREEN_TOUCH] ?: false,
            navigationEnabled = prefs[Keys.SOUND_NAVIGATION] ?: true,
            inCallSoundsEnabled = prefs[Keys.SOUND_INCALL] ?: true,
            hapticsEnabled = prefs[Keys.SOUND_HAPTICS] ?: true,
            theme = enumOrDefault(prefs[Keys.SOUND_THEME], SoundTheme.GLASS_TAP),
            masterVolume = (prefs[Keys.SOUND_MASTER_VOL] ?: 0.65f).coerceIn(0f, 1f),
            keypadVolume = (prefs[Keys.SOUND_KEYPAD_VOL] ?: 0.70f).coerceIn(0f, 1f),
            inCallVolume = (prefs[Keys.SOUND_INCALL_VOL] ?: 0.55f).coerceIn(0f, 1f),
            customKeypadSoundUri = prefs[Keys.SOUND_CUSTOM_KEYPAD_URI],
            customKeypadSoundName = prefs[Keys.SOUND_CUSTOM_KEYPAD_NAME],
            customButtonSoundUri = prefs[Keys.SOUND_CUSTOM_BUTTON_URI],
            customButtonSoundName = prefs[Keys.SOUND_CUSTOM_BUTTON_NAME]
        )

        val touchEffects = TouchEffectSettings(
            enabled = prefs[Keys.TOUCH_ENABLED] ?: true,
            style = enumOrDefault(prefs[Keys.TOUCH_STYLE], TouchEffectStyle.LIQUID_GLASS_HIGHLIGHT),
            rippleColorHex = prefs[Keys.TOUCH_COLOR] ?: 0xFFFFFFFF,
            rippleOpacity = (prefs[Keys.TOUCH_OPACITY] ?: 0.28f).coerceIn(0.08f, 0.65f),
            rippleSizeScale = (prefs[Keys.TOUCH_SIZE_SCALE] ?: 1.0f).coerceIn(0.7f, 1.3f),
            animationDurationMs = (prefs[Keys.TOUCH_DURATION_MS] ?: 200).coerceIn(80, 420),
            pressScale = (prefs[Keys.TOUCH_PRESS_SCALE] ?: 0.95f).coerceIn(0.90f, 0.99f),
            highlightIntensity = (prefs[Keys.TOUCH_HIGHLIGHT] ?: 0.22f).coerceIn(0.05f, 0.55f),
            hapticFeedback = prefs[Keys.TOUCH_HAPTIC] ?: true
        )

        GlassPhonePreferences(
            appearanceMode = enumOrDefault(prefs[Keys.APPEARANCE], AppearanceMode.LIGHT),
            layoutMode = enumOrDefault(prefs[Keys.LAYOUT_MODE], LayoutMode.UNIFIED),
            incomingCallsMode = enumOrDefault(prefs[Keys.INCOMING_CALLS], IncomingCallPresentation.BANNER),
            screenUnknownMode = enumOrDefault(prefs[Keys.SCREEN_UNKNOWN], ScreenUnknownCallersMode.NEVER),
            announceCallsMode = enumOrDefault(prefs[Keys.ANNOUNCE_CALLS], AnnounceCallsMode.NEVER),
            filterUnknownCallers = prefs[Keys.FILTER_UNKNOWN] ?: false,
            filterSpam = prefs[Keys.FILTER_SPAM] ?: true,
            tapRecentsToCall = prefs[Keys.TAP_RECENTS] ?: true,
            holdAssistDetection = prefs[Keys.HOLD_ASSIST] ?: true,
            liveVoicemail = prefs[Keys.LIVE_VOICEMAIL] ?: true,
            shareNameAndPhoto = prefs[Keys.SHARE_NAME] ?: true,
            glassOptics = optics,
            blockedNumbers = prefs[Keys.BLOCKED_NUMBERS] ?: emptySet(),
            favoriteIds = prefs[Keys.FAVORITE_IDS] ?: emptySet(),
            quickResponses = responses,
            appIconStyle = enumOrDefault(prefs[Keys.APP_ICON_STYLE], AppIconStyle.LIQUID_BLUE),
            customIconPath = prefs[Keys.CUSTOM_ICON_PATH],
            callConfirmation = callConfirmation,
            soundSettings = soundSettings,
            touchEffects = touchEffects,
            onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false
        )
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.glassPhoneDataStore.edit { it[Keys.APPEARANCE] = mode.name }
    }

    suspend fun setLayoutMode(mode: LayoutMode) {
        context.glassPhoneDataStore.edit { it[Keys.LAYOUT_MODE] = mode.name }
    }

    suspend fun setIncomingCallsMode(mode: IncomingCallPresentation) {
        context.glassPhoneDataStore.edit { it[Keys.INCOMING_CALLS] = mode.name }
    }

    suspend fun setScreenUnknownMode(mode: ScreenUnknownCallersMode) {
        context.glassPhoneDataStore.edit { it[Keys.SCREEN_UNKNOWN] = mode.name }
    }

    suspend fun setAnnounceCallsMode(mode: AnnounceCallsMode) {
        context.glassPhoneDataStore.edit { it[Keys.ANNOUNCE_CALLS] = mode.name }
    }

    suspend fun setFilterUnknownCallers(enabled: Boolean) {
        context.glassPhoneDataStore.edit { it[Keys.FILTER_UNKNOWN] = enabled }
    }

    suspend fun setFilterSpam(enabled: Boolean) {
        context.glassPhoneDataStore.edit { it[Keys.FILTER_SPAM] = enabled }
    }

    suspend fun setTapRecentsToCall(enabled: Boolean) {
        context.glassPhoneDataStore.edit { it[Keys.TAP_RECENTS] = enabled }
    }

    suspend fun setHoldAssistDetection(enabled: Boolean) {
        context.glassPhoneDataStore.edit { it[Keys.HOLD_ASSIST] = enabled }
    }

    suspend fun setLiveVoicemail(enabled: Boolean) {
        context.glassPhoneDataStore.edit { it[Keys.LIVE_VOICEMAIL] = enabled }
    }

    suspend fun setShareNameAndPhoto(enabled: Boolean) {
        context.glassPhoneDataStore.edit { it[Keys.SHARE_NAME] = enabled }
    }

    suspend fun saveGlassOptics(optics: GlassOptics) {
        context.glassPhoneDataStore.edit { prefs ->
            prefs[Keys.OPTICS_PRESET] = optics.preset.name
            prefs[Keys.OPTICS_FROST] = optics.frost
            prefs[Keys.OPTICS_BLUR] = optics.blurSigma
            prefs[Keys.OPTICS_REFRACTION] = optics.refractionDepth
            prefs[Keys.OPTICS_DISPERSION] = optics.dispersion
            prefs[Keys.OPTICS_SATURATION] = optics.saturation
            prefs[Keys.OPTICS_INDEX] = optics.refractiveIndex
            prefs[Keys.OPTICS_LIGHT] = optics.lensLight
            prefs[Keys.OPTICS_DYNAMIC_TINT] = optics.dynamicTint
            prefs[Keys.OPTICS_QUALITY] = optics.renderQuality.name
            prefs[Keys.OPTICS_RIM_GLOW] = optics.rimGlow.name
        }
    }

    suspend fun saveCallConfirmation(settings: CallConfirmationSettings) {
        val validCountdown = if (settings.countdownSeconds in CallConfirmationSettings.ALLOWED_COUNTDOWN_SECONDS) {
            settings.countdownSeconds
        } else 10
        context.glassPhoneDataStore.edit { prefs ->
            prefs[Keys.CONFIRM_BEFORE_CALLING] = settings.confirmBeforeCalling
            prefs[Keys.CONFIRM_COUNTDOWN_ENABLED] = settings.enableCountdown
            prefs[Keys.CONFIRM_COUNTDOWN_SECONDS] = validCountdown
            prefs[Keys.CONFIRM_SHOW_PHOTO] = settings.showContactPicture
            prefs[Keys.CONFIRM_SHOW_NUMBER] = settings.showPhoneNumber
            prefs[Keys.CONFIRM_VIBRATION] = settings.confirmationVibration
            prefs[Keys.CONFIRM_SOUND] = settings.confirmationSound
            prefs[Keys.CONFIRM_TRANSPARENCY] = settings.popupTransparency.coerceIn(0.45f, 1.0f)
            prefs[Keys.CONFIRM_BLUR] = settings.popupBlurStrength.coerceIn(0f, 32f)
            prefs[Keys.CONFIRM_CORNER_RADIUS] = settings.popupCornerRadius.coerceIn(16f, 44f)
            prefs[Keys.CONFIRM_ANIM_SPEED] = settings.popupAnimationSpeed.coerceIn(0.5f, 1.8f)
            prefs[Keys.CONFIRM_ACCENT_HEX] = settings.popupAccentHex
        }
    }

    suspend fun resetCallConfirmationAppearance() {
        val defaults = CallConfirmationSettings()
        context.glassPhoneDataStore.edit { prefs ->
            prefs[Keys.CONFIRM_TRANSPARENCY] = defaults.popupTransparency
            prefs[Keys.CONFIRM_BLUR] = defaults.popupBlurStrength
            prefs[Keys.CONFIRM_CORNER_RADIUS] = defaults.popupCornerRadius
            prefs[Keys.CONFIRM_ANIM_SPEED] = defaults.popupAnimationSpeed
            prefs[Keys.CONFIRM_ACCENT_HEX] = defaults.popupAccentHex
        }
    }

    suspend fun saveSoundSettings(settings: SoundSettings) {
        context.glassPhoneDataStore.edit { prefs ->
            prefs[Keys.SOUND_MASTER] = settings.masterEnabled
            prefs[Keys.SOUND_KEYPAD] = settings.keypadEnabled
            prefs[Keys.SOUND_BUTTON] = settings.buttonEnabled
            prefs[Keys.SOUND_SCREEN_TOUCH] = settings.screenTouchEnabled
            prefs[Keys.SOUND_NAVIGATION] = settings.navigationEnabled
            prefs[Keys.SOUND_INCALL] = settings.inCallSoundsEnabled
            prefs[Keys.SOUND_HAPTICS] = settings.hapticsEnabled
            prefs[Keys.SOUND_THEME] = settings.theme.name
            prefs[Keys.SOUND_MASTER_VOL] = settings.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.SOUND_KEYPAD_VOL] = settings.keypadVolume.coerceIn(0f, 1f)
            prefs[Keys.SOUND_INCALL_VOL] = settings.inCallVolume.coerceIn(0f, 1f)
            if (settings.customKeypadSoundUri.isNullOrBlank()) {
                prefs.remove(Keys.SOUND_CUSTOM_KEYPAD_URI)
                prefs.remove(Keys.SOUND_CUSTOM_KEYPAD_NAME)
            } else {
                prefs[Keys.SOUND_CUSTOM_KEYPAD_URI] = settings.customKeypadSoundUri
                prefs[Keys.SOUND_CUSTOM_KEYPAD_NAME] = settings.customKeypadSoundName ?: "Custom"
            }
            if (settings.customButtonSoundUri.isNullOrBlank()) {
                prefs.remove(Keys.SOUND_CUSTOM_BUTTON_URI)
                prefs.remove(Keys.SOUND_CUSTOM_BUTTON_NAME)
            } else {
                prefs[Keys.SOUND_CUSTOM_BUTTON_URI] = settings.customButtonSoundUri
                prefs[Keys.SOUND_CUSTOM_BUTTON_NAME] = settings.customButtonSoundName ?: "Custom"
            }
        }
    }

    suspend fun resetSoundSettings() {
        saveSoundSettings(SoundSettings())
    }

    suspend fun saveTouchEffects(settings: TouchEffectSettings) {
        context.glassPhoneDataStore.edit { prefs ->
            prefs[Keys.TOUCH_ENABLED] = settings.enabled
            prefs[Keys.TOUCH_STYLE] = settings.style.name
            prefs[Keys.TOUCH_COLOR] = settings.rippleColorHex
            prefs[Keys.TOUCH_OPACITY] = settings.rippleOpacity.coerceIn(0.08f, 0.65f)
            prefs[Keys.TOUCH_SIZE_SCALE] = settings.rippleSizeScale.coerceIn(0.7f, 1.3f)
            prefs[Keys.TOUCH_DURATION_MS] = settings.animationDurationMs.coerceIn(80, 420)
            prefs[Keys.TOUCH_PRESS_SCALE] = settings.pressScale.coerceIn(0.90f, 0.99f)
            prefs[Keys.TOUCH_HIGHLIGHT] = settings.highlightIntensity.coerceIn(0.05f, 0.55f)
            prefs[Keys.TOUCH_HAPTIC] = settings.hapticFeedback
        }
    }

    suspend fun resetTouchEffects() {
        saveTouchEffects(TouchEffectSettings())
    }

    suspend fun setOnboardingDismissed(dismissed: Boolean) {
        context.glassPhoneDataStore.edit { it[Keys.ONBOARDING_DISMISSED] = dismissed }
    }

    suspend fun addBlockedNumber(number: String) {
        val cleaned = number.trim()
        if (cleaned.isEmpty()) return
        context.glassPhoneDataStore.edit { prefs ->
            val current = prefs[Keys.BLOCKED_NUMBERS] ?: emptySet()
            prefs[Keys.BLOCKED_NUMBERS] = current + cleaned
        }
    }

    suspend fun removeBlockedNumber(number: String) {
        context.glassPhoneDataStore.edit { prefs ->
            val current = prefs[Keys.BLOCKED_NUMBERS] ?: emptySet()
            prefs[Keys.BLOCKED_NUMBERS] = current - number
        }
    }

    suspend fun toggleFavorite(contactId: String) {
        context.glassPhoneDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_IDS] = if (contactId in current) current - contactId else current + contactId
        }
    }

    suspend fun saveQuickResponse(index: Int, message: String) {
        context.glassPhoneDataStore.edit { prefs ->
            when (index) {
                0 -> prefs[Keys.QUICK_RESPONSE_1] = message
                1 -> prefs[Keys.QUICK_RESPONSE_2] = message
                2 -> prefs[Keys.QUICK_RESPONSE_3] = message
            }
        }
    }

    suspend fun resetQuickResponses() {
        context.glassPhoneDataStore.edit { prefs ->
            prefs[Keys.QUICK_RESPONSE_1] = GlassPhonePreferences.DEFAULT_QUICK_RESPONSES[0]
            prefs[Keys.QUICK_RESPONSE_2] = GlassPhonePreferences.DEFAULT_QUICK_RESPONSES[1]
            prefs[Keys.QUICK_RESPONSE_3] = GlassPhonePreferences.DEFAULT_QUICK_RESPONSES[2]
        }
    }

    suspend fun setAppIconStyle(style: AppIconStyle) {
        context.glassPhoneDataStore.edit { it[Keys.APP_ICON_STYLE] = style.name }
    }

    suspend fun setCustomIconPath(path: String?) {
        context.glassPhoneDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_ICON_PATH)
            } else {
                prefs[Keys.CUSTOM_ICON_PATH] = path
                prefs[Keys.APP_ICON_STYLE] = AppIconStyle.CUSTOM_IMAGE.name
            }
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw == null) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
