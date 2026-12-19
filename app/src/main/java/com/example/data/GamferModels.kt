package com.example.data

const val WHEEL_MODE_CLASSIC = "CLASSIC"
const val WHEEL_MODE_SPICY_18 = "SPICY_18"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CoupleSpace(
    val id: String = "gamfer_couple",
    val coupleName: String = "Gamfer Aşkımız",
    val ownerName: String = "Ferhat",
    val partnerName: String = "Gamze",
    val startDateMillis: Long = System.currentTimeMillis() - 86_400_000L * 100,
    val activeRole: String = "OWNER",
    val ownerMood: String = "Aşık 😍",
    val ownerStatus: String = "Seni çok seviyorum",
    val partnerMood: String = "Mutlu 😊",
    val partnerStatus: String = "Hep aklımdasın",
    val pulseCount: Long = 0L,
    val lastPulseByName: String = "",
    val adminPin: String = "1402",
    val lastTouchEmoji: String = "💓",
    val lastTouchLabel: String = "",
    val lastTouchAtMillis: Long = 0L,
    val spicyWheelPinLocked: Boolean = false,
    val v2Seeded: Boolean = false,
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val appLockSalt: String = "",
    val ownerPasswordHash: String = "",
    val ownerPasswordSalt: String = "",
    val partnerPasswordHash: String = "",
    val partnerPasswordSalt: String = "",
    val loggedInRole: String = ""
)

data class WheelSlice(
    val id: String = "",
    val title: String = "",
    val category: String = "Ne Yiyelim?",
    val colorHex: String = "#E11D48",
    val emoji: String = "❤️",
    val weight: Long = 1L,
    val wheelMode: String = WHEEL_MODE_CLASSIC,
    val createdAtMillis: Long = 0L
)

data class SpinHistoryEntry(
    val id: String = "",
    val spunByName: String = "",
    val category: String = "",
    val resultTitle: String = "",
    val resultEmoji: String = "✨",
    val wheelMode: String = WHEEL_MODE_CLASSIC,
    val createdAtMillis: Long = 0L
)

data class LoveNote(
    val id: String = "",
    val authorName: String = "",
    val title: String = "",
    val content: String = "",
    val colorTag: String = "rose",
    val pinned: Boolean = false,
    val heartCount: Long = 0L,
    val createdAtMillis: Long = 0L
)

data class CoupleMemory(
    val id: String = "",
    val authorName: String = "",
    val title: String = "",
    val story: String = "",
    val location: String = "",
    val memoryDateMillis: Long = System.currentTimeMillis(),
    val moodTag: String = "Romantik",
    val favorite: Boolean = false,
    val photoPaths: List<String> = emptyList(),
    val createdAtMillis: Long = 0L
)

data class BucketItem(
    val id: String = "",
    val title: String = "",
    val category: String = "Gezi",
    val completed: Boolean = false,
    val completedByName: String = "",
    val createdAtMillis: Long = 0L
)

data class CountdownEvent(
    val id: String = "",
    val title: String = "",
    val targetDateMillis: Long = System.currentTimeMillis(),
    val emoji: String = "📅",
    val createdAtMillis: Long = 0L
)

data class CoupleQuestion(
    val id: String = "",
    val question: String = "",
    val ownerAnswer: String = "",
    val partnerAnswer: String = "",
    val createdAtMillis: Long = 0L
)

data class LoveJarNote(
    val id: String = "",
    val authorName: String = "",
    val message: String = "",
    val category: String = "İltifat",
    val openedCount: Long = 0L,
    val createdAtMillis: Long = 0L
)

data class ChatMessage(
    val id: String = "",
    val senderRole: String = "OWNER",
    val senderName: String = "",
    val text: String = "",
    val photoPath: String = "",
    val liked: Boolean = false,
    val createdAtMillis: Long = 0L
)

data class LocationLog(
    val id: String = "",
    val userName: String = "",
    val activeRole: String = "OWNER",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val provider: String = "",
    val addressLabel: String = "",
    val recordedAtMillis: Long = 0L,
    val speedMps: Float = 0f,
    val bearingDeg: Float = 0f
)

data class StepLog(
    val id: String = "",
    val dateKey: String = "",
    val userName: String = "",
    val activeRole: String = "OWNER",
    val stepCount: Long = 0L,
    val sensorType: String = "STEP_COUNTER",
    val updatedAtMillis: Long = 0L
)

data class StepMinuteLog(
    val id: String = "",
    val dateKey: String = "",
    val minuteKey: String = "",
    val minuteStartMillis: Long = 0L,
    val userName: String = "",
    val activeRole: String = "OWNER",
    val stepCount: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class CoupleBundle(
    val couple: CoupleSpace? = null,
    val wheelSlices: List<WheelSlice> = emptyList(),
    val spinHistory: List<SpinHistoryEntry> = emptyList(),
    val notes: List<LoveNote> = emptyList(),
    val memories: List<CoupleMemory> = emptyList(),
    val bucketItems: List<BucketItem> = emptyList(),
    val countdowns: List<CountdownEvent> = emptyList(),
    val questions: List<CoupleQuestion> = emptyList(),
    val jarNotes: List<LoveJarNote> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val locationLogs: List<LocationLog> = emptyList(),
    val stepLogs: List<StepLog> = emptyList(),
    val stepMinuteLogs: List<StepMinuteLog> = emptyList()
)
