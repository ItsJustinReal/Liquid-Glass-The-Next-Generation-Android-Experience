package com.example.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import com.example.data.preferences.PreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Public Android CallScreeningService supporting user-configured local blocked numbers
 * and unknown-caller silencing when the app holds the call screening role.
 */
@RequiresApi(Build.VERSION_CODES.N)
class GlassCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart.orEmpty().trim()
        val prefs = runBlocking {
            runCatching { PreferencesRepository(applicationContext).preferencesFlow.first() }.getOrNull()
        }

        val isBlocked = prefs?.blockedNumbers?.any { blocked ->
            normalizeDigits(blocked) == normalizeDigits(number) && normalizeDigits(number).isNotEmpty()
        } == true

        val response = if (isBlocked) {
            CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
                .build()
        } else {
            CallResponse.Builder().build()
        }

        respondToCall(callDetails, response)
    }

    private fun normalizeDigits(input: String): String = input.filter { it.isDigit() }
}
