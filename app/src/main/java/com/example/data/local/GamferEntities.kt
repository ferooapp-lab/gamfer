package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.BucketItem
import com.example.data.ChatMessage
import com.example.data.CountdownEvent
import com.example.data.CoupleMemory
import com.example.data.CoupleQuestion
import com.example.data.CoupleSpace
import com.example.data.LocationLog
import com.example.data.LoveJarNote
import com.example.data.LoveNote
import com.example.data.SpinHistoryEntry
import com.example.data.StepLog
import com.example.data.StepMinuteLog
import com.example.data.WHEEL_MODE_CLASSIC
import com.example.data.WheelSlice
import org.json.JSONArray

@Entity(tableName = "couple_profile")
data class CoupleSpaceEntity(
    @PrimaryKey val id: String = "gamfer_couple",
    val coupleName: String,
    val ownerName: String,
    val partnerName: String,
    val startDateMillis: Long,
    val activeRole: String,
    val ownerMood: String,
    val ownerStatus: String,
    val partnerMood: String,
    val partnerStatus: String,
    val pulseCount: Long,
    val lastPulseByName: String,
    val adminPin: String,
    val lastTouchEmoji: String = "💓",
    val lastTouchLabel: String = "",
    val lastTouchAtMillis: Long = 0L,
    val spicyWheelPinLocked: Boolean = false,
    val v2Seeded: Boolean = true,
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val appLockSalt: String = "",
    val ownerPasswordHash: String = "",
    val ownerPasswordSalt: String = "",
    val partnerPasswordHash: String = "",
    val partnerPasswordSalt: String = "",
    val loggedInRole: String = ""
)

@Entity(tableName = "wheel_slices")
data class WheelSliceEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val colorHex: String,
    val emoji: String,
    val weight: Long,
    val wheelMode: String = WHEEL_MODE_CLASSIC,
    val createdAtMillis: Long
)

@Entity(tableName = "spin_history")
data class SpinHistoryEntity(
    @PrimaryKey val id: String,
    val spunByName: String,
    val category: String,
    val resultTitle: String,
    val resultEmoji: String,
    val wheelMode: String = WHEEL_MODE_CLASSIC,
    val createdAtMillis: Long
)

@Entity(tableName = "love_notes")
data class LoveNoteEntity(
    @PrimaryKey val id: String,
    val authorName: String,
    val title: String,
    val content: String,
    val colorTag: String,
    val pinned: Boolean,
    val heartCount: Long,
    val createdAtMillis: Long
)

@Entity(tableName = "memories")
data class CoupleMemoryEntity(
    @PrimaryKey val id: String,
    val authorName: String,
    val title: String,
    val story: String,
    val location: String,
    val memoryDateMillis: Long,
    val moodTag: String,
    val favorite: Boolean,
    val photoPathsRaw: String = "[]",
    val createdAtMillis: Long
)

@Entity(tableName = "bucket_items")
data class BucketItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val completed: Boolean,
    val completedByName: String,
    val createdAtMillis: Long
)

@Entity(tableName = "countdowns")
data class CountdownEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetDateMillis: Long,
    val emoji: String,
    val createdAtMillis: Long
)

@Entity(tableName = "couple_questions")
data class CoupleQuestionEntity(
    @PrimaryKey val id: String,
    val question: String,
    val ownerAnswer: String,
    val partnerAnswer: String,
    val createdAtMillis: Long
)

@Entity(tableName = "love_jar_notes")
data class LoveJarNoteEntity(
    @PrimaryKey val id: String,
    val authorName: String,
    val message: String,
    val category: String,
    val openedCount: Long,
    val createdAtMillis: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val senderRole: String,
    val senderName: String,
    val text: String,
    val photoPath: String = "",
    val liked: Boolean = false,
    val createdAtMillis: Long
)

@Entity(tableName = "location_logs")
data class LocationLogEntity(
    @PrimaryKey val id: String,
    val userName: String,
    val activeRole: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val provider: String,
    val addressLabel: String,
    val recordedAtMillis: Long,
    val speedMps: Float = 0f,
    val bearingDeg: Float = 0f
)

@Entity(tableName = "step_logs")
data class StepLogEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val userName: String,
    val activeRole: String,
    val stepCount: Long,
    val sensorType: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "step_minute_logs")
data class StepMinuteLogEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val minuteKey: String,
    val minuteStartMillis: Long,
    val userName: String,
    val activeRole: String,
    val stepCount: Long,
    val updatedAtMillis: Long
)

fun encodePhotoPaths(paths: List<String>): String {
    val array = JSONArray()
    paths.filter { it.isNotBlank() }.forEach { array.put(it) }
    return array.toString()
}

