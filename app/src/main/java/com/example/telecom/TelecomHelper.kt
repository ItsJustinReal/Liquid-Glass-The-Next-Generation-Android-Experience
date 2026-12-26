package com.example.telecom

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

sealed interface CallLaunchResult {
    data object PlacedViaTelecom : CallLaunchResult
    data object OpenedSystemDialer : CallLaunchResult
    data object InvalidNumber : CallLaunchResult
    data object NoTelephonyHardware : CallLaunchResult
    data object NoActiveSim : CallLaunchResult
    data object AirplaneModeOn : CallLaunchResult
    data object MissingCallPermission : CallLaunchResult
    data class Error(val message: String) : CallLaunchResult
}

object TelecomHelper {

    private val COMMON_EMERGENCY_NUMBERS = setOf("112", "911", "999", "000", "08", "110", "119")

    fun isDefaultDialer(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
            } else {
                val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                telecomManager?.defaultDialerPackage == context.packageName
            }
        } catch (_: Exception) {
            false
        }
    }

    fun hasCallPhonePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasTelephonyHardware(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    }

    fun isAirplaneModeOn(context: Context): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)
    }

    fun hasSimReady(context: Context): Boolean {
        return runCatching {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            tm?.simState == TelephonyManager.SIM_STATE_READY
        }.getOrDefault(false)
    }

    fun isSimExplicitlyAbsent(context: Context): Boolean {
        return runCatching {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            tm?.simState == TelephonyManager.SIM_STATE_ABSENT
        }.getOrDefault(false)
    }

    fun sanitizeDialNumber(rawNumber: String): String {
        return rawNumber.trim().filter { it.isDigit() || it == '+' || it == '*' || it == '#' || it == ',' || it == ';' }
    }

    fun isValidDialNumber(rawNumber: String): Boolean {
        val sanitized = sanitizeDialNumber(rawNumber)
        if (sanitized.isEmpty()) return false
        return sanitized.any { it.isDigit() || it == '*' || it == '#' }
    }

    @Suppress("DEPRECATION")
    fun isEmergencyNumber(context: Context, rawNumber: String): Boolean {
        val normalized = rawNumber.filter { it.isDigit() }
        if (normalized.isEmpty()) return false
        if (normalized in COMMON_EMERGENCY_NUMBERS) return true
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                tm?.isEmergencyNumber(normalized) == true
            } else {
                PhoneNumberUtils.isEmergencyNumber(normalized)
            }
        } catch (_: Exception) {
            normalized in COMMON_EMERGENCY_NUMBERS
        }
    }

    fun createRequestDefaultDialerIntent(context: Context): Intent? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                } else null
            } else {
                Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                    putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun placeRealCall(context: Context, rawNumber: String): CallLaunchResult {
        val cleaned = sanitizeDialNumber(rawNumber)
        if (!isValidDialNumber(cleaned)) {
            return CallLaunchResult.InvalidNumber
        }

        val isEmergency = isEmergencyNumber(context, cleaned)
        // Never block emergency numbers behind airplane-mode or SIM checks; hand directly to system dialer/Telecom.
        if (isEmergency) {
            return if (launchDialIntent(context, cleaned)) {
                CallLaunchResult.OpenedSystemDialer
            } else {
                CallLaunchResult.Error("Unable to open emergency dialer.")
            }
        }

        if (!hasTelephonyHardware(context)) {
            return if (launchDialIntent(context, cleaned)) {
                CallLaunchResult.OpenedSystemDialer
            } else {
                CallLaunchResult.NoTelephonyHardware
            }
        }

        if (isAirplaneModeOn(context)) {
            return CallLaunchResult.AirplaneModeOn
        }

        if (isSimExplicitlyAbsent(context)) {
            return CallLaunchResult.NoActiveSim
        }

        val uri = Uri.fromParts("tel", cleaned, null)
        val hasPerm = hasCallPhonePermission(context)
        val defaultDialer = isDefaultDialer(context)

        // When holding default dialer role + CALL_PHONE permission, place the genuine cellular call via TelecomManager.
        if (defaultDialer && hasPerm) {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            if (telecomManager != null) {
                return try {
                    telecomManager.placeCall(uri, Bundle())
                    CallLaunchResult.PlacedViaTelecom
                } catch (se: SecurityException) {
                    if (launchDialIntent(context, cleaned)) CallLaunchResult.OpenedSystemDialer
                    else CallLaunchResult.MissingCallPermission
                } catch (ex: Exception) {
                    CallLaunchResult.Error(ex.message ?: "Call failed to start.")
                }
            }
        }

        // If CALL_PHONE is granted even when not default dialer, Android places the real call via system phone app.
        if (hasPerm) {
            val callIntent = Intent(Intent.ACTION_CALL, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val started = runCatching {
                context.startActivity(callIntent)
                true
            }.getOrDefault(false)
            if (started) return CallLaunchResult.PlacedViaTelecom
        }

        // Graceful fallback: open system dialer pre-filled with the real number (requires zero dangerous permissions).
        return if (launchDialIntent(context, cleaned)) {
            CallLaunchResult.OpenedSystemDialer
        } else {
            CallLaunchResult.MissingCallPermission
        }
    }

    fun launchDialIntent(context: Context, rawNumber: String): Boolean {
        val cleaned = sanitizeDialNumber(rawNumber)
        if (!isValidDialNumber(cleaned)) return false
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", cleaned, null)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
