package com.example.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CountdownEvent
import com.example.data.CoupleBundle
import com.example.data.CoupleQuestion
import com.example.data.CoupleSpace
import com.example.ui.theme.HeroDeepBurgundy
import com.example.ui.theme.HeroWineMid
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    bundle: CoupleBundle,
    onSendLovePulse: (CoupleSpace) -> Unit,
    onSendLoveTouch: (CoupleSpace, String, String) -> Unit,
    onUpdateMoodStatus: (CoupleSpace, String, String) -> Unit,
    onAddCountdown: (String, Long, String) -> Unit,
    onAnswerQuestion: (CoupleSpace, CoupleQuestion, String) -> Unit,
    onAddQuestion: (String) -> Unit,
    onUpdateStartDate: (CoupleSpace, Long) -> Unit,
    onPinWidget: () -> Unit,
    onOpenProfile: () -> Unit,
    onRequestSecretAdmin: () -> Unit
) {
    val couple = bundle.couple ?: return
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var showMoodDialog by remember { mutableStateOf(false) }
    var showAddCountdownDialog by remember { mutableStateOf(false) }
    var showStartDateDialog by remember { mutableStateOf(false) }
    var pulseTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(secretTapCount) {
        if (secretTapCount > 0) {
            delay(2500L)
            secretTapCount = 0
        }
    }

    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger) {
            delay(250L)
            pulseTrigger = false
        }
    }

    val heartScale by animateFloatAsState(
        targetValue = if (pulseTrigger) 1.24f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pulse_heart"
    )

    val isOwner = couple.activeRole == "OWNER"
    val myMood = if (isOwner) couple.ownerMood else couple.partnerMood
    val myStatus = if (isOwner) couple.ownerStatus else couple.partnerStatus

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale("tr")) }
    val diffMillis = max(0L, nowMillis - couple.startDateMillis)
    val totalSeconds = diffMillis / 1000L
    val days = totalSeconds / 86400L
    val hours = (totalSeconds % 86400L) / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L

    val (yearsPart, monthsPart, daysPart) = remember(couple.startDateMillis, days) {
        computeYmdBreakdown(couple.startDateMillis, nowMillis)
    }
    val nextMilestone = remember(days) {
        val milestones = listOf(30L, 100L, 180L, 365L, 500L, 730L, 1000L, 1460L, 1825L, 2000L, 3650L)
        milestones.firstOrNull { it > days } ?: (((days / 365L) + 1L) * 365L)
    }
    val milestoneProgress = (days.toFloat() / nextMilestone.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Gamfer Secret-Trigger Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {
                                    secretTapCount += 1
                                    if (secretTapCount >= 5) {
                                        secretTapCount = 0
                                        onRequestSecretAdmin()
                                    }
                                },
                                onLongClick = {
                                    secretTapCount = 0
                                    onRequestSecretAdmin()
                                }
                            )
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("gamfer_secret_header")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Gamfer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = couple.coupleName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${couple.ownerName} ❤️ ${couple.partnerName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("active_user_badge")
                        ) {
                            Text(
                                text = if (isOwner) couple.ownerName else couple.partnerName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier.testTag("home_open_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Bizim Profilimiz ve Şifre Ayarları",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 2. Hero Aşk Sayacı Card
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("love_counter_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_couple_hero),
                            contentDescription = stringResource(R.string.content_desc_hero_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            HeroDeepBurgundy.copy(alpha = 0.72f),
                                            HeroWineMid.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "AŞK SAYACIMIZ",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFFD9E2),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$days Gün",
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                            Text(
                                text = "$yearsPart Yıl • $monthsPart Ay • $daysPart Gün",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFFDCC2)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CounterUnitPill(value = days.toString(), label = "Gün", modifier = Modifier.weight(1f))
                                CounterUnitPill(value = String.format("%02d", hours), label = "Saat", modifier = Modifier.weight(1f))
                                CounterUnitPill(value = String.format("%02d", minutes), label = "Dakika", modifier = Modifier.weight(1f))
                                CounterUnitPill(value = String.format("%02d", seconds), label = "Saniye", modifier = Modifier.weight(1f))
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Başlangıç: ${dateFormatter.format(Date(couple.startDateMillis))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFD9E2)
                                    )
                                    Text(
                                        text = "Hedef: $nextMilestone. Gün",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFDCC2),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { milestoneProgress },
                                    color = Color(0xFFFFB1C8),
                                    trackColor = Color.White.copy(alpha = 0.22f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = { showStartDateDialog = true },
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_love_start_date_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarToday,
                                            contentDescription = null,
                                            tint = Color(0xFFFFDCC2),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Tarih Seç",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onPinWidget,
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pin_love_widget_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Widgets,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD9E2),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Ana Ekran Widget",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Seni Özledim Live Love Pulse + Quick Touches Card
            item {
                val quickTouches = remember {
                    listOf(
                        "💋" to "Öpücük",
                        "🤗" to "Sarılma",
                        "🔥" to "Tutku",
                        "☕" to "Kahve Sözü",
                        "🌙" to "İyi Geceler"
                    )
                }
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Canlı Özlem Sinyali 💓",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Toplam ${couple.pulseCount} kalp gönderildi",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (couple.lastPulseByName.isNotBlank()) {
                                    val touchSummary = if (couple.lastTouchLabel.isNotBlank()) {
                                        "${couple.lastPulseByName}: ${couple.lastTouchEmoji} ${couple.lastTouchLabel}"
                                    } else {
                                        "Son gönderen: ${couple.lastPulseByName}"
                                    }
                                    Text(
                                        text = touchSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Button(
                                onClick = {
                                    pulseTrigger = true
                                    onSendLovePulse(couple)
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .scale(heartScale)
                                    .height(50.dp)
                                    .testTag("send_love_pulse_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Seni Özledim")
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(quickTouches) { (emoji, label) ->
                                Surface(
                                    onClick = {
                                        pulseTrigger = true
                                        onSendLoveTouch(couple, emoji, label)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier.testTag("quick_touch_$label")
                                ) {
                                    Text(
                                        text = "$emoji $label",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Anlık Ruh Hali & Durum
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    imageVector = Icons.Rounded.Mood,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Anlık Ruh Hali & Durum",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = { showMoodDialog = true },
                                modifier = Modifier.testTag("edit_mood_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Durumum")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PartnerMoodTile(
                                name = couple.ownerName,
                                mood = couple.ownerMood,
                                status = couple.ownerStatus,
                                isMe = isOwner,
                                modifier = Modifier.weight(1f)
                            )
                            PartnerMoodTile(
                                name = couple.partnerName,
                                mood = couple.partnerMood,
                                status = couple.partnerStatus,
                                isMe = !isOwner,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 4.5 İkimizin Sorusu (Günün Çift Sorusu)
            item {
                CoupleQuestionCard(
                    couple = couple,
                    questions = bundle.questions,
                    onAnswerQuestion = onAnswerQuestion,
                    onAddQuestion = onAddQuestion
                )
            }

            // 5. Özel Günler & Geri Sayım
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Özel Günler & Geri Sayım",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { showAddCountdownDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_countdown_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tarih Ekle")
                    }
                }
            }

            if (bundle.countdowns.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Yıl dönümü, doğum günü veya tatil planınız için geri sayım ekleyin!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(bundle.countdowns, key = { it.id }) { event ->
                    CountdownRowCard(event = event, nowMillis = nowMillis, dateFormatter = dateFormatter)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showMoodDialog) {
        MoodEditDialog(
            initialMood = myMood,
            initialStatus = myStatus,
            onDismiss = { showMoodDialog = false },
            onSave = { m, s ->
                onUpdateMoodStatus(couple, m, s)
                showMoodDialog = false
            }
        )
    }

    if (showAddCountdownDialog) {
        AddCountdownDialog(
            onDismiss = { showAddCountdownDialog = false },
            onSave = { title, targetMillis, emoji ->
                onAddCountdown(title, targetMillis, emoji)
                showAddCountdownDialog = false
            }
        )
    }

    if (showStartDateDialog) {
        StartDatePresetDialog(
            currentStartMillis = couple.startDateMillis,
            onDismiss = { showStartDateDialog = false },
            onSelectDate = { newMillis ->
                onUpdateStartDate(couple, newMillis)
                showStartDateDialog = false
            }
        )
    }
}

@Composable
private fun CounterUnitPill(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFFD9E2)
            )
        }
    }
}

@Composable
private fun PartnerMoodTile(
    name: String,
    mood: String,
    status: String,
    isMe: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isMe) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isMe) "$name (Sen)" else name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mood.ifBlank { "Mutlu 😊" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = status.ifBlank { "Durum yazılmadı" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CountdownRowCard(
    event: CountdownEvent,
    nowMillis: Long,
    dateFormatter: SimpleDateFormat
) {
    val diffDays = ((event.targetDateMillis - nowMillis) / 86_400_000L).toInt()
    val badgeText = when {
        diffDays > 0 -> "$diffDays gün kaldı"
        diffDays == 0 -> "Bugün! 🎉"
        else -> "${-diffDays} gün geçti"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = event.emoji.ifBlank { "📅" }, style = MaterialTheme.typography.titleLarge)
                    }
                }
                Column {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dateFormatter.format(Date(event.targetDateMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoodEditDialog(
    initialMood: String,
    initialStatus: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val moodOptions = listOf("Aşık 😍", "Mutlu 😊", "Özledim 🥺", "Yorgun 😴", "Kahve Lazım ☕", "Sarılmak İstiyorum 🫂")
    var selectedMood by remember { mutableStateOf(initialMood.ifBlank { moodOptions.first() }) }
    var statusText by remember { mutableStateOf(initialStatus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ruh Halini Güncelle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    moodOptions.forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text(mood) }
                        )
                    }
                }
                OutlinedTextField(
                    value = statusText,
                    onValueChange = { statusText = it.take(120) },
                    label = { Text("Sevgiline Kısa Not / Durum") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedMood, statusText) }) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddCountdownDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, targetMillis: Long, emoji: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("💍") }
    var targetMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 86_400_000L * 30) }
    var showPicker by remember { mutableStateOf(false) }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale("tr")) }
    val emojis = listOf("💍", "🎂", "✈️", "🌹", "🎉", "🥂")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Özel Gün Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Etkinlik Adı (Örn: Yıl Dönümü)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojis.forEach { e ->
                        FilterChip(
                            selected = emoji == e,
                            onClick = { emoji = e },
                            label = { Text(e) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tarih: ${dateFormatter.format(Date(targetMillis))}")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, targetMillis, emoji) },
                enabled = title.isNotBlank()
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = targetMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { targetMillis = it }
                    showPicker = false
                }) { Text("Seç") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("İptal") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

private fun computeYmdBreakdown(startMillis: Long, endMillis: Long): Triple<Int, Int, Int> {
    if (endMillis <= startMillis) return Triple(0, 0, 0)
    val startCal = Calendar.getInstance().apply { timeInMillis = startMillis }
    val endCal = Calendar.getInstance().apply { timeInMillis = endMillis }

    var years = endCal.get(Calendar.YEAR) - startCal.get(Calendar.YEAR)
    var months = endCal.get(Calendar.MONTH) - startCal.get(Calendar.MONTH)
    var days = endCal.get(Calendar.DAY_OF_MONTH) - startCal.get(Calendar.DAY_OF_MONTH)

    if (days < 0) {
        months -= 1
        val prevMonth = Calendar.getInstance().apply {
            timeInMillis = endMillis
            add(Calendar.MONTH, -1)
        }
        days += prevMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    if (months < 0) {
        years -= 1
        months += 12
    }
    return Triple(max(0, years), max(0, months), max(0, days))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartDatePresetDialog(
    currentStartMillis: Long,
    onDismiss: () -> Unit,
    onSelectDate: (Long) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFormatter = remember { SimpleDateFormat("dd MMMM yyyy", Locale("tr")) }
    val latestValentinesMillis = remember {
        val now = Calendar.getInstance()
        val valCal = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.FEBRUARY)
            set(Calendar.DAY_OF_MONTH, 14)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (after(now)) add(Calendar.YEAR, -1)
        }
        valCal.timeInMillis
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aşk Sayacı Başlangıç Tarihi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Mevcut tarih: ${dateFormatter.format(Date(currentStartMillis))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { onSelectDate(latestValentinesMillis) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_valentines_day_button")
                ) {
                    Text("💘 Sevgililer Günü (14 Şubat)")
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_custom_meeting_date_button")
                ) {
                    Text("📅 Tanışma Tarihini Takvimden Seç")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = currentStartMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onSelectDate(it) }
                    showDatePicker = false
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("İptal") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