fun decodePhotoPaths(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        List(array.length()) { idx -> array.optString(idx) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())
}

fun CoupleSpaceEntity.toDomain() = CoupleSpace(
    id = id,
    coupleName = coupleName,
    ownerName = ownerName,
    partnerName = partnerName,
    startDateMillis = startDateMillis,
    activeRole = activeRole,
    ownerMood = ownerMood,
    ownerStatus = ownerStatus,
    partnerMood = partnerMood,
    partnerStatus = partnerStatus,
    pulseCount = pulseCount,
    lastPulseByName = lastPulseByName,
    adminPin = adminPin,
    lastTouchEmoji = lastTouchEmoji,
    lastTouchLabel = lastTouchLabel,
    lastTouchAtMillis = lastTouchAtMillis,
    spicyWheelPinLocked = spicyWheelPinLocked,
    v2Seeded = v2Seeded,
    appLockEnabled = appLockEnabled,
    appLockPinHash = appLockPinHash,
    appLockSalt = appLockSalt,
    ownerPasswordHash = ownerPasswordHash,
    ownerPasswordSalt = ownerPasswordSalt,
    partnerPasswordHash = partnerPasswordHash,
    partnerPasswordSalt = partnerPasswordSalt,
    loggedInRole = loggedInRole
)

fun WheelSliceEntity.toDomain() = WheelSlice(
    id = id,
    title = title,
    category = category,
    colorHex = colorHex,
    emoji = emoji,
    weight = weight,
    wheelMode = wheelMode,
    createdAtMillis = createdAtMillis
)

fun SpinHistoryEntity.toDomain() = SpinHistoryEntry(
    id = id,
    spunByName = spunByName,
    category = category,
    resultTitle = resultTitle,
    resultEmoji = resultEmoji,
    wheelMode = wheelMode,
    createdAtMillis = createdAtMillis
)

fun LoveNoteEntity.toDomain() = LoveNote(
    id = id,
    authorName = authorName,
    title = title,
    content = content,
    colorTag = colorTag,
    pinned = pinned,
    heartCount = heartCount,
    createdAtMillis = createdAtMillis
)

fun CoupleMemoryEntity.toDomain() = CoupleMemory(
    id = id,
    authorName = authorName,
    title = title,
    story = story,
    location = location,
    memoryDateMillis = memoryDateMillis,
    moodTag = moodTag,
    favorite = favorite,
    photoPaths = decodePhotoPaths(photoPathsRaw),
    createdAtMillis = createdAtMillis
)

fun BucketItemEntity.toDomain() = BucketItem(
    id = id,
    title = title,
    category = category,
    completed = completed,
    completedByName = completedByName,
    createdAtMillis = createdAtMillis
)

fun CountdownEventEntity.toDomain() = CountdownEvent(
    id = id,
    title = title,
    targetDateMillis = targetDateMillis,
    emoji = emoji,
    createdAtMillis = createdAtMillis
)

fun CoupleQuestionEntity.toDomain() = CoupleQuestion(
    id = id,
    question = question,
    ownerAnswer = ownerAnswer,
    partnerAnswer = partnerAnswer,
    createdAtMillis = createdAtMillis
)

fun LoveJarNoteEntity.toDomain() = LoveJarNote(
    id = id,
    authorName = authorName,
    message = message,
    category = category,
    openedCount = openedCount,
    createdAtMillis = createdAtMillis
)

fun ChatMessageEntity.toDomain() = ChatMessage(
    id = id,
    senderRole = senderRole,
    senderName = senderName,
    text = text,
    photoPath = photoPath,
    liked = liked,
    createdAtMillis = createdAtMillis
)

fun LocationLogEntity.toDomain() = LocationLog(
    id = id,
    userName = userName,
    activeRole = activeRole,
    latitude = latitude,
    longitude = longitude,
    accuracyMeters = accuracyMeters,
    provider = provider,
    addressLabel = addressLabel,
    recordedAtMillis = recordedAtMillis,
    speedMps = speedMps,
    bearingDeg = bearingDeg
)

fun StepLogEntity.toDomain() = StepLog(
    id = id,
    dateKey = dateKey,
    userName = userName,
    activeRole = activeRole,
    stepCount = stepCount,
    sensorType = sensorType,
    updatedAtMillis = updatedAtMillis
)

fun StepMinuteLogEntity.toDomain() = StepMinuteLog(
    id = id,
    dateKey = dateKey,
    minuteKey = minuteKey,
    minuteStartMillis = minuteStartMillis,
    userName = userName,
    activeRole = activeRole,
    stepCount = stepCount,
    updatedAtMillis = updatedAtMillis
)
