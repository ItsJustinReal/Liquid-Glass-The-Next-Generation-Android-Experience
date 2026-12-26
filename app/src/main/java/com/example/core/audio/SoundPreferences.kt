package com.example.core.audio

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class SoundTheme(val label: String) {
    DEFAULT("Default"),
    SOFT_CLICK("Soft Click"),
    GLASS_TAP("Glass Tap"),
    DIGITAL("Digital"),
    BUBBLE("Bubble"),
    MINIMAL("Minimal"),
    SILENT("Silent")
}

enum class SoundEvent {
    KEYPAD,
    BUTTON,
    SCREEN_TOUCH,
    NAVIGATION,
    CONFIRM_CALL,
    CANCEL_CALL,
    SPEAKER_TOGGLE,
    MUTE_TOGGLE,
    KEYPAD_OPEN,
    KEYPAD_CLOSE,
    MENU_OPEN,
    MENU_CLOSE
}

@Immutable
data class SoundSettings(
    val masterEnabled: Boolean = true,
    val keypadEnabled: Boolean = true,
    val buttonEnabled: Boolean = true,
    val screenTouchEnabled: Boolean = false,
    val navigationEnabled: Boolean = true,
    val inCallSoundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val theme: SoundTheme = SoundTheme.GLASS_TAP,
    val masterVolume: Float = 0.65f,
    val keypadVolume: Float = 0.70f,
    val inCallVolume: Float = 0.55f,
    val customKeypadSoundUri: String? = null,
    val customKeypadSoundName: String? = null,
    val customButtonSoundUri: String? = null,
    val customButtonSoundName: String? = null
) {
    fun shouldPlay(event: SoundEvent, isLiveTelecomCall: Boolean = false): Boolean {
        if (!masterEnabled || theme == SoundTheme.SILENT) return false
        if (effectiveVolume(event) <= 0.001f) return false

        // Keep local keypad UI tone separate from live Telecom DTMF to avoid duplicate tones
        if (isLiveTelecomCall && event == SoundEvent.KEYPAD) return false

        return when (event) {
            SoundEvent.KEYPAD -> keypadEnabled
            SoundEvent.BUTTON, SoundEvent.SCREEN_TOUCH -> {
                if (event == SoundEvent.BUTTON) buttonEnabled else screenTouchEnabled
            }
            SoundEvent.NAVIGATION, SoundEvent.MENU_OPEN, SoundEvent.MENU_CLOSE -> navigationEnabled
            SoundEvent.CONFIRM_CALL, SoundEvent.CANCEL_CALL -> buttonEnabled
            SoundEvent.SPEAKER_TOGGLE,
            SoundEvent.MUTE_TOGGLE,
            SoundEvent.KEYPAD_OPEN,
            SoundEvent.KEYPAD_CLOSE -> inCallSoundsEnabled
        }
    }

    fun effectiveVolume(event: SoundEvent): Float {
        val base = masterVolume.coerceIn(0f, 1f)
        val multiplier = when (event) {
            SoundEvent.KEYPAD -> keypadVolume.coerceIn(0f, 1f)
            SoundEvent.SPEAKER_TOGGLE,
            SoundEvent.MUTE_TOGGLE,
            SoundEvent.KEYPAD_OPEN,
            SoundEvent.KEYPAD_CLOSE -> inCallVolume.coerceIn(0f, 1f)
            else -> 1f
        }
        return (base * multiplier).coerceIn(0f, 1f)
    }
}

val LocalSoundPlayer = staticCompositionLocalOf<(SoundEvent) -> Unit> { {} }
val LocalSoundSettings = staticCompositionLocalOf { SoundSettings() }
