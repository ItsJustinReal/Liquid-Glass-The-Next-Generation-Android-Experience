package com.example.data.calls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.text.format.DateUtils
import androidx.core.content.ContextCompat
import com.example.data.contacts.ContactsRepository
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CallLogRepository(private val context: Context) {

    fun hasReadCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadDeviceCallLog(limit: Int = 100): List<CallLogEntry> = withContext(Dispatchers.IO) {
        if (!hasReadCallLogPermission()) return@withContext emptyList()
        val entries = mutableListOf<CallLogEntry>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION
        )

        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val id = cursor.getString(idIdx) ?: continue
                    val cachedName = cursor.getString(nameIdx)?.trim()
                    val number = cursor.getString(numIdx)?.trim().orEmpty()
                    val type = cursor.getInt(typeIdx)
                    val dateMs = cursor.getLong(dateIdx)
                    val durationSec = cursor.getLong(durIdx)

                    val direction = when (type) {
                        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                        CallLog.Calls.VOICEMAIL_TYPE -> CallDirection.VOICEMAIL
                        else -> CallDirection.INCOMING
                    }
                    val displayName = if (!cachedName.isNullOrBlank()) cachedName else number.ifBlank { "Unknown" }
                    val isUnknown = cachedName.isNullOrBlank()
                    val relative = DateUtils.getRelativeTimeSpanString(
                        dateMs,
                        System.currentTimeMillis(),
                        DateUtils.DAY_IN_MILLIS,
                        DateUtils.FORMAT_ABBREV_RELATIVE
                    ).toString()

                    val colorHex = ContactsRepository.AVATAR_COLORS[
                        kotlin.math.abs(displayName.hashCode()) % ContactsRepository.AVATAR_COLORS.size
                    ]

                    entries.add(
                        CallLogEntry(
                            id = id,
                            displayName = displayName,
                            phoneNumber = number,
                            direction = direction,
                            timestampLabel = relative,
                            durationLabel = if (durationSec > 0) "${durationSec}s" else "",
                            typeLabel = if (isUnknown) "Unknown" else "mobile",
                            isUnknownCaller = isUnknown,
                            isSpam = false,
                            avatarColorHex = colorHex,
                            isSample = false
                        )
                    )
                    count++
                }
            }
        }
        entries
    }
}
