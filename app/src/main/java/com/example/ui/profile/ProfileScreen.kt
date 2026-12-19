package com.example.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CoupleBundle
import com.example.data.CoupleSpace
import com.example.data.WHEEL_MODE_SPICY_18
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

private data class CoupleBadge(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    bundle: CoupleBundle,
    onVerifyUserPassword: (CoupleSpace, role: String, password: String) -> Boolean,
    onUpdateUserPassword: (CoupleSpace, role: String, newPassword: String) -> Unit,
    onLogout: (CoupleSpace) -> Unit,
    onSetAppLockPin: (CoupleSpace, String) -> Unit,
    onDisableAppLock: (CoupleSpace) -> Unit,
    onVerifyAppLockPin: (CoupleSpace, String) -> Boolean,
    onPinWidget: () -> Unit,
    onRequestSecretAdmin: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }

    val couple = bundle.couple ?: return
    val isOwner = couple.activeRole == "OWNER"
    val activeName = if (isOwner) couple.ownerName else couple.partnerName
    val dateFormatter = remember { SimpleDateFormat("dd MMMM yyyy", Locale("tr")) }
    val daysTogether = max(0L, (System.currentTimeMillis() - couple.startDateMillis) / 86_400_000L)

    var showSetupPinDialog by remember { mutableStateOf(false) }
    var showDisablePinDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }

    val badges = remember(bundle, daysTogether) {
        listOf(
            CoupleBadge("✨", "İlk Kıvılcım", "7+ Gün Birliktelik", daysTogether >= 7),
            CoupleBadge("💯", "100. Gün", "100+ Günlük Bağ", daysTogether >= 100),
            CoupleBadge("💍", "1. Yıl", "365+ Günlük Aşk", daysTogether >= 365),
            CoupleBadge("💓", "Kalp Elçisi", "10+ Özlem Sinyali", couple.pulseCount >= 10),
            CoupleBadge("🎡", "Karar Ustası", "Çark Çevirme", bundle.spinHistory.isNotEmpty()),
            CoupleBadge("🔥", "Tutku Kaşifi", "+18 Çark Çevirme", bundle.spinHistory.any { it.wheelMode == WHEEL_MODE_SPICY_18 }),
            CoupleBadge("💬", "Açık Kalpler", "Sohbet & Soru", bundle.chatMessages.isNotEmpty()),
            CoupleBadge("📸", "Anı Koleksiyonu", "1+ Kayıtlı Anı", bundle.memories.isNotEmpty())
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("profile_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Geri"
                            )
                        }
                    }
                    Text(
                        text = "Bizim Profilimiz",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Couple Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            text = couple.coupleName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${couple.ownerName} ❤️ ${couple.partnerName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Başlangıç: ${dateFormatter.format(Date(couple.startDateMillis))}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MiniStat("${bundle.notes.size}", "Not")
                            MiniStat("${bundle.memories.size}", "Anı")
                            MiniStat("${bundle.chatMessages.size}", "Mesaj")
                            MiniStat("${bundle.bucketItems.size}", "Hayal")
                        }
                    }
                }
            }

            // Uygulama İçi Şifre (PIN Lock) Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (couple.appLockEnabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Uygulama İçi Şifre (PIN Kilidi)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (couple.appLockEnabled) {
                                "Uygulama açılışında ve arka plandan dönüşlerde şifre soruluyor 🔒"
                            } else {
                                "Özel anılarınızı ve sohbetinizi korumak için 4-8 haneli uygulama şifresi belirleyebilirsiniz."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showSetupPinDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_set_app_pin_button")
                            ) {
                                Text(if (couple.appLockEnabled) "Şifreyi Değiştir" else "Şifre Oluştur")
                            }
                            if (couple.appLockEnabled) {
                                OutlinedButton(
                                    onClick = { showDisablePinDialog = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("profile_disable_app_pin_button")
                                ) {
                                    Text("Şifreyi Kaldır")
                                }
                            }
                        }
                    }
                }
            }

            // Account & Session Card (No manual partner toggle)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Hesap & Oturum",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Şu an '$activeName' hesabıyla giriş yapıldı. " +
                                if (couple.loggedInRole == couple.activeRole) {
                                    "Otomatik giriş açık; uygulama tekrar açıldığında doğrudan bu hesaba girilir."
                                } else {
                                    "Bu oturum sadece şimdilik açık."
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { showChangePasswordDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_change_password_button")
                        ) {
                            Icon(Icons.Rounded.Password, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("$activeName Şifresini Değiştir")
                        }
                        Button(
                            onClick = { onLogout(couple) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Çıkış Yap (Kullanıcı Değiştir)")
                        }
                    }
                }
            }

            // Couple Milestone Badges Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aşk Rozetlerimiz 🏆",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${badges.count { it.unlocked }} / ${badges.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            badges.forEach { badge ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (badge.unlocked) {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (badge.unlocked) badge.emoji else "🔒",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Column {
                                            Text(
                                                text = badge.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (badge.unlocked) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                            Text(
                                                text = badge.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Home Screen Widget Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Ana Ekran Aşk Sayacı Bileşeni",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sevgililer Günü veya tanışma tarihinizden itibaren geçen süreyi gün, saat ve dakika olarak telefonunun ana ekranında göster.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onPinWidget,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_pin_widget_button")
                        ) {
                            Icon(Icons.Rounded.Widgets, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ana Ekrana Widget Ekle")
                        }
                    }
                }
            }

            // Subtle Secret Footer Trigger (Long-press opens Secret Admin PIN dialog)
            item {
                Text(
                    text = "Gamfer v1.0 • İkimizin Dünyası",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onRequestSecretAdmin
                        )
                        .padding(vertical = 18.dp)
                        .testTag("profile_secret_footer")
                )
            }
        }
    }

    if (showSetupPinDialog) {
        SetupAppPinDialog(
            requireCurrentPin = couple.appLockEnabled,
            onVerifyCurrent = { onVerifyAppLockPin(couple, it) },
            onDismiss = { showSetupPinDialog = false },
            onSaveNewPin = { newPin ->
                onSetAppLockPin(couple, newPin)
                showSetupPinDialog = false
            }
        )
    }

    if (showDisablePinDialog) {
        DisableAppPinDialog(
            onVerifyCurrent = { onVerifyAppLockPin(couple, it) },
            onDismiss = { showDisablePinDialog = false },
            onConfirmedDisable = {
                onDisableAppLock(couple)
                showDisablePinDialog = false
            }
        )
    }

    if (showChangePasswordDialog) {
        ChangeUserPasswordDialog(
            displayName = activeName,
            onVerifyCurrent = { current -> onVerifyUserPassword(couple, couple.activeRole, current) },
            onDismiss = { showChangePasswordDialog = false },
            onSaveNewPassword = { newPass ->
                onUpdateUserPassword(couple, couple.activeRole, newPass)
                showChangePasswordDialog = false
            }
        )
    }
}

