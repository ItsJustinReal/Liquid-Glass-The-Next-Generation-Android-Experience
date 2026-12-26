package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.core.ui.MainTab
import com.example.feature.GlassPhoneViewModel
import com.example.telecom.CallNotificationHelper
import com.example.telecom.CallStateRepository
import com.example.telecom.TelecomHelper

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: GlassPhoneViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel = ViewModelProvider(this)[GlassPhoneViewModel::class.java]

        val shouldBypassBloom = handleIncomingOrDialIntent(intent)

        setContent {
            GlassPhoneApp(
                viewModel = viewModel,
                bypassOpeningAnimation = shouldBypassBloom
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingOrDialIntent(intent)
    }

    private fun handleIncomingOrDialIntent(intent: Intent?): Boolean {
        val isIncomingLaunch = intent?.getBooleanExtra(CallNotificationHelper.EXTRA_OPEN_INCOMING_CALL, false) == true ||
            CallStateRepository.callState.value.isInProgress

        if (isIncomingLaunch) {
            applyLockScreenVisibility()
            return true
        }

        val data = intent?.data ?: return false
        if (data.scheme == "tel") {
            val number = data.schemeSpecificPart.orEmpty().trim()
            if (number.isNotEmpty()) {
                viewModel.setDialedNumber(number)
                viewModel.selectTab(MainTab.KEYPAD)
                if (TelecomHelper.isEmergencyNumber(this, number)) {
                    viewModel.requestOutgoingCall(displayName = number, rawNumber = number)
                    return true
                }
            }
        }
        return false
    }

    private fun applyLockScreenVisibility() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }
}
