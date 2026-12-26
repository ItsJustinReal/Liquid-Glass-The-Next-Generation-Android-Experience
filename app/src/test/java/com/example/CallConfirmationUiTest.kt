package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.core.design.AppearanceMode
import com.example.core.design.GlassPhoneTheme
import com.example.core.glass.GlassDefaults
import com.example.core.ui.CallConfirmationDialogOverlay
import com.example.core.ui.PendingCallRequest
import com.example.data.preferences.CallConfirmationSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CallConfirmationUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cancelButton_dismissesWithoutCalling() {
        var canceledCount = 0
        var confirmedCount = 0

        composeRule.setContent {
            GlassPhoneTheme(appearanceMode = AppearanceMode.LIGHT, glassOptics = GlassDefaults.Balanced) {
                CallConfirmationDialogOverlay(
                    request = PendingCallRequest("Elena Ionescu", "+40712345678"),
                    settings = CallConfirmationSettings(confirmBeforeCalling = true, enableCountdown = false),
                    onCancel = { canceledCount++ },
                    onConfirmCall = { confirmedCount++ }
                )
            }
        }

        composeRule.onNodeWithTag("call_confirmation_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_call_cancel_button").performClick()

        assertEquals(1, canceledCount)
        assertEquals(0, confirmedCount)
    }

    @Test
    fun scrimTap_dismissesWithoutCalling() {
        var canceledCount = 0
        var confirmedCount = 0

        composeRule.setContent {
            GlassPhoneTheme(appearanceMode = AppearanceMode.DARK, glassOptics = GlassDefaults.Balanced) {
                CallConfirmationDialogOverlay(
                    request = PendingCallRequest("Mihai Pop", "+40722000111"),
                    settings = CallConfirmationSettings(confirmBeforeCalling = true),
                    onCancel = { canceledCount++ },
                    onConfirmCall = { confirmedCount++ }
                )
            }
        }

        composeRule.onNodeWithTag("call_confirmation_scrim")
            .performTouchInput {
                down(androidx.compose.ui.geometry.Offset(12f, 12f))
                up()
            }

        assertEquals(1, canceledCount)
        assertEquals(0, confirmedCount)
    }

    @Test
    fun callButton_confirmsExactlyOnceOnRepeatedClicks() {
        var confirmedCount = 0

        composeRule.setContent {
            GlassPhoneTheme(appearanceMode = AppearanceMode.LIGHT, glassOptics = GlassDefaults.Balanced) {
                CallConfirmationDialogOverlay(
                    request = PendingCallRequest("Ana Popa", "+40733111222"),
                    settings = CallConfirmationSettings(confirmBeforeCalling = true),
                    onCancel = {},
                    onConfirmCall = { confirmedCount++ }
                )
            }
        }

        val btn = composeRule.onNodeWithTag("confirm_call_confirm_button")
        btn.performClick()
        // Second click should be ignored because hasSubmitted is set immediately
        runCatching { btn.performClick() }

        assertEquals(1, confirmedCount)
    }
}
