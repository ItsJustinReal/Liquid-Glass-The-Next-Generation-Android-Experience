package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class IncomingCallPresentation(val label: String) {
    BANNER("Banner"),
    FULL_SCREEN("Full Screen")
}

enum class ScreenUnknownCallersMode(val label: String) {
    ASK_REASON("Ask Reason for Calling"),
    SILENCE("Silence"),
    NEVER("Never")
}

enum class AnnounceCallsMode(val label: String) {
    ALWAYS("Always"),
    HEADPHONES_AND_CAR("Headphones & Car"),
    HEADPHONES_ONLY("Headphones Only"),
    NEVER("Never")
}

enum class CallFilter(val label: String) {
    CALLS("Calls"),
    MISSED("Missed"),
    VOICEMAIL("Voicemail"),
    UNKNOWN_CALLERS("Unknown Callers"),
    SPAM("Spam")
}

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    VOICEMAIL
}

@Immutable
data class ContactItem(
    val id: String,
    val firstName: String,
    val lastName: String,
    val company: String = "",
    val phoneNumber: String,
    val email: String = "",
    val notes: String = "",
    val avatarColorHex: Long = 0xFF3E5B74,
    val photoUri: String? = null,
    val isSample: Boolean = false
) {
    val displayName: String
        get() = listOf(firstName, lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { company.ifBlank { phoneNumber } }

    val initials: String
        get() {
            val f = firstName.firstOrNull()?.uppercaseChar()
            val l = lastName.firstOrNull()?.uppercaseChar()
            return when {
                f != null && l != null -> "$f$l"
                f != null -> "$f"
                phoneNumber.isNotBlank() -> phoneNumber.filter { it.isDigit() }.take(2).ifEmpty { "#" }
                else -> "?"
            }
        }

    val avatarColor: Color get() = Color(avatarColorHex)
}

@Immutable
data class CallLogEntry(
    val id: String,
    val displayName: String,
    val phoneNumber: String,
    val direction: CallDirection,
    val timestampLabel: String,
    val durationLabel: String = "",
    val typeLabel: String = "mobile",
    val isUnknownCaller: Boolean = false,
    val isSpam: Boolean = false,
    val avatarColorHex: Long = 0xFF284664,
    val isSample: Boolean = false
) {
    val initials: String
        get() {
            val words = displayName.trim().split(" ").filter { it.isNotBlank() }
            return when {
                displayName.startsWith("+") -> displayName.take(2)
                words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
                words.isNotEmpty() -> words[0].take(2).uppercase()
                else -> "#"
            }
        }

    val avatarColor: Color get() = Color(avatarColorHex)
}

@Immutable
data class BlockedNumberItem(
    val number: String,
    val label: String = ""
)

@Immutable
data class ActiveCallState(
    val callerName: String = "Alex Rivera",
    val phoneNumber: String = "+1 (555) 234-8910",
    val statusText: String = "calling...",
    val isConnected: Boolean = false,
    val isOnHold: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isRecordingDemo: Boolean = false,
    val elapsedSeconds: Int = 0,
    val isSimulation: Boolean = true
)
