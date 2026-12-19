package com.example.ui.admin

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BucketItem
import com.example.data.CountdownEvent
import com.example.data.CoupleBundle
import com.example.data.CoupleMemory
import com.example.data.CoupleSpace
import com.example.data.LoveNote
import com.example.location.LiveLocationRuntimeStatus
import com.example.steps.StepSensorKind
import com.example.ui.GamferViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecretAdminPinDialog(
    expectedPin: String,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Gizli Yönetim Paneli") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tüm verileri düzenlemek, çark dilimleri eklemek ve anlık konumu görmek için yönetici PIN kodunu girin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.take(12)
                        isError = false
                    },
                    label = { Text("Yönetici PIN") },
                    singleLine = true,
                    isError = isError,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    supportingText = if (isError) {
                        { Text("Hatalı PIN kodu", color = MaterialTheme.colorScheme.error) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_pin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pinInput == expectedPin) {
                        onVerified()
                    } else {
                        isError = true
                    }
                },
                modifier = Modifier.testTag("admin_pin_confirm_button")
            ) {
                Text("Giriş")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecretAdminScreen(
    bundle: CoupleBundle,
    viewModel: GamferViewModel,
    hasLocationPermission: Boolean,
    locationRuntimeStatus: LiveLocationRuntimeStatus,
    onRequestLocationPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onRefreshLocationNow: () -> Unit,
    hasActivityPermission: Boolean,
    stepSensorKind: StepSensorKind,
    onRequestActivityPermission: () -> Unit,
    onResetStepBaseline: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val couple = bundle.couple ?: run {
        onClose()
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Genel & Şifre",
        "Konum Takibi",
        "Adım Sayar",
        "Çarklar (${bundle.wheelSlices.size})",
        "Notlar & Anılar",
        "Sohbet (${bundle.chatMessages.size})",
        "Hayaller & Tarihler",
        "Sorular & Kavanoz"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Gizli Admin Paneli",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Konum, Adım, Çark, Şifre & Kontrol",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_admin_panel_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Admin Panelini Kapat")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("admin_tab_$index")
                        )
                    }
                }

                when (selectedTab) {
                    0 -> AdminGeneralSection(
                        couple = couple,
                        viewModel = viewModel
                    )
                    1 -> AdminLocationSection(
                        bundle = bundle,
                        hasLocationPermission = hasLocationPermission,
                        runtimeStatus = locationRuntimeStatus,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onOpenLocationSettings = onOpenLocationSettings,
                        onRefreshLocationNow = onRefreshLocationNow,
                        viewModel = viewModel
                    )
                    2 -> AdminStepCounterSection(
                        bundle = bundle,
                        hasActivityPermission = hasActivityPermission,
                        sensorKind = stepSensorKind,
                        onRequestActivityPermission = onRequestActivityPermission,
                        onResetBaseline = onResetStepBaseline,
                        viewModel = viewModel
                    )
                    3 -> AdminWheelSection(
                        bundle = bundle,
                        viewModel = viewModel
                    )
                    4 -> AdminNotesAndMemoriesSection(
                        bundle = bundle,
                        viewModel = viewModel
                    )
                    5 -> AdminChatSection(
                        bundle = bundle,
                        viewModel = viewModel
                    )
                    6 -> AdminGoalsAndCountdownsSection(
                        bundle = bundle,
                        viewModel = viewModel
                    )
                    7 -> AdminQuestionsAndJarSection(
                        bundle = bundle,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminGeneralSection(
    couple: CoupleSpace,
    viewModel: GamferViewModel
) {
    var coupleName by remember(couple.id, couple.coupleName) { mutableStateOf(couple.coupleName) }
    var ownerName by remember(couple.id, couple.ownerName) { mutableStateOf(couple.ownerName) }
    var partnerName by remember(couple.id, couple.partnerName) { mutableStateOf(couple.partnerName) }
    var startDateMillis by remember(couple.id, couple.startDateMillis) { mutableLongStateOf(couple.startDateMillis) }
    var adminPin by remember(couple.id, couple.adminPin) { mutableStateOf(couple.adminPin) }
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmResetAll by remember { mutableStateOf(false) }
    var editingPasswordRole by remember { mutableStateOf<String?>(null) }
    val dateFormatter = remember { SimpleDateFormat("dd MMMM yyyy", Locale("tr")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "İlişki & Sayaç Ayarlarını Düzelt",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = coupleName,
                        onValueChange = { coupleName = it.take(60) },
                        label = { Text("Çift Alanı Adı") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it.take(40) },
                            label = { Text("1. Partner Adı") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = partnerName,
                            onValueChange = { partnerName = it.take(40) },
                            label = { Text("2. Partner Adı") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Aşk Sayacı Başlangıcı: ${dateFormatter.format(Date(startDateMillis))}")
                    }
                    OutlinedTextField(
                        value = adminPin,
                        onValueChange = { adminPin = it.filter { c -> c.isLetterOrDigit() }.take(12) },
                        label = { Text("Gizli Admin PIN (4-12 karakter)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.adminUpdateCoupleSettings(
                                couple = couple,
                                coupleName = coupleName,
                                ownerName = ownerName,
                                partnerName = partnerName,
                                startDateMillis = startDateMillis,
                                adminPin = adminPin
                            )
                        },
                        enabled = coupleName.isNotBlank() && ownerName.isNotBlank() && partnerName.isNotBlank() && adminPin.length >= 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_save_settings_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ayarları Kaydet")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Güvenlik, Sayaç & Profil İşlemleri",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { viewModel.adminResetPulseCounter(couple) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Özlem Kalp Sayacını Sıfırla (Şu an: ${couple.pulseCount})")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { editingPasswordRole = "OWNER" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_reset_owner_password_button")
                        ) {
                            Text("${couple.ownerName} Şifre", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { editingPasswordRole = "PARTNER" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_reset_partner_password_button")
                        ) {
                            Text("${couple.partnerName} Şifre", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.setSpicyWheelPinLocked(couple, !couple.spicyWheelPinLocked) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (couple.spicyWheelPinLocked) "+18 Çark PIN Kilidini Kaldır" else "+18 Çarkı PIN ile Kilitle")
                    }
                    if (couple.appLockEnabled) {
                        OutlinedButton(
                            onClick = { viewModel.disableAppLock(couple) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Uygulama İçi Giriş Şifresini Kaldır")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tehlikeli Bölge",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Tüm notları, anıları, sohbeti, konum kayıtlarını ve çark verilerini sıfırlayarak uygulamayı ilk kurulum haline döndürür.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(
                        onClick = { confirmResetAll = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tüm Verileri Sıfırla & Yeniden Başlat")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = startDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { startDateMillis = it }
                    showDatePicker = false
                }) { Text("Seç") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("İptal") } }
        ) {
            DatePicker(state = state)
        }
    }

    if (confirmResetAll) {
        AlertDialog(
            onDismissRequest = { confirmResetAll = false },
            title = { Text("Tüm Verileri Sıfırla?") },
            text = { Text("Bu işlem geri alınamaz. Tüm anılar, sohbetler, konum kayıtları, notlar ve çark verileri sıfırlanacaktır.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.adminResetAllToDefaults()
                        confirmResetAll = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Evet, Sıfırla") }
            },
            dismissButton = { TextButton(onClick = { confirmResetAll = false }) { Text("İptal") } }
        )
    }

    editingPasswordRole?.let { targetRole ->
        val targetName = if (targetRole == "OWNER") couple.ownerName else couple.partnerName
        var newPass by remember(targetRole) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editingPasswordRole = null },
            title = { Text("$targetName Giriş Şifresini Güncelle") },
            text = {
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it.take(32) },
                    label = { Text("Yeni Şifre (en az 4 karakter)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateUserPassword(couple, targetRole, newPass.trim())
                        editingPasswordRole = null
                    },
                    enabled = newPass.trim().length >= 4
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { editingPasswordRole = null }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun AdminNotesAndMemoriesSection(
    bundle: CoupleBundle,
    viewModel: GamferViewModel
) {
    var editingNote by remember { mutableStateOf<LoveNote?>(null) }
    var editingMemory by remember { mutableStateOf<CoupleMemory?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("notes", "Tüm notlar") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) { Text("Notları Sil", maxLines = 1) }
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("memories", "Tüm anılar") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) { Text("Anıları Sil", maxLines = 1) }
            }
        }

        item {
            Text("Aşk Notları (${bundle.notes.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(bundle.notes, key = { "note_${it.id}" }) { note ->
            AdminRowCard(
                title = note.title.ifBlank { note.content.take(32) },
                subtitle = "${note.authorName} • ${note.content.take(60)}",
                onEdit = { editingNote = note },
                onDelete = { viewModel.deleteNote(note.id) }
            )
        }

        item {
            Text("Anılar (${bundle.memories.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }
        items(bundle.memories, key = { "mem_${it.id}" }) { mem ->
            val photoInfo = if (mem.photoPaths.isNotEmpty()) "${mem.photoPaths.size} foto • " else ""
            AdminRowCard(
                title = mem.title,
                subtitle = "$photoInfo${mem.moodTag} • ${mem.location.ifBlank { mem.authorName }}",
                onEdit = { editingMemory = mem },
                onDelete = { viewModel.deleteMemory(mem.id) }
            )
        }
    }

    editingNote?.let { target ->
        var title by remember { mutableStateOf(target.title) }
        var content by remember { mutableStateOf(target.content) }
        var pinned by remember { mutableStateOf(target.pinned) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text("Notu Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Başlık") })
                    OutlinedTextField(value = content, onValueChange = { content = it.take(1000) }, label = { Text("İçerik") }, minLines = 3)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                        Text("Sabitli Not")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateNote(target, title, content, target.colorTag, pinned)
                        editingNote = null
                    },
                    enabled = content.isNotBlank()
                ) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { editingNote = null }) { Text("İptal") } }
        )
    }

    editingMemory?.let { target ->
        var title by remember { mutableStateOf(target.title) }
        var story by remember { mutableStateOf(target.story) }
        var location by remember { mutableStateOf(target.location) }
        var favorite by remember { mutableStateOf(target.favorite) }
        AlertDialog(
            onDismissRequest = { editingMemory = null },
            title = { Text("Anıyı Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Başlık") })
                    OutlinedTextField(value = story, onValueChange = { story = it.take(1500) }, label = { Text("Hikaye") }, minLines = 3)
                    OutlinedTextField(value = location, onValueChange = { location = it.take(80) }, label = { Text("Mekan") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = favorite, onCheckedChange = { favorite = it })
                        Text("Favori Anı")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateMemory(target, title, story, location, target.memoryDateMillis, target.moodTag, favorite)
                        editingMemory = null
                    },
                    enabled = title.isNotBlank() && story.isNotBlank()
                ) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { editingMemory = null }) { Text("İptal") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminGoalsAndCountdownsSection(
    bundle: CoupleBundle,
    viewModel: GamferViewModel
) {
    var editingBucket by remember { mutableStateOf<BucketItem?>(null) }
    var editingCountdown by remember { mutableStateOf<CountdownEvent?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("bucketItems", "Tüm hayaller") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Hayalleri Temizle") }
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("countdowns", "Tüm özel günler") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Tarihleri Temizle") }
            }
        }

        item {
            Text("Hayal Listesi (${bundle.bucketItems.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(bundle.bucketItems, key = { "b_${it.id}" }) { item ->
            AdminRowCard(
                title = item.title,
                subtitle = "${item.category} • ${if (item.completed) "Tamamlandı" else "Bekliyor"}",
                onEdit = { editingBucket = item },
                onDelete = { viewModel.deleteBucketItem(item.id) }
            )
        }

        item {
            Text("Özel Günler (${bundle.countdowns.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }
        items(bundle.countdowns, key = { "cd_${it.id}" }) { cd ->
            AdminRowCard(
                title = "${cd.emoji} ${cd.title}",
                subtitle = SimpleDateFormat("dd MMM yyyy", Locale("tr")).format(Date(cd.targetDateMillis)),
                onEdit = { editingCountdown = cd },
                onDelete = { viewModel.deleteCountdown(cd.id) }
            )
        }
    }

    editingBucket?.let { target ->
        var title by remember { mutableStateOf(target.title) }
        var category by remember { mutableStateOf(target.category) }
        var completed by remember { mutableStateOf(target.completed) }
        AlertDialog(
            onDismissRequest = { editingBucket = null },
            title = { Text("Hayali Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Başlık") })
                    OutlinedTextField(value = category, onValueChange = { category = it.take(30) }, label = { Text("Kategori") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = completed, onCheckedChange = { completed = it })
                        Text("Tamamlandı")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateBucketItem(target, title, category, completed, target.completedByName)
                        editingBucket = null
                    },
                    enabled = title.isNotBlank()
                ) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { editingBucket = null }) { Text("İptal") } }
        )
    }

    editingCountdown?.let { target ->
        var title by remember { mutableStateOf(target.title) }
        var emoji by remember { mutableStateOf(target.emoji) }
        AlertDialog(
            onDismissRequest = { editingCountdown = null },
            title = { Text("Özel Günü Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(60) }, label = { Text("Başlık") })
                    OutlinedTextField(value = emoji, onValueChange = { emoji = it.take(12) }, label = { Text("Emoji") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCountdown(target, title, target.targetDateMillis, emoji)
                        editingCountdown = null
                    },
                    enabled = title.isNotBlank()
                ) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { editingCountdown = null }) { Text("İptal") } }
        )
    }
}
