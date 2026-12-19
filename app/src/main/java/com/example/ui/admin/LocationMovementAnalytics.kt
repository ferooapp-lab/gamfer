package com.example.ui.admin

import android.location.Location
import com.example.data.CoupleSpace
import com.example.data.LocationLog
import com.example.steps.StepCounterTracker
import java.util.Locale

internal const val LOC_MOVING_ACTIVE_THRESHOLD_MS = 60_000L
internal const val LOC_MOVE_DISTANCE_THRESHOLD_M = 8f
internal const val LOC_STOP_GAP_MS = 120_000L

internal enum class LocationEventType {
    INITIAL_FIX,
    STARTED_MOVING,
    MOVING_UPDATE,
    STOPPED
}

internal data class UserLiveLocationStatus(
    val role: String,
    val displayName: String,
    val isActiveProfile: Boolean,
    val latestLog: LocationLog?,
    val isMovingNow: Boolean,
    val speedKmh: Float,
    val bearingLabel: String,
    val distanceFromPrevMeters: Float,
    val totalDistanceTodayMeters: Float,
    val movingDurationMinutes: Int,
    val originAddress: String,
    val lastFixSecondsAgo: Long,
    val todayFixCount: Int
)

internal data class LocationTimelineEvent(
    val id: String,
    val role: String,
    val displayName: String,
    val type: LocationEventType,
    val timestampMillis: Long,
    val addressLabel: String,
    val headline: String,
    val detail: String,
    val latitude: Double,
    val longitude: Double,
    val distanceFromPrevMeters: Float,
    val speedKmh: Float
)

