package com.example

import android.content.Context
import android.content.res.Configuration
import android.telecom.Call
import android.telecom.DisconnectCause
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.PendingCallRequest
import com.example.core.ui.shouldAutoCancelCountdown
import com.example.data.preferences.CallConfirmationSettings
import com.example.data.preferences.PreferencesRepository
import com.example.telecom.CallStateRepository
import com.example.telecom.DisconnectReasonType
import com.example.telecom.RealCallPhase
import com.example.telecom.TelecomHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CallFlowTests {

    @Test
    fun `default confirmation settings keep confirmation ON and countdown OFF`() {
        val defaults = CallConfirmationSettings()
        assertTrue(defaults.confirmBeforeCalling)
        assertFalse(defaults.enableCountdown)
        assertTrue(defaults.countdownSeconds in CallConfirmationSettings.ALLOWED_COUNTDOWN_SECONDS)
    }

    @Test
    fun `countdown helper only triggers cancellation when enabled and expired`() {
        assertFalse(shouldAutoCancelCountdown(enableCountdown = false, remainingSeconds = 0))
        assertFalse(shouldAutoCancelCountdown(enableCountdown = true, remainingSeconds = 5))
        assertFalse(shouldAutoCancelCountdown(enableCountdown = true, remainingSeconds = 1))
        assertTrue(shouldAutoCancelCountdown(enableCountdown = true, remainingSeconds = 0))
    }

    @Test
    fun `emergency numbers bypass normal confirmation checks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(TelecomHelper.isEmergencyNumber(context, "112"))
        assertTrue(TelecomHelper.isEmergencyNumber(context, "911"))
        assertTrue(TelecomHelper.isEmergencyNumber(context, "999"))
        assertTrue(TelecomHelper.isEmergencyNumber(context, "000"))
        assertFalse(TelecomHelper.isEmergencyNumber(context, "+40712345678"))
        assertFalse(TelecomHelper.isEmergencyNumber(context, ""))
    }

    @Test
    fun `dial number sanitization and validation handles invalid input`() {
        assertEquals("+40712345678", TelecomHelper.sanitizeDialNumber("+40 (712) 345-678"))
        assertTrue(TelecomHelper.isValidDialNumber("+40712345678"))
        assertTrue(TelecomHelper.isValidDialNumber("*#06#"))
        assertFalse(TelecomHelper.isValidDialNumber(""))
        assertFalse(TelecomHelper.isValidDialNumber("   ---  "))
    }

    @Test
    fun `telecom state mapping covers full lifecycle`() {
        assertEquals(RealCallPhase.NEW, CallStateRepository.mapTelecomState(Call.STATE_NEW))
        assertEquals(RealCallPhase.CONNECTING, CallStateRepository.mapTelecomState(Call.STATE_CONNECTING))
        assertEquals(RealCallPhase.DIALING, CallStateRepository.mapTelecomState(Call.STATE_DIALING))
        assertEquals(RealCallPhase.RINGING, CallStateRepository.mapTelecomState(Call.STATE_RINGING))
        assertEquals(RealCallPhase.ACTIVE, CallStateRepository.mapTelecomState(Call.STATE_ACTIVE))
        assertEquals(RealCallPhase.HOLDING, CallStateRepository.mapTelecomState(Call.STATE_HOLDING))
        assertEquals(RealCallPhase.DISCONNECTING, CallStateRepository.mapTelecomState(Call.STATE_DISCONNECTING))
        assertEquals(RealCallPhase.DISCONNECTED, CallStateRepository.mapTelecomState(Call.STATE_DISCONNECTED))
    }

    @Test
    fun `pending call request computes crisp initials`() {
        assertEquals("AP", PendingCallRequest("Alexandru Popescu", "+40712345678").initials)
        assertEquals("MA", PendingCallRequest("Maria", "+40712345678").initials)
        assertEquals("40", PendingCallRequest("", "+40712345678").initials)
    }

    @Test
    fun `confirmation settings persist cleanly in DataStore`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val custom = CallConfirmationSettings(
            confirmBeforeCalling = false,
            enableCountdown = true,
            countdownSeconds = 15,
            showContactPicture = false,
            showPhoneNumber = true,
            confirmationVibration = false,
            confirmationSound = true,
            popupTransparency = 0.72f,
            popupBlurStrength = 22f,
            popupCornerRadius = 28f,
            popupAnimationSpeed = 1.4f,
            popupAccentHex = 0xFF28CD41
        )
        repo.saveCallConfirmation(custom)
        val saved = repo.preferencesFlow.first().callConfirmation
        assertEquals(false, saved.confirmBeforeCalling)
        assertEquals(true, saved.enableCountdown)
        assertEquals(15, saved.countdownSeconds)
        assertEquals(false, saved.showContactPicture)
        assertEquals(true, saved.confirmationSound)
        assertEquals(22f, saved.popupBlurStrength, 0.01f)
        assertEquals(28f, saved.popupCornerRadius, 0.01f)
        assertEquals(0xFF28CD41, saved.popupAccentHex)

        repo.resetCallConfirmationAppearance()
        val reset = repo.preferencesFlow.first().callConfirmation
        assertEquals(CallConfirmationSettings().popupTransparency, reset.popupTransparency, 0.01f)
        assertEquals(CallConfirmationSettings().popupAccentHex, reset.popupAccentHex)
    }

    @Test
    fun `disconnect cause mapping produces accurate statuses`() {
        assertEquals(DisconnectReasonType.BUSY, CallStateRepository.mapDisconnectCause(DisconnectCause.BUSY))
        assertEquals(DisconnectReasonType.REJECTED, CallStateRepository.mapDisconnectCause(DisconnectCause.REJECTED))
        assertEquals(DisconnectReasonType.FAILED, CallStateRepository.mapDisconnectCause(DisconnectCause.ERROR))
        assertEquals(DisconnectReasonType.ENDED, CallStateRepository.mapDisconnectCause(DisconnectCause.LOCAL))
        assertEquals(DisconnectReasonType.ENDED, CallStateRepository.mapDisconnectCause(DisconnectCause.REMOTE))
        assertEquals(DisconnectReasonType.DISCONNECTED, CallStateRepository.mapDisconnectCause(DisconnectCause.UNKNOWN))
    }

    @Test
    fun `call confirmation prompt and disconnect states are localized in EN, RO, RU, and UK`() {
        val base = ApplicationProvider.getApplicationContext<Context>()

        fun localized(lang: String, resId: Int): String {
            val config = Configuration(base.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(lang))
            }
            return base.createConfigurationContext(config).getString(resId)
        }

        assertEquals("Do you want to call this person?", localized("en", R.string.confirm_call_message))
        assertEquals("Vrei să apelezi această persoană?", localized("ro", R.string.confirm_call_message))
        assertEquals("Вы хотите позвонить этому человеку?", localized("ru", R.string.confirm_call_message))
        assertEquals("Ви хочете зателефонувати цій людині?", localized("uk", R.string.confirm_call_message))

        assertEquals("Busy", localized("en", R.string.call_status_busy))
        assertEquals("Ocupat", localized("ro", R.string.call_status_busy))
        assertEquals("Занято", localized("ru", R.string.call_status_busy))
        assertEquals("Зайнято", localized("uk", R.string.call_status_busy))

        assertEquals("Call failed", localized("en", R.string.call_status_failed))
        assertEquals("Apel eșuat", localized("ro", R.string.call_status_failed))
        assertEquals("Ошибка вызова", localized("ru", R.string.call_status_failed))
        assertEquals("Помилка виклику", localized("uk", R.string.call_status_failed))
    }
}
