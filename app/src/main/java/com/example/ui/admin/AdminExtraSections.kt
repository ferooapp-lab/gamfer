package com.example.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoupleBundle
import com.example.data.CoupleQuestion
import com.example.data.LoveJarNote
import com.example.data.WHEEL_MODE_CLASSIC
import com.example.data.WHEEL_MODE_SPICY_18
import com.example.data.WheelSlice
import com.example.ui.GamferViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminWheelSection(
    bundle: CoupleBundle,
    viewModel: GamferViewModel
) {
    var editingSlice by remember { mutableStateOf<WheelSlice?>(null) }
    var showAddSliceDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = { showAddSliceDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_add_wheel_slice_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Çarka Yeni Dilim Ekle (Ortak / +18 Tutku)")
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("spinHistoryClassic", "Ortak çark geçmişi") }
                ) { Text("Ortak Geçmişi Sil") }
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("spinHistorySpicy", "+18 çark geçmişi") }
                ) { Text("+18 Geçmişi Sil") }
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("wheelSlicesClassic", "Ortak çark dilimleri") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Ortak Dilimleri Sil") }
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("wheelSlicesSpicy", "+18 çark dilimleri") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("+18 Dilimleri Sil") }
            }
        }

        item {
            Text(
                text = "Tüm Çark Dilimleri (${bundle.wheelSlices.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(bundle.wheelSlices, key = { "slice_${it.id}" }) { slice ->
            val modeTag = if (slice.wheelMode == WHEEL_MODE_SPICY_18) "🔥 +18" else "🎡 Ortak"
            AdminRowCard(
                title = "${slice.emoji} ${slice.title}",
                subtitle = "$modeTag • ${slice.category}",
                onEdit = { editingSlice = slice },
                onDelete = { viewModel.deleteWheelSlice(slice.id) }
            )
        }

        item {
            Text(
                text = "Çark Geçmişi (${bundle.spinHistory.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        items(bundle.spinHistory, key = { "spin_${it.id}" }) { spin ->
            val modeTag = if (spin.wheelMode == WHEEL_MODE_SPICY_18) "🔥 +18" else "🎡 Ortak"
            AdminRowCard(
                title = "${spin.resultEmoji} ${spin.resultTitle}",
                subtitle = "$modeTag • ${spin.spunByName} • ${spin.category}",
                onEdit = null,
                onDelete = { viewModel.deleteSpinHistory(spin.id) }
            )
        }
    }

    if (showAddSliceDialog) {
        AdminWheelSliceDialog(
            initial = null,
            onDismiss = { showAddSliceDialog = false },
            onSave = { title, category, colorHex, emoji, mode ->
                viewModel.addWheelSlice(title, category, colorHex, emoji, mode)
                showAddSliceDialog = false
            }
        )
    }

    editingSlice?.let { target ->
        AdminWheelSliceDialog(
            initial = target,
            onDismiss = { editingSlice = null },
            onSave = { title, category, colorHex, emoji, _ ->
                viewModel.updateWheelSlice(target, title, category, colorHex, emoji)
                editingSlice = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminWheelSliceDialog(
    initial: WheelSlice?,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, colorHex: String, emoji: String, mode: String) -> Unit
) {
    var mode by remember { mutableStateOf(initial?.wheelMode ?: WHEEL_MODE_CLASSIC) }
    val isSpicy = mode == WHEEL_MODE_SPICY_18

    val palette = if (isSpicy) {
        listOf("#9F1239", "#BE123C", "#881337", "#6D28D9", "#A21CAF", "#B45309", "#DC2626")
    } else {
        listOf("#E11D48", "#F59E0B", "#7C3AED", "#0EA5E9", "#10B981", "#EC4899", "#F97316")
    }
    val cats = if (isSpicy) {
        listOf("Ön Sevişme", "Pozisyon", "Fantezi & Rol", "Cesur Görev")
    } else {
        listOf("Ne Yiyelim?", "Ne Yapalım?", "Ödül & Ceza", "Özel")
    }
    val emojis = if (isSpicy) {
        listOf("🔥", "💋", "🌶️", "😈", "🖤", "⛓️", "✨", "🎭", "🚿", "🧊")
    } else {
        listOf("🍕", "🎬", "☕", "🌙", "💆", "🍰", "✈️", "🎁", "❤️")
    }

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember(mode) { mutableStateOf(initial?.category ?: cats.first()) }
    var colorHex by remember(mode) { mutableStateOf(initial?.colorHex ?: palette.first()) }
    var emoji by remember(mode) { mutableStateOf(initial?.emoji ?: emojis.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Admin: Çark Dilimi Ekle" else "Admin: Dilimi Düzenle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initial == null) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !isSpicy,
                            onClick = { mode = WHEEL_MODE_CLASSIC },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) { Text("🎡 Ortak", maxLines = 1) }
                        SegmentedButton(
                            selected = isSpicy,
                            onClick = { mode = WHEEL_MODE_SPICY_18 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) { Text("🔥 +18 Tutku", maxLines = 1) }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(50) },
                    label = { Text(if (isSpicy) "Görev / Fantezi Başlığı" else "Seçenek Başlığı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojis.forEach { e ->
                        FilterChip(selected = emoji == e, onClick = { emoji = e }, label = { Text(e) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    palette.forEach { hex ->
                        val parsed = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFFE11D48))
                        Surface(
                            onClick = { colorHex = hex },
                            shape = CircleShape,
                            color = parsed,
                            border = if (colorHex == hex) {
                                androidx.compose.foundation.BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
                            } else null,
                            modifier = Modifier.size(28.dp)
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, category, colorHex, emoji, mode) },
                enabled = title.isNotBlank()
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
fun AdminQuestionsAndJarSection(
    bundle: CoupleBundle,
    viewModel: GamferViewModel
) {
    var editingQuestion by remember { mutableStateOf<CoupleQuestion?>(null) }
    var editingJar by remember { mutableStateOf<LoveJarNote?>(null) }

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
                    onClick = { viewModel.adminClearCollection("questions", "Tüm sorular") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) { Text("Soruları Temizle", maxLines = 1) }
                OutlinedButton(
                    onClick = { viewModel.adminClearCollection("jarNotes", "Tüm kavanoz notları") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) { Text("Kavanozu Boşalt", maxLines = 1) }
            }
        }

        item {
            Text(
                text = "Çift Soruları (${bundle.questions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(bundle.questions, key = { "q_${it.id}" }) { q ->
            AdminRowCard(
                title = q.question,
                subtitle = "Cevaplar: ${if (q.ownerAnswer.isNotBlank()) "✓" else "—"} / ${if (q.partnerAnswer.isNotBlank()) "✓" else "—"}",
                onEdit = { editingQuestion = q },
                onDelete = { viewModel.deleteCoupleQuestion(q.id) }
            )
        }

        item {
            Text(
                text = "Aşk Kavanozu Notları (${bundle.jarNotes.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        items(bundle.jarNotes, key = { "jar_${it.id}" }) { note ->
            AdminRowCard(
                title = note.message,
                subtitle = "${note.category} • ${note.authorName}",
                onEdit = { editingJar = note },
                onDelete = { viewModel.deleteLoveJarNote(note.id) }
            )
        }
    }

    editingQuestion?.let { target ->
        var qText by remember { mutableStateOf(target.question) }
        var ownerAns by remember { mutableStateOf(target.ownerAnswer) }
        var partnerAns by remember { mutableStateOf(target.partnerAnswer) }
        AlertDialog(
            onDismissRequest = { editingQuestion = null },
            title = { Text("Soruyu & Cevapları Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qText, onValueChange = { qText = it.take(200) }, label = { Text("Soru") }, minLines = 2)
                    OutlinedTextField(value = ownerAns, onValueChange = { ownerAns = it.take(400) }, label = { Text("1. Partner Cevabı") })
                    OutlinedTextField(value = partnerAns, onValueChange = { partnerAns = it.take(400) }, label = { Text("2. Partner Cevabı") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCoupleQuestion(target, qText, ownerAns, partnerAns)
                        editingQuestion = null
                    },
                    enabled = qText.isNotBlank()
                ) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { editingQuestion = null }) { Text("İptal") } }
        )
    }

    editingJar?.let { target ->
        var message by remember { mutableStateOf(target.message) }
        var category by remember { mutableStateOf(target.category) }
        AlertDialog(
            onDismissRequest = { editingJar = null },
            title = { Text("Kavanoz Notunu Düzenle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = message, onValueChange = { message = it.take(300) }, label = { Text("Mesaj") }, minLines = 2)
                    OutlinedTextField(value = category, onValueChange = { category = it.take(24) }, label = { Text("Kategori") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateLoveJarNote(target, message, category)
                        editingJar = null
                    },
                    enabled = message.isNotBlank()
                ) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { editingJar = null }) { Text("İptal") } }
        )
    }
}

@Composable
fun AdminRowCard(
    title: String,
    subtitle: String,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit
) {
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
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row {
                if (onEdit != null) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Düzenle")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Sil",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