internal fun distanceBetweenMeters(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Float {
    val result = FloatArray(1)
    Location.distanceBetween(lat1, lon1, lat2, lon2, result)
    return result[0].coerceAtLeast(0f)
}

internal fun bearingBetweenDeg(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Float {
    val result = FloatArray(2)
    Location.distanceBetween(lat1, lon1, lat2, lon2, result)
    val b = result[1] % 360f
    return if (b < 0f) b + 360f else b
}

internal fun bearingToTurkishDirection(deg: Float): String {
    val norm = ((deg % 360f) + 360f) % 360f
    return when {
        norm < 22.5f || norm >= 337.5f -> "Kuzey"
        norm < 67.5f -> "Kuzeydoğu"
        norm < 112.5f -> "Doğu"
        norm < 157.5f -> "Güneydoğu"
        norm < 202.5f -> "Güney"
        norm < 247.5f -> "Güneybatı"
        norm < 292.5f -> "Batı"
        else -> "Kuzeybatı"
    }
}

internal fun formatDistance(meters: Float): String {
    return if (meters >= 1000f) {
        String.format(Locale.US, "%.2f km", meters / 1000f)
    } else {
        "${meters.toInt()} m"
    }
}

internal fun formatLocationSecondsAgo(secondsAgo: Long): String {
    if (secondsAgo < 0L) return "Henüz sinyal yok"
    return when {
        secondsAgo < 5L -> "Az önce (canlı)"
        secondsAgo < 60L -> "$secondsAgo sn önce"
        secondsAgo < 3600L -> "${secondsAgo / 60L} dk önce"
        secondsAgo < 86_400L -> "${secondsAgo / 3600L} sa önce"
        else -> "${secondsAgo / 86_400L} gün önce"
    }
}

private fun computeEffectiveSpeedKmh(prev: LocationLog, curr: LocationLog, distMeters: Float): Float {
    if (curr.speedMps > 0.2f) return (curr.speedMps * 3.6f).coerceAtMost(250f)
    val dtSec = ((curr.recordedAtMillis - prev.recordedAtMillis) / 1000f).coerceAtLeast(1f)
    if (distMeters < 2f || dtSec > 600f) return 0f
    return ((distMeters / dtSec) * 3.6f).coerceAtMost(250f)
}

internal fun buildLocationTimelineEvents(
    logsNewestFirst: List<LocationLog>,
    couple: CoupleSpace?,
    nowMillis: Long
): List<LocationTimelineEvent> {
    if (logsNewestFirst.isEmpty()) return emptyList()
    val events = mutableListOf<LocationTimelineEvent>()
    val byRole = logsNewestFirst.groupBy { it.activeRole }

    byRole.forEach { (role, roleLogsDesc) ->
        val chron = roleLogsDesc.sortedBy { it.recordedAtMillis }
        val displayName = resolveDisplayName(role, chron.last().userName, couple)

        var moving = false
        var tripStartLog: LocationLog? = null
        var tripDistanceMeters = 0f

        chron.forEachIndexed { index, curr ->
            val addr = curr.addressLabel.ifBlank {
                String.format(Locale.US, "%.4f, %.4f", curr.latitude, curr.longitude)
            }
            if (index == 0) {
                events.add(
                    LocationTimelineEvent(
                        id = "evt_init_${curr.id}",
                        role = role,
                        displayName = displayName,
                        type = LocationEventType.INITIAL_FIX,
                        timestampMillis = curr.recordedAtMillis,
                        addressLabel = addr,
                        headline = "$displayName ilk konumu alındı",
                        detail = "Konum: $addr",
                        latitude = curr.latitude,
                        longitude = curr.longitude,
                        distanceFromPrevMeters = 0f,
                        speedKmh = curr.speedMps * 3.6f
                    )
                )
                return@forEachIndexed
            }

            val prev = chron[index - 1]
            val dist = distanceBetweenMeters(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
            val gapMs = (curr.recordedAtMillis - prev.recordedAtMillis).coerceAtLeast(0L)
            val speedKmh = computeEffectiveSpeedKmh(prev, curr, dist)
            val bearingDeg = if (curr.bearingDeg != 0f) {
                curr.bearingDeg
            } else if (dist >= 3f) {
                bearingBetweenDeg(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
            } else {
                0f
            }
            val dir = bearingToTurkishDirection(bearingDeg)

            val looksMoving = dist >= LOC_MOVE_DISTANCE_THRESHOLD_M || speedKmh >= 1.2f

            if (looksMoving && (!moving || gapMs > LOC_STOP_GAP_MS)) {
                moving = true
                tripStartLog = prev
                tripDistanceMeters = dist
                val originAddr = prev.addressLabel.ifBlank { "Önceki konum" }
                events.add(
                    LocationTimelineEvent(
                        id = "evt_start_${curr.id}",
                        role = role,
                        displayName = displayName,
                        type = LocationEventType.STARTED_MOVING,
                        timestampMillis = curr.recordedAtMillis,
                        addressLabel = addr,
                        headline = "$displayName bulunduğu konumdan hareket etmeye başladı",
                        detail = "Çıkış: $originAddr → Şimdi: $addr (+${formatDistance(dist)} • $dir)",
                        latitude = curr.latitude,
                        longitude = curr.longitude,
                        distanceFromPrevMeters = dist,
                        speedKmh = speedKmh
                    )
                )
            } else if (looksMoving && moving) {
                tripDistanceMeters += dist
                val speedText = if (speedKmh >= 0.5f) {
                    String.format(Locale.US, " • %.1f km/sa", speedKmh)
                } else {
                    ""
                }
                events.add(
                    LocationTimelineEvent(
                        id = "evt_move_${curr.id}",
                        role = role,
                        displayName = displayName,
                        type = LocationEventType.MOVING_UPDATE,
                        timestampMillis = curr.recordedAtMillis,
                        addressLabel = addr,
                        headline = "$displayName şimdi burada: $addr",
                        detail = "+${formatDistance(dist)} ilerledi$speedText ($dir) • Toplam ${formatDistance(tripDistanceMeters)}",
                        latitude = curr.latitude,
                        longitude = curr.longitude,
                        distanceFromPrevMeters = dist,
                        speedKmh = speedKmh
                    )
                )
            } else if (!looksMoving && moving && gapMs >= 20_000L) {
                val startTime = tripStartLog?.recordedAtMillis ?: prev.recordedAtMillis
                val tripMinutes = (((prev.recordedAtMillis - startTime) / 60_000L).toInt()).coerceAtLeast(1)
                events.add(
                    LocationTimelineEvent(
                        id = "evt_stop_${curr.id}",
                        role = role,
                        displayName = displayName,
                        type = LocationEventType.STOPPED,
                        timestampMillis = curr.recordedAtMillis,
                        addressLabel = addr,
                        headline = "$displayName durdu / sabit konumda",
                        detail = "$addr • Yolculuk: ${formatDistance(tripDistanceMeters)} ($tripMinutes dk)",
                        latitude = curr.latitude,
                        longitude = curr.longitude,
                        distanceFromPrevMeters = dist,
                        speedKmh = 0f
                    )
                )
                moving = false
                tripStartLog = null
                tripDistanceMeters = 0f
            }
        }

        // If the last fix was moving and enough time passed since last fix, emit a live stopped notice
        val lastLog = chron.last()
        if (moving && (nowMillis - lastLog.recordedAtMillis) > LOC_MOVING_ACTIVE_THRESHOLD_MS) {
            val startTime = tripStartLog?.recordedAtMillis ?: lastLog.recordedAtMillis
            val tripMinutes = (((lastLog.recordedAtMillis - startTime) / 60_000L).toInt()).coerceAtLeast(1)
            val addr = lastLog.addressLabel.ifBlank {
                String.format(Locale.US, "%.4f, %.4f", lastLog.latitude, lastLog.longitude)
            }
            events.add(
                LocationTimelineEvent(
                    id = "evt_idle_end_${lastLog.id}",
                    role = role,
                    displayName = displayName,
                    type = LocationEventType.STOPPED,
                    timestampMillis = lastLog.recordedAtMillis + LOC_MOVING_ACTIVE_THRESHOLD_MS,
                    addressLabel = addr,
                    headline = "$displayName hareketi durdurdu",
                    detail = "Son konum: $addr • Toplam: ${formatDistance(tripDistanceMeters)} ($tripMinutes dk)",
                    latitude = lastLog.latitude,
                    longitude = lastLog.longitude,
                    distanceFromPrevMeters = 0f,
                    speedKmh = 0f
                )
            )
        }
    }

    return events.sortedByDescending { it.timestampMillis }
}

internal fun buildLiveLocationStatuses(
    logsNewestFirst: List<LocationLog>,
    couple: CoupleSpace?,
    nowMillis: Long
): List<UserLiveLocationStatus> {
    val todayKey = StepCounterTracker.todayDateKey(nowMillis)
    val baseUsers = buildList {
        if (couple != null) {
            add("OWNER" to couple.ownerName)
            add("PARTNER" to couple.partnerName)
        }
    }
    val extraRoles = logsNewestFirst
        .map { it.activeRole to it.userName }
        .distinctBy { it.first }
        .filter { extra -> baseUsers.none { it.first == extra.first } }

    return (baseUsers + extraRoles).map { (role, name) ->
        val chron = logsNewestFirst
            .filter { it.activeRole == role }
            .sortedBy { it.recordedAtMillis }
        val latest = chron.lastOrNull()
        val prev = if (chron.size >= 2) chron[chron.size - 2] else null

        val lastFixSecondsAgo = if (latest != null) {
            ((nowMillis - latest.recordedAtMillis) / 1000L).coerceAtLeast(0L)
        } else {
            -1L
        }

        val distFromPrev = if (latest != null && prev != null) {
            distanceBetweenMeters(prev.latitude, prev.longitude, latest.latitude, latest.longitude)
        } else {
            0f
        }

        val speedKmh = if (latest != null && prev != null) {
            computeEffectiveSpeedKmh(prev, latest, distFromPrev)
        } else if (latest != null) {
            (latest.speedMps * 3.6f).coerceAtLeast(0f)
        } else {
            0f
        }

        val bearingDeg = if (latest != null && latest.bearingDeg != 0f) {
            latest.bearingDeg
        } else if (latest != null && prev != null && distFromPrev >= 3f) {
            bearingBetweenDeg(prev.latitude, prev.longitude, latest.latitude, latest.longitude)
        } else {
            0f
        }

        val recentEnough = latest != null && (nowMillis - latest.recordedAtMillis) <= LOC_MOVING_ACTIVE_THRESHOLD_MS
        val isMovingNow = recentEnough && (distFromPrev >= LOC_MOVE_DISTANCE_THRESHOLD_M || speedKmh >= 1.2f)

        // Compute today's total traveled distance
        val todayLogs = chron.filter { StepCounterTracker.todayDateKey(it.recordedAtMillis) == todayKey }
        var todayTotalDist = 0f
        for (i in 1 until todayLogs.size) {
            val d = distanceBetweenMeters(
                todayLogs[i - 1].latitude,
                todayLogs[i - 1].longitude,
                todayLogs[i].latitude,
                todayLogs[i].longitude
            )
            // Filter tiny GPS jitter (< 5m) and unrealistic jumps (> 50 km)
            if (d in 5f..50_000f) todayTotalDist += d
        }

        // Compute current trip origin and duration
        var originAddress = ""
        var movingDurationMinutes = 0
        if (isMovingNow && chron.size >= 2) {
            var tripStart = chron[chron.size - 2]
            for (i in chron.size - 2 downTo 1) {
                val p = chron[i - 1]
                val c = chron[i]
                val d = distanceBetweenMeters(p.latitude, p.longitude, c.latitude, c.longitude)
                val gap = c.recordedAtMillis - p.recordedAtMillis
                if (d >= LOC_MOVE_DISTANCE_THRESHOLD_M && gap <= LOC_STOP_GAP_MS) {
                    tripStart = p
                } else {
                    break
                }
            }
            originAddress = tripStart.addressLabel
            movingDurationMinutes = (((latest!!.recordedAtMillis - tripStart.recordedAtMillis) / 60_000L).toInt()).coerceAtLeast(1)
        }

        UserLiveLocationStatus(
            role = role,
            displayName = name,
            isActiveProfile = couple?.activeRole == role,
            latestLog = latest,
            isMovingNow = isMovingNow,
            speedKmh = if (isMovingNow) speedKmh else 0f,
            bearingLabel = if (distFromPrev >= 3f || (latest?.bearingDeg ?: 0f) != 0f) {
                bearingToTurkishDirection(bearingDeg)
            } else {
                "—"
            },
            distanceFromPrevMeters = distFromPrev,
            totalDistanceTodayMeters = todayTotalDist,
            movingDurationMinutes = movingDurationMinutes,
            originAddress = originAddress,
            lastFixSecondsAgo = lastFixSecondsAgo,
            todayFixCount = todayLogs.size
        )
    }
}
