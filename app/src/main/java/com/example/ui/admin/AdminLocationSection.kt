package com.example.ui.admin

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PersonPinCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoupleBundle
import com.example.data.LocationLog
import com.example.location.LiveLocationRuntimeStatus
import com.example.ui.GamferViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val LOC_FILTER_ALL = "ALL"

@Composable
fun AdminLocationSection(
    bundle: CoupleBundle,
    hasLocationPermission: Boolean,
    runtimeStatus: LiveLocationRuntimeStatus,
    onRequestLocationPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onRefreshLocationNow: () -> Unit,
    viewModel: GamferViewModel
) {
    val context = LocalContext.current
    val couple = bundle.couple
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedRoleFilter by remember { mutableStateOf(LOC_FILTER_ALL) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val timeFormatter = remember { SimpleDateFormat("dd MMM • HH:mm:ss", Locale("tr")) }
    val clockFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale("tr")) }

    val allLogs = bundle.locationLogs
    val statuses = remember(allLogs, couple, nowMillis / 1_000L) {
        buildLiveLocationStatuses(allLogs, couple, nowMillis)
    }
    val timelineEvents = remember(allLogs, couple, nowMillis / 5_000L) {
        buildLocationTimelineEvents(allLogs, couple, nowMillis)
    }

    val movingUsers = remember(statuses) { statuses.filter { it.isMovingNow } }
    val filteredLogs = remember(allLogs, selectedRoleFilter) {
        if (selectedRoleFilter == LOC_FILTER_ALL) allLogs else allLogs.filter { it.activeRole == selectedRoleFilter }
    }
    val filteredEvents = remember(timelineEvents, selectedRoleFilter) {
        if (selectedRoleFilter == LOC_FILTER_ALL) timelineEvents else timelineEvents.filter { it.role == selectedRoleFilter }
    }
    val mapLogsChron = remember(filteredLogs) {
        filteredLogs.take(40).sortedBy { it.recordedAtMillis }
    }

    val pulseTransition = rememberInfiniteTransition(label = "gps_live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gps_pulse_alpha"
    )
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "gps_pulse_scale"
    )

    val openInMaps: (Double, Double, String) -> Unit = { lat, lng, label ->
        val encoded = Uri.encode(label)
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Live GPS Tracker Card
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
                        modifier = Modifier.fillMaxWidth(),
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
                                    imageVector = Icons.Rounded.PersonPinCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Canlı GPS Takip Cihazı",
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

                    // Real Provider Status Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProviderBadge(
                            label = if (runtimeStatus.gpsEnabled) "GPS Açık" else "GPS Kapalı",
                            active = runtimeStatus.gpsEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        ProviderBadge(
                            label = if (runtimeStatus.networkEnabled) "Ağ Açık" else "Ağ Kapalı",
                            active = runtimeStatus.networkEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        ProviderBadge(
                            label = if (runtimeStatus.isTrackingActive && hasLocationPermission) "Canlı Aktif" else "Beklemede",
                            active = runtimeStatus.isTrackingActive && hasLocationPermission,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Live Movement Alert Banner
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (movingUsers.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_live_location_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (movingUsers.isNotEmpty()) {
                                val mover = movingUsers.first()
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary)
                                )
                                val speedStr = if (mover.speedKmh >= 0.5f) {
                                    String.format(Locale.US, " • %.1f km/sa", mover.speedKmh)
                                } else ""
                                Text(
                                    text = "${mover.displayName} bulunduğu konumdan hareket etmeye başladı • Şimdi: ${mover.latestLog?.addressLabel ?: "Konum alındı"}$speedStr",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                val latest = allLogs.firstOrNull()
                                Icon(
                                    imageVector = if (hasLocationPermission && runtimeStatus.anyProviderEnabled) {
                                        Icons.Rounded.PauseCircle
                                    } else {
                                        Icons.Rounded.GpsOff
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        !hasLocationPermission -> "Canlı takip için konum izni gerekli"
                                        !runtimeStatus.anyProviderEnabled -> "Cihazın konum servisi (GPS) kapalı"
                                        latest == null -> "Gerçek GPS sinyali bekleniyor..."
                                        else -> {
                                            val secs = ((nowMillis - latest.recordedAtMillis) / 1000L).coerceAtLeast(0L)
                                            "${resolveDisplayName(latest.activeRole, latest.userName, couple)} sabit konumda • Son sinyal: ${formatLocationSecondsAgo(secs)}"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Permission / GPS Settings / Actions
                    if (!hasLocationPermission) {
                        Button(
                            onClick = onRequestLocationPermission,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_request_location_permission_button")
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Konum İznini Etkinleştir")
                        }
                    } else {
                        if (!runtimeStatus.anyProviderEnabled) {
                            OutlinedButton(
                                onClick = onOpenLocationSettings,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_open_location_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cihaz Konum Servisini (GPS) Aç")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onRefreshLocationNow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_refresh_location_button")
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Anlık Konum Al", maxLines = 1)
                            }
                            val latest = filteredLogs.firstOrNull() ?: allLogs.firstOrNull()
                            OutlinedButton(
                                onClick = {
                                    latest?.let {
                                        openInMaps(it.latitude, it.longitude, "${it.userName} - Canlı Konum")
                                    }
                                },
                                enabled = latest != null,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_open_map_button")
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Haritada Aç", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Real Coordinate Route & Radar Visualization
        item {
            LiveRouteRadarCard(
                points = mapLogsChron,
                pulseScale = pulseScale,
                pulseAlpha = pulseAlpha,
                onOpenLatestInMaps = { latest ->
                    openInMaps(latest.latitude, latest.longitude, "${latest.userName} - Gamfer")
                }
            )
        }

        // User Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedRoleFilter == LOC_FILTER_ALL,
                    onClick = { selectedRoleFilter = LOC_FILTER_ALL },
                    label = { Text("Tümü") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_loc_filter_all")
                )
                statuses.forEach { status ->
                    FilterChip(
                        selected = selectedRoleFilter == status.role,
                        onClick = { selectedRoleFilter = status.role },
                        label = { Text(status.displayName) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_loc_filter_${status.role}")
                    )
                }
            }
        }

        // Per-User Live Location Cards
        item {
            Text(
                text = "Kullanıcı Bazlı Canlı Konum (${statuses.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(statuses, key = { "loc_user_${it.role}" }) { status ->
            UserLiveLocationCard(
                status = status,
                pulseAlpha = pulseAlpha,
                timeFormatter = timeFormatter,
                onOpenMap = { log ->
                    openInMaps(log.latitude, log.longitude, "${status.displayName} - Canlı Konum")
                }
            )
        }

        // Live Movement Timeline ("X hareket etmeye başladı", "şimdi şu konumda", "durdu")
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timeline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Canlı Hareket Akışı (${filteredEvents.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (filteredEvents.isEmpty()) {
            item {
                Text(
                    text = "Henüz hareket olayı yok. Konum değiştikçe 'hareket etmeye başladı', 'şimdi şu konumda' ve 'durdu' bildirimleri burada anlık oluşur.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(filteredEvents.take(40), key = { it.id }) { event ->
                LocationTimelineEventCard(
                    event = event,
                    clockText = clockFormatter.format(Date(event.timestampMillis)),
                    onOpenMap = {
                        openInMaps(event.latitude, event.longitude, "${event.displayName} - ${event.addressLabel}")
                    }
                )
            }
        }

        // Raw GPS Log History
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Konum Kayıtları (${filteredLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (allLogs.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.adminClearCollection("locationLogs", "Konum geçmişi") },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("admin_clear_locations_button")
                    ) {
                        Text("Temizle")
                    }
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                Text(
                    text = "Henüz kayıtlı konum geçmişi yok.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(filteredLogs.take(60), key = { "loc_${it.id}" }) { log ->
                val displayName = resolveDisplayName(log.activeRole, log.userName, couple)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$displayName • ${log.addressLabel.ifBlank { "Konum" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%s • %.5f, %.5f • ±%.0fm",
                                    timeFormatter.format(Date(log.recordedAtMillis)),
                                    log.latitude,
                                    log.longitude,
                                    log.accuracyMeters
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { openInMaps(log.latitude, log.longitude, displayName) }) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = "Haritada Aç",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { viewModel.deleteLocationLog(log.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Konum Kaydını Sil",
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
private fun ProviderBadge(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (active) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LiveRouteRadarCard(
    points: List<LocationLog>,
    pulseScale: Float,
    pulseAlpha: Float,
    onOpenLatestInMaps: (LocationLog) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

    val spanMeters = remember(points) {
        if (points.size < 2) {
            0f
        } else {
            val minLat = points.minOf { it.latitude }
            val maxLat = points.maxOf { it.latitude }
            val minLon = points.minOf { it.longitude }
            val maxLon = points.maxOf { it.longitude }
            val widthM = distanceBetweenMeters(minLat, minLon, minLat, maxLon)
            val heightM = distanceBetweenMeters(minLat, minLon, maxLat, minLon)
            maxOf(widthM, heightM)
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Canlı Rota Radarı",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (points.size >= 2) {
                        "${points.size} nokta • ~${formatDistance(spanMeters)}"
                    } else if (points.size == 1) {
                        "1 canlı nokta"
                    } else {
                        "Veri bekleniyor"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = minOf(size.width, size.height) / 2f

                    // Concentric radar rings
                    listOf(0.33f, 0.66f, 1f).forEach { fraction ->
                        drawCircle(
                            color = gridColor.copy(alpha = 0.55f),
                            radius = maxRadius * fraction,
                            center = center,
                            style = Stroke(width = 1.5f)
                        )
                    }
                    // Crosshairs
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(0f, center.y),
                        end = Offset(size.width, center.y),
                        strokeWidth = 1.2f
                    )
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(center.x, 0f),
                        end = Offset(center.x, size.height),
                        strokeWidth = 1.2f
                    )

                    if (points.isNotEmpty()) {
                        val minLat = points.minOf { it.latitude }
                        val maxLat = points.maxOf { it.latitude }
                        val minLon = points.minOf { it.longitude }
                        val maxLon = points.maxOf { it.longitude }
                        val latSpan = (maxLat - minLat).coerceAtLeast(0.0004)
                        val lonSpan = (maxLon - minLon).coerceAtLeast(0.0004)

                        val mapped = points.map { p ->
                            val nx = if (points.size == 1) 0.5f else ((p.longitude - minLon) / lonSpan).toFloat()
                            val ny = if (points.size == 1) 0.5f else (1f - ((p.latitude - minLat) / latSpan).toFloat())
                            Offset(
                                x = nx * size.width,
                                y = ny * size.height
                            )
                        }

                        if (mapped.size >= 2) {
                            val trail = Path().apply {
                                moveTo(mapped.first().x, mapped.first().y)
                                for (i in 1 until mapped.size) {
                                    lineTo(mapped[i].x, mapped[i].y)
                                }
                            }
                            drawPath(
                                path = trail,
                                color = tertiaryColor,
                                style = Stroke(
                                    width = 6f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                            // Start marker
                            drawCircle(
                                color = tertiaryColor,
                                radius = 7f,
                                center = mapped.first()
                            )
                        }

                        // Historical breadcrumbs
                        mapped.dropLast(1).forEach { pt ->
                            drawCircle(
                                color = primaryColor.copy(alpha = 0.45f),
                                radius = 4.5f,
                                center = pt
                            )
                        }

                        // Animated pulsing current position marker
                        val current = mapped.last()
                        drawCircle(
                            color = primaryColor.copy(alpha = pulseAlpha * 0.4f),
                            radius = 12f * pulseScale,
                            center = current
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 10f,
                            center = current
                        )
                        drawCircle(
                            color = onPrimaryColor,
                            radius = 4f,
                            center = current
                        )
                    }
                }

                // Compass cardinal labels
                Text(
                    text = "K",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp)
                )
                Text(
                    text = "G",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                )
                Text(
                    text = "B",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                )
                Text(
                    text = "D",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                )

                if (points.isEmpty()) {
                    Text(
                        text = "Gerçek GPS noktası alındığında canlı rota çizilir",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            points.lastOrNull()?.let { latest ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Son: ${latest.addressLabel.ifBlank { "Konum" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onOpenLatestInMaps(latest) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Harita", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun UserLiveLocationCard(
    status: UserLiveLocationStatus,
    pulseAlpha: Float,
    timeFormatter: SimpleDateFormat,
    onOpenMap: (LocationLog) -> Unit
) {
    val latest = status.latestLog
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        tonalElevation = if (status.isMovingNow) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_loc_user_${status.role}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (status.isMovingNow) {
                        MaterialTheme.colorScheme.primary
                    } else if (status.isActiveProfile) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (status.isMovingNow) {
                                Icons.AutoMirrored.Rounded.DirectionsWalk
                            } else {
                                Icons.Rounded.LocationOn
                            },
                            contentDescription = null,
                            tint = if (status.isMovingNow) {
                                MaterialTheme.colorScheme.onPrimary
                            } else if (status.isActiveProfile) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = status.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (status.isActiveProfile) {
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(if (status.isMovingNow) pulseAlpha else 1f)
                                .clip(CircleShape)
                                .background(
                                    if (status.isMovingNow) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                        )
                        Text(
                            text = if (status.isMovingNow) {
                                "Hareket Halinde • ${status.movingDurationMinutes} dk"
                            } else {
                                "Sabit • ${formatLocationSecondsAgo(status.lastFixSecondsAgo)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (status.isMovingNow) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (status.isMovingNow) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                if (latest != null) {
                    IconButton(onClick = { onOpenMap(latest) }) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = "Haritada Aç",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (latest == null) {
                Text(
                    text = "Bu kullanıcı için henüz konum sinyali alınmadı.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Şu anki konum: ${latest.addressLabel.ifBlank { "Konum alındı" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (status.isMovingNow && status.originAddress.isNotBlank()) {
                    Text(
                        text = "Çıkış noktası: ${status.originAddress}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryChip(
                        label = "Hız",
                        value = String.format(Locale.US, "%.1f km/sa", status.speedKmh),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryChip(
                        label = "Yön",
                        value = status.bearingLabel,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryChip(
                        label = "Bugün Yol",
                        value = formatDistance(status.totalDistanceTodayMeters),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = String.format(
                        Locale.US,
                        "%.5f, %.5f • ±%.0fm (%s) • %s",
                        latest.latitude,
                        latest.longitude,
                        latest.accuracyMeters,
                        latest.provider.uppercase(Locale.US),
                        timeFormatter.format(Date(latest.recordedAtMillis))
                    ),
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
private fun LocationTimelineEventCard(
    event: LocationTimelineEvent,
    clockText: String,
    onOpenMap: () -> Unit
) {
    val icon = when (event.type) {
        LocationEventType.STARTED_MOVING -> Icons.Rounded.PlayArrow
        LocationEventType.MOVING_UPDATE -> Icons.AutoMirrored.Rounded.DirectionsWalk
        LocationEventType.STOPPED -> Icons.Rounded.PauseCircle
        LocationEventType.INITIAL_FIX -> Icons.Rounded.LocationOn
    }
    val containerTint = when (event.type) {
        LocationEventType.STARTED_MOVING -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        LocationEventType.MOVING_UPDATE -> MaterialTheme.colorScheme.surface
        LocationEventType.STOPPED -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        LocationEventType.INITIAL_FIX -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    val badgeColor = when (event.type) {
        LocationEventType.STARTED_MOVING -> MaterialTheme.colorScheme.primary
        LocationEventType.MOVING_UPDATE -> MaterialTheme.colorScheme.tertiary
        LocationEventType.STOPPED -> MaterialTheme.colorScheme.onSurfaceVariant
        LocationEventType.INITIAL_FIX -> MaterialTheme.colorScheme.secondary
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerTint,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_loc_event_${event.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = event.headline,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$clockText • ${event.detail}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onOpenMap) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = "Haritada Aç",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TelemetryChip(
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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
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
