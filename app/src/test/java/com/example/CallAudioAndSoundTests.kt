package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.audio.LocalSoundPlayer
import com.example.core.audio.SoundEffectsManager
import com.example.core.audio.SoundEvent
import com.example.core.audio.SoundSettings
import com.example.core.audio.SoundTheme
import com.example.core.design.AppearanceMode
import com.example.core.design.GlassPhoneTheme
import com.example.core.glass.GlassDefaults
import com.example.core.ui.CircularGlassButton
import com.example.core.ui.LocalTouchEffectSettings
import com.example.core.ui.TouchEffectSettings
import com.example.core.ui.TouchEffectStyle
import com.example.data.preferences.PreferencesRepository
import com.example.telecom.AudioRouteOption
import com.example.telecom.CallStateRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CallAudioAndSoundTests {

    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun tearDown() {
        CallStateRepository.setServiceConnected(false)
        CallStateRepository.resetToIdle()
    }

    @Test
    fun speakerToggleTarget_respectsBluetoothThenHeadsetThenEarpiece() {
        // Turning Speaker ON when supported
        assertEquals(
            AudioRouteOption.SPEAKER,
            CallStateRepository.computeSpeakerToggleTarget(
                currentRoute = AudioRouteOption.EARPIECE,
                supportedRoutes = setOf(AudioRouteOption.EARPIECE, AudioRouteOption.SPEAKER)
            )
        )
        // Turning Speaker ON when unavailable returns null
        assertNull(
            CallStateRepository.computeSpeakerToggleTarget(
                currentRoute = AudioRouteOption.EARPIECE,
                supportedRoutes = setOf(AudioRouteOption.EARPIECE)
            )
        )
        // Turning Speaker OFF prefers Bluetooth over Wired Headset and Earpiece
        assertEquals(
            AudioRouteOption.BLUETOOTH,
            CallStateRepository.computeSpeakerToggleTarget(
                currentRoute = AudioRouteOption.SPEAKER,
                supportedRoutes = setOf(
                    AudioRouteOption.SPEAKER,
                    AudioRouteOption.BLUETOOTH,
                    AudioRouteOption.WIRED_HEADSET,
                    AudioRouteOption.EARPIECE
                )
            )
        )
        // Turning Speaker OFF prefers Wired Headset over Earpiece when Bluetooth absent
        assertEquals(
            AudioRouteOption.WIRED_HEADSET,
            CallStateRepository.computeSpeakerToggleTarget(
                currentRoute = AudioRouteOption.SPEAKER,
                supportedRoutes = setOf(
                    AudioRouteOption.SPEAKER,
                    AudioRouteOption.WIRED_HEADSET,
                    AudioRouteOption.EARPIECE
                )
            )
        )
        // Turning Speaker OFF falls back to Earpiece
        assertEquals(
            AudioRouteOption.EARPIECE,
            CallStateRepository.computeSpeakerToggleTarget(
                currentRoute = AudioRouteOption.SPEAKER,
                supportedRoutes = setOf(AudioRouteOption.SPEAKER, AudioRouteOption.EARPIECE)
            )
        )
    }

    @Test
    fun audioSnapshot_neverFakesLocalStateWhilePendingAndClearsOnTelecomCallback() {
        CallStateRepository.resetToIdle()
        CallStateRepository.setServiceConnected(true)
        assertTrue(CallStateRepository.callState.value.isTelecomServiceConnected)

        // Setting route/mute pending must NOT flip confirmed route or mute prematurely
        CallStateRepository.setAudioRoutePending(true)
        CallStateRepository.setMutePending(true)
        val pending = CallStateRepository.callState.value
        assertEquals(AudioRouteOption.EARPIECE, pending.audioRoute)
        assertFalse(pending.isMuted)
        assertTrue(pending.isAudioRouteChanging)
        assertTrue(pending.isMuteChanging)

        // Confirmed Telecom callback updates truth and clears pending flags
        CallStateRepository.updateAudioSnapshot(
            route = AudioRouteOption.SPEAKER,
            endpointName = "Speaker",
            supportedRoutes = setOf(AudioRouteOption.EARPIECE, AudioRouteOption.SPEAKER),
            isMuted = true
        )
        val confirmed = CallStateRepository.callState.value
        assertTrue(confirmed.isSpeakerActive)
        assertTrue(confirmed.isMuted)
        assertFalse(confirmed.isAudioRouteChanging)
        assertFalse(confirmed.isMuteChanging)
        assertEquals("Speaker", confirmed.audioEndpointName)

        // Disconnecting service clears pending flags cleanly
        CallStateRepository.setAudioRoutePending(true)
        CallStateRepository.setMutePending(true)
        CallStateRepository.setServiceConnected(false)
        val disconnected = CallStateRepository.callState.value
        assertFalse(disconnected.isTelecomServiceConnected)
        assertFalse(disconnected.isAudioRouteChanging)
        assertFalse(disconnected.isMuteChanging)
    }

    @Test
    fun resetToIdle_preservesTelecomServiceConnectionState() {
        CallStateRepository.setServiceConnected(true)
        CallStateRepository.updateAudioSnapshot(route = AudioRouteOption.SPEAKER, isMuted = true)
        CallStateRepository.resetToIdle()
        val after = CallStateRepository.callState.value
        assertTrue(after.isTelecomServiceConnected)
        assertEquals(AudioRouteOption.EARPIECE, after.audioRoute)
        assertFalse(after.isMuted)
    }

    @Test
    fun soundSettings_handlesSilentMasterLiveCallAndVolumes() {
        val silent = SoundSettings(theme = SoundTheme.SILENT)
        assertFalse(silent.shouldPlay(SoundEvent.BUTTON))
        assertFalse(silent.shouldPlay(SoundEvent.KEYPAD))

        val masterOff = SoundSettings(masterEnabled = false, theme = SoundTheme.GLASS_TAP)
        assertFalse(masterOff.shouldPlay(SoundEvent.BUTTON))
        assertFalse(masterOff.shouldPlay(SoundEvent.NAVIGATION))

        val active = SoundSettings(
            masterEnabled = true,
            keypadEnabled = true,
            buttonEnabled = true,
            screenTouchEnabled = false,
            inCallSoundsEnabled = true,
            theme = SoundTheme.GLASS_TAP,
            masterVolume = 0.8f,
            keypadVolume = 0.5f,
            inCallVolume = 0.25f
        )
        assertTrue(active.shouldPlay(SoundEvent.KEYPAD, isLiveTelecomCall = false))
        // Live Telecom call suppresses local keypad tone so DTMF is never duplicated
        assertFalse(active.shouldPlay(SoundEvent.KEYPAD, isLiveTelecomCall = true))
        assertFalse(active.shouldPlay(SoundEvent.SCREEN_TOUCH, isLiveTelecomCall = false))
        assertTrue(active.shouldPlay(SoundEvent.SPEAKER_TOGGLE, isLiveTelecomCall = true))

        assertEquals(0.4f, active.effectiveVolume(SoundEvent.KEYPAD), 0.001f)
        assertEquals(0.2f, active.effectiveVolume(SoundEvent.SPEAKER_TOGGLE), 0.001f)
        assertEquals(0.8f, active.effectiveVolume(SoundEvent.BUTTON), 0.001f)
    }

    @Test
    fun soundAndTouchPreferences_persistAndResetInDataStore() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)

        val customSound = SoundSettings(
            masterEnabled = false,
            keypadEnabled = false,
            buttonEnabled = true,
            screenTouchEnabled = true,
            navigationEnabled = false,
            inCallSoundsEnabled = false,
            hapticsEnabled = false,
            theme = SoundTheme.BUBBLE,
            masterVolume = 0.42f,
            keypadVolume = 0.35f,
            inCallVolume = 0.28f,
            customKeypadSoundUri = "content://example.provider/click.wav",
            customKeypadSoundName = "click.wav"
        )
        repo.saveSoundSettings(customSound)
        val loadedSound = repo.preferencesFlow.first().soundSettings
        assertFalse(loadedSound.masterEnabled)
        assertEquals(SoundTheme.BUBBLE, loadedSound.theme)
        assertEquals(0.42f, loadedSound.masterVolume, 0.01f)
        assertEquals("click.wav", loadedSound.customKeypadSoundName)
        assertTrue(loadedSound.screenTouchEnabled)

        repo.resetSoundSettings()
        val resetSound = repo.preferencesFlow.first().soundSettings
        assertEquals(SoundSettings().theme, resetSound.theme)
        assertTrue(resetSound.masterEnabled)
        assertNull(resetSound.customKeypadSoundUri)

        val customTouch = TouchEffectSettings(
            enabled = true,
            style = TouchEffectStyle.ELASTIC_PRESS,
            rippleColorHex = 0xFF0A84FF,
            rippleOpacity = 0.48f,
            rippleSizeScale = 1.2f,
            animationDurationMs = 300,
            pressScale = 0.92f,
            highlightIntensity = 0.40f,
            hapticFeedback = false
        )
        repo.saveTouchEffects(customTouch)
        val loadedTouch = repo.preferencesFlow.first().touchEffects
        assertEquals(TouchEffectStyle.ELASTIC_PRESS, loadedTouch.style)
        assertEquals(0xFF0A84FF, loadedTouch.rippleColorHex)
        assertEquals(300, loadedTouch.animationDurationMs)
        assertFalse(loadedTouch.hapticFeedback)

        repo.resetTouchEffects()
        val resetTouch = repo.preferencesFlow.first().touchEffects
        assertEquals(TouchEffectSettings().style, resetTouch.style)
        assertTrue(resetTouch.hapticFeedback)
    }

    @Test
    fun soundEffectsManager_rejectsInvalidCustomUriSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = SoundEffectsManager(context)
        try {
            assertFalse(manager.isCustomUriReadable(null))
            assertFalse(manager.isCustomUriReadable(""))
            assertFalse(manager.isCustomUriReadable("content://nonexistent.invalid/missing.wav"))
        } finally {
            manager.release()
        }
    }

    @Test
    fun romanianLabels_matchRequestedTerminology() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(base.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ro"))
        }
        val ro = base.createConfigurationContext(config)

        assertEquals("Difuzor", ro.getString(R.string.call_speaker))
        assertEquals("Microfon oprit", ro.getString(R.string.call_muted))
        assertEquals("Sunet tastatură", ro.getString(R.string.sound_keypad_toggle))
        assertEquals("Sunet la atingere", ro.getString(R.string.sound_screen_touch_toggle))
        assertEquals("Sunete și vibrații", ro.getString(R.string.sound_settings_title))
        assertEquals("Undă circulară", ro.getString(R.string.touch_style_circular_ripple))
        assertEquals("Sunet personalizat", ro.getString(R.string.sound_custom_label))
        assertEquals("Previzualizare sunet", ro.getString(R.string.sound_preview_button))
        assertEquals("Volum sunete", ro.getString(R.string.sound_volume_master))
    }

    @Test
    fun circularGlassButton_handlesClicksAndEmitsSoundEvent() {
        var clicks = 0
        var lastEvent: SoundEvent? = null

        composeRule.setContent {
            GlassPhoneTheme(appearanceMode = AppearanceMode.LIGHT, glassOptics = GlassDefaults.Balanced) {
                CompositionLocalProvider(
                    LocalSoundPlayer provides { event -> lastEvent = event },
                    LocalTouchEffectSettings provides TouchEffectSettings(style = TouchEffectStyle.CIRCULAR_RIPPLE)
                ) {
                    CircularGlassButton(
                        size = 72.dp,
                        backgroundColor = Color.White,
                        soundEvent = SoundEvent.BUTTON,
                        modifier = Modifier.testTag("test_circular_button"),
                        onClick = { clicks++ }
                    ) {
                        Text("Tap")
                    }
                }
            }
        }

        composeRule.onNodeWithTag("test_circular_button")
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, clicks)
        assertEquals(SoundEvent.BUTTON, lastEvent)
    }
}
