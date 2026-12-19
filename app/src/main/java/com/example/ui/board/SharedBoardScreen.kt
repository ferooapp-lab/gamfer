package com.example.ui.board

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BucketItem
import com.example.data.CoupleBundle
import com.example.data.CoupleSpace
import com.example.data.LoveNote

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedBoardScreen(
    bundle: CoupleBundle,
    onAddNote: (CoupleSpace, title: String, content: String, colorTag: String) -> Unit,
    onHeartNote: (noteId: String) -> Unit,
    onTogglePinNote: (noteId: String, pinned: Boolean) -> Unit,
    onDeleteNote: (noteId: String) -> Unit,
    onAddBucketItem: (title: String, category: String) -> Unit,
    onToggleBucketItem: (CoupleSpace, BucketItem) -> Unit,
    onDeleteBucketItem: (itemId: String) -> Unit,
    onAddJarNote: (CoupleSpace, message: String, category: String) -> Unit,
    onDrawJarNote: (noteId: String) -> Unit,
    onDeleteJarNote: (noteId: String) -> Unit
) {
    val couple = bundle.couple ?: return
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Notlar", "Hayaller", "Kavanoz 🫙")
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier.testTag("board_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> NotesTab(
                    notes = bundle.notes,
                    onHeart = onHeartNote,
                    onTogglePin = onTogglePinNote,
                    onDelete = onDeleteNote
                )
                1 -> BucketTab(
                    items = bundle.bucketItems,
                    couple = couple,
                    onToggle = onToggleBucketItem,
                    onDelete = onDeleteBucketItem
                )
                2 -> LoveJarTab(
                    jarNotes = bundle.jarNotes,
                    onDrawNote = onDrawJarNote,
                    onDeleteNote = onDeleteJarNote
                )
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("board_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Yeni Ekle")
        }
    }

    if (showCreateDialog) {
        when (selectedTab) {
            0 -> AddNoteDialog(
                onDismiss = { showCreateDialog = false },
                onSave = { title, content, tag ->
                    onAddNote(couple, title, content, tag)
                    showCreateDialog = false
                }
            )
            1 -> AddBucketDialog(
                onDismiss = { showCreateDialog = false },
                onSave = { title, cat ->
                    onAddBucketItem(title, cat)
                    showCreateDialog = false
                }
            )
            2 -> AddJarNoteDialog(
                onDismiss = { showCreateDialog = false },
                onSave = { message, category ->
                    onAddJarNote(couple, message, category)
                    showCreateDialog = false
                }
            )
        }
    }
}

@Composable
private fun NotesTab(
    notes: List<LoveNote>,
    onHeart: (String) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (notes.isEmpty()) {
            item {
                EmptyBoardHint("Henüz aşk notu yok. Sağ alttaki + ile sevgiline tatlı bir not bırak! 💌")
            }
        } else {
            items(notes, key = { it.id }) { note ->
                val bgColor = when (note.colorTag) {
                    "amber" -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    "lavender" -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    "mint" -> Color(0xFFD1FAE5)
                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                }
                val contentColor = when (note.colorTag) {
                    "mint" -> Color(0xFF064E3B)
                    else -> MaterialTheme.colorScheme.onSurface
                }

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (note.title.isNotBlank()) {
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentColor
                                    )
                                }
                                Text(
                                    text = "Gönderen: ${note.authorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = 0.7f)
                                )
                            }
                            Row {
                                IconButton(onClick = { onTogglePin(note.id, !note.pinned) }) {
                                    Icon(
                                        imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Sabitle",
                                        tint = if (note.pinned) MaterialTheme.colorScheme.primary else contentColor
                                    )
                                }
                                IconButton(onClick = { onDelete(note.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Notu Sil",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = contentColor
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { onHeart(note.id) },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Kalp Bırak",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${note.heartCount}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BucketTab(
    items: List<BucketItem>,
    couple: CoupleSpace,
    onToggle: (CoupleSpace, BucketItem) -> Unit,
    onDelete: (String) -> Unit
) {
    val completedCount = items.count { it.completed }
    val progress = if (items.isEmpty()) 0f else completedCount.toFloat() / items.size.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ortak Hayal Listesi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$completedCount / ${items.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
            }
        }

        if (items.isEmpty()) {
            item {
                EmptyBoardHint("Birlikte yapmak istediğiniz hayalleri ve aktiviteleri ekleyin! 🌟")
            }
        } else {
            items(items, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.completed,
                            onCheckedChange = { onToggle(couple, item) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (item.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (item.completed && item.completedByName.isNotBlank()) {
                                    "${item.category} • ${item.completedByName} tamamladı ✓"
                                } else item.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Hedefi Sil",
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
private fun EmptyBoardHint(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddNoteDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, colorTag: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var colorTag by remember { mutableStateOf("rose") }
    val colors = listOf("rose" to "Gül", "amber" to "Bal", "lavender" to "Lavanta", "mint" to "Nane")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aşk Notu Bırak 💌") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Başlık (İsteğe Bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(1000) },
                    label = { Text("Mesajın") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    colors.forEach { (key, label) ->
                        FilterChip(
                            selected = colorTag == key,
                            onClick = { colorTag = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, content, colorTag) },
                enabled = content.isNotBlank()
            ) { Text("Gönder") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddBucketDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, category: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Gezi") }
    val cats = listOf("Gezi", "Romantik", "Eğlence", "Ev", "Yemek")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hayal / Plan Ekle 🌟") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Birlikte ne yapalım?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, category) }, enabled = title.isNotBlank()) { Text("Ekle") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