@Composable
private fun ChangeUserPasswordDialog(
    displayName: String,
    onVerifyCurrent: (String) -> Boolean,
    onDismiss: () -> Unit,
    onSaveNewPassword: (String) -> Unit
) {
    var currentPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$displayName Şifresini Değiştir") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = currentPass,
                    onValueChange = { currentPass = it.take(32); errorMsg = null },
                    label = { Text("Mevcut Şifre") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPass,
                    onValueChange = { newPass = it.take(32); errorMsg = null },
                    label = { Text("Yeni Şifre (en az 4 karakter)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it.take(32); errorMsg = null },
                    label = { Text("Yeni Şifre Tekrar") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        !onVerifyCurrent(currentPass) -> errorMsg = "Mevcut şifre hatalı."
                        newPass.trim().length < 4 -> errorMsg = "Yeni şifre en az 4 karakter olmalı."
                        newPass.trim() != confirmPass.trim() -> errorMsg = "Yeni şifreler eşleşmiyor."
                        else -> onSaveNewPassword(newPass.trim())
                    }
                }
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun SetupAppPinDialog(
    requireCurrentPin: Boolean,
    onVerifyCurrent: (String) -> Boolean,
    onDismiss: () -> Unit,
    onSaveNewPin: (String) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (requireCurrentPin) "Uygulama Şifresini Değiştir" else "Uygulama Şifresi Oluştur 🔒") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (requireCurrentPin) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = {
                            currentPin = it.filter { c -> c.isDigit() }.take(8)
                            errorMsg = null
                        },
                        label = { Text("Mevcut Şifre") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        newPin = it.filter { c -> c.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text("Yeni Şifre (4-8 rakam)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_app_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter { c -> c.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text("Yeni Şifre Tekrar") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_app_pin_confirm_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        requireCurrentPin && !onVerifyCurrent(currentPin) -> {
                            errorMsg = "Mevcut şifre hatalı."
                        }
                        newPin.length < 4 -> {
                            errorMsg = "Şifre en az 4 rakam olmalı."
                        }
                        newPin != confirmPin -> {
                            errorMsg = "Şifreler eşleşmiyor."
                        }
                        else -> onSaveNewPin(newPin)
                    }
                },
                modifier = Modifier.testTag("save_app_pin_button")
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun DisableAppPinDialog(
    onVerifyCurrent: (String) -> Boolean,
    onDismiss: () -> Unit,
    onConfirmedDisable: () -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Uygulama Şifresini Kaldır") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Kilidi kaldırmak için mevcut uygulama şifreni doğrula.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = {
                        currentPin = it.filter { c -> c.isDigit() }.take(8)
                        isError = false
                    },
                    label = { Text("Mevcut Şifre") },
                    singleLine = true,
                    isError = isError,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    supportingText = if (isError) {
                        { Text("Hatalı şifre", color = MaterialTheme.colorScheme.error) }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onVerifyCurrent(currentPin)) onConfirmedDisable()
                    else isError = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text("Kilidi Kaldır") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun MiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
