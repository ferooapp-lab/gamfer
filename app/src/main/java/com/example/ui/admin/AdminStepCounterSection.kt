package com.example.ui.admin

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoupleBundle
import com.example.data.StepMinuteLog
import com.example.steps.StepCounterTracker
import com.example.steps.StepSensorKind
import com.example.ui.GamferViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FILTER_ALL = "ALL"

@Composable
fun AdminStepCounterSection(
    bundle: CoupleBundle,
    hasActivityPermission: Boolean,
    sensorKind: StepSensorKind,
    onRequestActivityPermission: () -> Unit,
    onResetBaseline: () -> Unit,
    viewModel: GamferViewModel
) {
    val couple = bundle.couple
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedRoleFilter by remember { mutableStateOf(FILTER_ALL) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val todayKey = remember(nowMillis / 60_000L) { StepCounterTracker.todayDateKey(nowMillis) }
    val timeFormatter = remember { SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("tr")) }

    val allLogs = bundle.stepLogs
    val minuteLogs = remember(bundle.stepMinuteLogs) {
        bundle.stepMinuteLogs.filter { it.stepCount > 0L }
    }
    val todayLogs = remember(allLogs, todayKey) { allLogs.filter { it.dateKey == todayKey } }
    val todayTotalSteps = remember(todayLogs) { todayLogs.sumOf { it.stepCount } }
    val allTimeTotalSteps = remember(allLogs) { allLogs.sumOf { it.stepCount } }
    val todayActiveMinutes = remember(minuteLogs, todayKey) {
        minuteLogs.count { it.dateKey == todayKey }
    }
    val todayDistanceKm = todayTotalSteps * 0.00075
    val todayCalories = (todayTotalSteps * 0.04).toInt()
    val hasSensor = sensorKind != StepSensorKind.NONE

    val sessions = remember(minuteLogs, couple, nowMillis / 1_000L) {
        buildMovementSessions(minuteLogs, couple, nowMillis)
    }

    val userSummaries = remember(allLogs, todayLogs, minuteLogs, sessions, couple, todayKey, nowMillis / 1_000L) {
        buildUserStepSummaries(allLogs, todayLogs, minuteLogs, sessions, couple, todayKey, nowMillis)
    }

    val movingUsers = remember(userSummaries) { userSummaries.filter { it.isMovingNow } }

    val filteredSessions = remember(sessions, selectedRoleFilter) {
        if (selectedRoleFilter == FILTER_ALL) sessions else sessions.filter { it.role == selectedRoleFilter }
    }
    val filteredMinuteLogs = remember(minuteLogs, selectedRoleFilter) {
        if (selectedRoleFilter == FILTER_ALL) minuteLogs else minuteLogs.filter { it.activeRole == selectedRoleFilter }
    }
    val maxMinuteSteps = remember(filteredMinuteLogs) {
        (filteredMinuteLogs.maxOfOrNull { it.stepCount } ?: 1L).coerceAtLeast(1L)
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_movement_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Live Tracking Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Canlı Adım & Hareket Takibi",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Yalnızca Gizli Admin Panelinde Görünür",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Live Moving Status Banner
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (movingUsers.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_live_movement_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (movingUsers.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary)
                                )
                                Text(
                                    text = movingUsers.joinToString(", ") {
                                        "${it.displayName} (${it.currentStreakMinutes} dk)"
                                    } + " şu an hareket ediyor",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PauseCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Şu an aktif hareket algılanmadı",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Sensor / Permission Status Pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (hasSensor && hasActivityPermission) {
                                    Icons.Rounded.Sensors
                                } else {
                                    Icons.Rounded.SensorsOff
                                },
                                contentDescription = null,
                                tint = if (hasSensor && hasActivityPermission) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = when {
                                    !hasActivityPermission -> "Fiziksel aktivite izni gerekli."
                                    !hasSensor -> "Bu cihazda donanımsal adım sayar sensörü bulunamadı."
                                    else -> "Aktif sensör: ${sensorKind.label} (dakika bazlı canlı)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!hasActivityPermission) {
                        Button(
                            onClick = onRequestActivityPermission,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_request_activity_permission_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Adım Sayar İznini Etkinleştir")
                        }
                    }

                    // Combined Metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StepMetricTile(
                            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                            value = "$todayTotalSteps",
                            label = "Bugün",
                            modifier = Modifier.weight(1f)
                        )
                        StepMetricTile(
                            icon = Icons.Rounded.Schedule,
                            value = "$todayActiveMinutes dk",
                            label = "Aktif Süre",
                            modifier = Modifier.weight(1f)
                        )
                        StepMetricTile(
                            icon = Icons.Rounded.Straighten,
                            value = String.format(Locale.US, "%.2f km", todayDistanceKm),
                            label = "Mesafe",
                            modifier = Modifier.weight(1f)
                        )
                        StepMetricTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            value = "$todayCalories",
                            label = "Kalori",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tüm Zamanlar Genel Toplam",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$allTimeTotalSteps adım",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (hasSensor && hasActivityPermission) {
                        OutlinedButton(
                            onClick = onResetBaseline,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_reset_step_baseline_button")
                        ) {
                            Text("Sensör Referansını Yenile")
                        }
                    }
                }
            }
        }

        // Per-User Live Status Cards
        item {
            Text(
                text = "Kullanıcı Bazlı Anlık Durum (${userSummaries.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(userSummaries, key = { "summary_${it.role}" }) { user ->
            UserLiveStepCard(
                user = user,
                pulseAlpha = pulseAlpha
            )
        }

        // User Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Kullanıcı Filtresi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedRoleFilter == FILTER_ALL,
                        onClick = { selectedRoleFilter = FILTER_ALL },
                        label = { Text("Tümü") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_step_filter_all")
                    )
                    userSummaries.forEach { summary ->
                        FilterChip(
                            selected = selectedRoleFilter == summary.role,
                            onClick = { selectedRoleFilter = summary.role },
                            label = { Text(summary.displayName) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_step_filter_${summary.role}")
                        )
                    }
                }
            }
        }

        // Continuous Movement Sessions
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Hareket Oturumları (${filteredSessions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (filteredSessions.isEmpty()) {
            item {
                Text(
                    text = "Henüz hareket oturumu oluşmadı. Adım atıldıkça başlangıç-bitiş saati ve toplam dakika burada gruplanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(filteredSessions.take(25), key = { "session_${it.id}" }) { session ->
                MovementSessionCard(
                    session = session,
                    todayKey = todayKey,
                    pulseAlpha = pulseAlpha
                )
            }
        }

        // Minute-by-Minute Timeline
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Dakika Dakika Akış (${filteredMinuteLogs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (minuteLogs.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.adminClearCollection("stepMinuteLogs", "Dakika kayıtları") },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("admin_clear_minute_steps_button")
                    ) {
                        Text("Temizle")
                    }
                }
            }
        }

        if (filteredMinuteLogs.isEmpty()) {
            item {
                Text(
                    text = if (hasSensor) {
                        "Dakikalık adım kaydı henüz yok. Hareket başladığında dakika dakika burada listelenir."
                    } else {
                        "Donanımsal adım sayar sensörü olmadığı için dakikalık kayıt oluşturulamıyor."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(filteredMinuteLogs.take(60), key = { "min_${it.id}" }) { log ->
                MinuteStepRow(
                    log = log,
                    displayName = resolveDisplayName(log.activeRole, log.userName, couple),
                    todayKey = todayKey,
                    maxMinuteSteps = maxMinuteSteps,
                    isLiveMinute = (nowMillis - log.updatedAtMillis) in 0L..MOVING_LIVE_THRESHOLD_MS,
                    pulseAlpha = pulseAlpha,
                    onDelete = { viewModel.deleteStepMinuteLog(log.id) }
                )
            }
        }

        // Daily Totals History
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Günlük Adım Geçmişi (${allLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (allLogs.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.adminClearCollection("stepLogs", "Adım geçmişi") },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("admin_clear_daily_steps_button")
                    ) {
                        Text("Temizle")
                    }
                }
            }
        }

        if (allLogs.isEmpty()) {
            item {
                Text(
                    text = if (hasSensor) {
                        "Henüz günlük adım kaydı oluşmadı."
                    } else {
                        "Donanımsal adım sayar sensörü olmadığı için kayıt oluşturulamıyor."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(allLogs, key = { "step_${it.id}" }) { log ->
                val displayName = resolveDisplayName(log.activeRole, log.userName, couple)
                val distKm = log.stepCount * 0.00075
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$displayName • ${log.stepCount} adım",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${log.dateKey} • ${String.format(Locale.US, "%.2f km", distKm)} • ${timeFormatter.format(Date(log.updatedAtMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { viewModel.deleteStepLog(log.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Adım Kaydını Sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserLiveStepCard(
    user: UserStepSummary,
    pulseAlpha: Float
) {
    val userDistKm = user.todaySteps * 0.00075
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = if (user.isMovingNow) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_steps_${user.role}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (user.isMovingNow) {
                        MaterialTheme.colorScheme.primary
                    } else if (user.isActiveProfile) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (user.isMovingNow) {
                                Icons.AutoMirrored.Rounded.DirectionsWalk
                            } else {
                                Icons.Rounded.Person
                            },
                            contentDescription = null,
                            tint = if (user.isMovingNow) {
                                MaterialTheme.colorScheme.onPrimary
                            } else if (user.isActiveProfile) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (user.isActiveProfile) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Aktif Profil",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Live Moving vs Idle Indicator
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (user.isMovingNow) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(if (user.isMovingNow) pulseAlpha else 1f)
                                    .clip(CircleShape)
                                    .background(
                                        if (user.isMovingNow) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                            )
                            Text(
                                text = if (user.isMovingNow) {
                                    "Hareket Ediyor • ${user.currentStreakMinutes} dk devam ediyor"
                                } else {
                                    "Hareketsiz • ${formatRelativeIdle(user.secondsSinceLastStep)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (user.isMovingNow) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (user.isMovingNow) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${user.todaySteps}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "adım",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Compact Sub-Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniInfoChip(
                    label = "Bugün Aktif",
                    value = "${user.activeMinutesToday} dk",
                    modifier = Modifier.weight(1f)
                )
                MiniInfoChip(
                    label = if (user.isMovingNow) "Mevcut Seri" else "Son Oturum",
                    value = if (user.lastSessionDurationMinutes > 0) {
                        "${user.lastSessionDurationMinutes} dk"
                    } else {
                        "—"
                    },
                    modifier = Modifier.weight(1f)
                )
                MiniInfoChip(
                    label = "Mesafe",
                    value = String.format(Locale.US, "%.2f km", userDistKm),
                    modifier = Modifier.weight(1f)
                )
            }

            val rangePart = if (user.lastSessionRange.isNotEmpty()) {
                " • Son aralık: ${user.lastSessionRange}"
            } else {
                ""
            }
            Text(
                text = "Toplam: ${user.totalSteps} adım$rangePart",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MovementSessionCard(
    session: MovementSession,
    todayKey: String,
    pulseAlpha: Float
) {
    Surface(
        color = if (session.isOngoing) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = RoundedCornerShape(16.dp),
        tonalElevation = if (session.isOngoing) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_movement_session_${session.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (session.isOngoing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                },
                modifier = Modifier.size(width = 58.dp, height = 48.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${session.durationMinutes} dk",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (session.isOngoing) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        }
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = session.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (session.isOngoing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = "Devam Ediyor",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                val dateLabel = if (session.dateKey == todayKey) "Bugün" else session.dateKey
                Text(
                    text = "$dateLabel • ${formatSessionRange(session)} • ${session.totalSteps} adım",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MinuteStepRow(
    log: StepMinuteLog,
    displayName: String,
    todayKey: String,
    maxMinuteSteps: Long,
    isLiveMinute: Boolean,
    pulseAlpha: Float,
    onDelete: () -> Unit
) {
    val ratio = (log.stepCount.toFloat() / maxMinuteSteps.toFloat()).coerceIn(0.05f, 1f)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_minute_step_${log.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(50.dp)
            ) {
                Text(
                    text = log.minuteKey,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isLiveMinute) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (log.dateKey != todayKey) {
                    Text(
                        text = log.dateKey.takeLast(5),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isLiveMinute) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .alpha(pulseAlpha)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${log.stepCount} adım",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { ratio },
                    strokeCap = StrokeCap.Round,
                    color = if (isLiveMinute) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Dakika Kaydını Sil",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniInfoChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StepMetricTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
