package com.example.ui.admin

import com.example.data.CoupleSpace
import com.example.data.StepLog
import com.example.data.StepMinuteLog

internal const val MOVING_LIVE_THRESHOLD_MS = 45_000L
internal const val SESSION_MERGE_GAP_MS = 120_000L

internal data class MovementSession(
    val id: String,
    val role: String,
    val displayName: String,
    val dateKey: String,
    val startMinuteKey: String,
    val endMinuteKey: String,
    val startMillis: Long,
    val endMillis: Long,
    val durationMinutes: Int,
    val totalSteps: Long,
    val isOngoing: Boolean
)

internal data class UserStepSummary(
    val role: String,
    val displayName: String,
    val isActiveProfile: Boolean,
    val todaySteps: Long,
    val totalSteps: Long,
    val lastUpdatedMillis: Long,
    val isMovingNow: Boolean,
    val secondsSinceLastStep: Long,
    val activeMinutesToday: Int,
    val currentStreakMinutes: Int,
    val lastSessionDurationMinutes: Int,
    val lastSessionRange: String
)

internal fun resolveDisplayName(role: String, fallbackName: String, couple: CoupleSpace?): String {
    return when (role) {
        "OWNER" -> couple?.ownerName ?: fallbackName
        "PARTNER" -> couple?.partnerName ?: fallbackName
        else -> fallbackName
    }
}

internal fun buildMovementSessions(
    minuteLogs: List<StepMinuteLog>,
    couple: CoupleSpace?,
    nowMillis: Long
): List<MovementSession> {
    val activeLogs = minuteLogs.filter { it.stepCount > 0L }
    if (activeLogs.isEmpty()) return emptyList()

    val sessions = mutableListOf<MovementSession>()
    val grouped = activeLogs.groupBy { it.activeRole to it.dateKey }

    grouped.forEach { (key, logs) ->
        val (role, dateKey) = key
        val sorted = logs.sortedBy { it.minuteStartMillis }
        var bucket = mutableListOf<StepMinuteLog>()

        fun flushBucket() {
            if (bucket.isEmpty()) return
            val first = bucket.first()
            val last = bucket.last()
            val spanMinutes = ((last.minuteStartMillis - first.minuteStartMillis) / 60_000L).toInt() + 1
            val durationMinutes = spanMinutes.coerceAtLeast(bucket.size)
            val totalSteps = bucket.sumOf { it.stepCount }
            val lastUpdate = bucket.maxOf { it.updatedAtMillis }
            val elapsed = nowMillis - lastUpdate
            val isOngoing = elapsed in 0L..MOVING_LIVE_THRESHOLD_MS
            val displayName = resolveDisplayName(role, last.userName, couple)
            sessions.add(
                MovementSession(
                    id = "${role}_${dateKey}_${first.minuteStartMillis}",
                    role = role,
                    displayName = displayName,
                    dateKey = dateKey,
                    startMinuteKey = first.minuteKey,
                    endMinuteKey = last.minuteKey,
                    startMillis = first.minuteStartMillis,
                    endMillis = lastUpdate,
                    durationMinutes = durationMinutes,
                    totalSteps = totalSteps,
                    isOngoing = isOngoing
                )
            )
            bucket = mutableListOf()
        }

        sorted.forEach { entry ->
            if (bucket.isEmpty()) {
                bucket.add(entry)
            } else {
                val prev = bucket.last()
                val gap = entry.minuteStartMillis - prev.minuteStartMillis
                if (gap <= SESSION_MERGE_GAP_MS) {
                    bucket.add(entry)
                } else {
                    flushBucket()
                    bucket.add(entry)
                }
            }
        }
        flushBucket()
    }

    return sessions.sortedByDescending { it.endMillis }
}

internal fun buildUserStepSummaries(
    allLogs: List<StepLog>,
    todayLogs: List<StepLog>,
    minuteLogs: List<StepMinuteLog>,
    sessions: List<MovementSession>,
    couple: CoupleSpace?,
    todayKey: String,
    nowMillis: Long
): List<UserStepSummary> {
    val baseUsers = buildList {
        if (couple != null) {
            add("OWNER" to couple.ownerName)
            add("PARTNER" to couple.partnerName)
        }
    }
    val extraRoles = (allLogs.map { it.activeRole to it.userName } +
        minuteLogs.map { it.activeRole to it.userName })
        .distinctBy { it.first }
        .filter { extra -> baseUsers.none { it.first == extra.first } }

    return (baseUsers + extraRoles).map { (role, name) ->
        val roleToday = todayLogs.filter { it.activeRole == role }.sumOf { it.stepCount }
        val roleAll = allLogs.filter { it.activeRole == role }
        val roleTotal = roleAll.sumOf { it.stepCount }
        val rolePositiveMinutes = minuteLogs.filter { it.activeRole == role && it.stepCount > 0L }
        val lastPositiveStepMillis = rolePositiveMinutes.maxOfOrNull { it.updatedAtMillis } ?: 0L
        val lastUpdated = maxOf(
            roleAll.maxOfOrNull { it.updatedAtMillis } ?: 0L,
            lastPositiveStepMillis
        )
        val elapsedMs = nowMillis - lastPositiveStepMillis
        val isMovingNow = lastPositiveStepMillis > 0L && elapsedMs in 0L..MOVING_LIVE_THRESHOLD_MS
        val secondsSinceLastStep = if (lastPositiveStepMillis > 0L) {
            (elapsedMs / 1000L).coerceAtLeast(0L)
        } else {
            -1L
        }
        val activeMinutesToday = rolePositiveMinutes.count { it.dateKey == todayKey }
        val latestSession = sessions.firstOrNull { it.role == role }
        val currentStreakMinutes = if (isMovingNow && latestSession?.isOngoing == true) {
            latestSession.durationMinutes
        } else {
            0
        }
        val lastSessionDurationMinutes = latestSession?.durationMinutes ?: 0
        val lastSessionRange = latestSession?.let {
            if (it.startMinuteKey == it.endMinuteKey) {
                it.startMinuteKey
            } else {
                "${it.startMinuteKey} – ${it.endMinuteKey}"
            }
        } ?: ""

        UserStepSummary(
            role = role,
            displayName = name,
            isActiveProfile = couple?.activeRole == role,
            todaySteps = roleToday,
            totalSteps = roleTotal,
            lastUpdatedMillis = lastUpdated,
            isMovingNow = isMovingNow,
            secondsSinceLastStep = secondsSinceLastStep,
            activeMinutesToday = activeMinutesToday,
            currentStreakMinutes = currentStreakMinutes,
            lastSessionDurationMinutes = lastSessionDurationMinutes,
            lastSessionRange = lastSessionRange
        )
    }
}

internal fun formatRelativeIdle(secondsSinceLastStep: Long): String {
    if (secondsSinceLastStep < 0L) return "Henüz hareket yok"
    return when {
        secondsSinceLastStep < 60L -> "$secondsSinceLastStep sn önce"
        secondsSinceLastStep < 3600L -> "${secondsSinceLastStep / 60L} dk önce"
        secondsSinceLastStep < 86_400L -> "${secondsSinceLastStep / 3600L} sa önce"
        else -> "${secondsSinceLastStep / 86_400L} gün önce"
    }
}

internal fun formatSessionRange(session: MovementSession): String {
    return if (session.startMinuteKey == session.endMinuteKey) {
        session.startMinuteKey
    } else {
        "${session.startMinuteKey} – ${session.endMinuteKey}"
    }
}
