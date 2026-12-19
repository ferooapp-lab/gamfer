package com.example.ui.memories

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CoupleBundle
import com.example.data.CoupleMemory
import com.example.data.CoupleSpace
import com.example.data.MediaStorageHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class GalleryPhotoItem(
    val path: String,
    val memory: CoupleMemory
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoriesGalleryScreen(
    bundle: CoupleBundle,
    onLaunchingSystemPicker: (Boolean) -> Unit,
    onAddMemory: (
        couple: CoupleSpace,
        title: String,
        story: String,
        location: String,
        dateMillis: Long,
        moodTag: String,
        photoPaths: List<String>
    ) -> Unit,
    onToggleMemoryFav: (memoryId: String, favorite: Boolean) -> Unit,
    onDeleteMemory: (memoryId: String) -> Unit
) {
    val couple = bundle.couple ?: return
    var selectedViewMode by remember { mutableIntStateOf(0) } // 0 = Anı Defteri, 1 = Galeri
    var onlyFavorites by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }

    val displayedMemories = remember(bundle.memories, onlyFavorites) {
        if (onlyFavorites) bundle.memories.filter { it.favorite } else bundle.memories
    }
    val galleryItems = remember(displayedMemories) {
        displayedMemories.flatMap { memory ->
            memory.photoPaths.map { path -> GalleryPhotoItem(path = path, memory = memory) }
        }
    }
    val allPhotoCount = remember(bundle.memories) {
        bundle.memories.sumOf { it.photoPaths.size }
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMMM yyyy", Locale("tr")) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anılarımız & Galeri",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${bundle.memories.size} anı • $allPhotoCount fotoğraf",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilterChip(
                        selected = onlyFavorites,
                        onClick = { onlyFavorites = !onlyFavorites },
                        leadingIcon = {
                            Icon(
                                imageVector = if (onlyFavorites) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Favoriler") },
                        modifier = Modifier.testTag("memories_favorites_filter")
                    )
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedViewMode == 0,
                        onClick = { selectedViewMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("memories_mode_journal")
                    ) {
                        Text("📖 Anı Defteri", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedViewMode == 1,
                        onClick = { selectedViewMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("memories_mode_gallery")
                    ) {
                        Text("🖼️ Galeri ($allPhotoCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (selectedViewMode == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (displayedMemories.isEmpty()) {
                        item {
                            EmptyMemoriesHint(
                                text = if (onlyFavorites) {
                                    "Henüz favori anınız yok. Yıldız simgesine dokunarak en özel anılarınızı öne çıkarabilirsiniz ⭐"
                                } else {
                                    "Anılarınız ve birlikte çekildiğiniz fotoğraflar için sağ alttaki + butonuna dokunun! 📸"
                                }
                            )
                        }
                    } else {
                        items(displayedMemories, key = { it.id }) { mem ->
                            MemoryJournalCard(
                                memory = mem,
                                dateFormatter = dateFormatter,
                                onToggleFav = { onToggleMemoryFav(mem.id, !mem.favorite) },
                                onDelete = { onDeleteMemory(mem.id) },
                                onPhotoClick = { path ->
                                    val idx = galleryItems.indexOfFirst { it.memory.id == mem.id && it.path == path }
                                    if (idx >= 0) viewerStartIndex = idx
                                }
                            )
                        }
                    }
                }
            } else {
                if (galleryItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        EmptyMemoriesHint(
                            text = "Galerinizde henüz fotoğraf yok. Sağ alttaki + butonundan birlikte çektiğiniz fotoğrafları ve notlarınızı ekleyin! 🖼️"
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = galleryItems,
                            key = { index, item -> "${item.memory.id}_${item.path}_$index" }
                        ) { index, item ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewerStartIndex = index }
                                    .testTag("gallery_photo_tile_$index")
                            ) {
                                AsyncImage(
                                    model = File(item.path),
                                    contentDescription = item.memory.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                            )
                                        )
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = item.memory.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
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

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("memories_fab_add")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Yeni Anı ve Fotoğraf Ekle")
        }
    }

    if (showAddDialog) {
        AddMemoryWithPhotosDialog(
            onLaunchingSystemPicker = onLaunchingSystemPicker,
            onDismiss = { showAddDialog = false },
            onSave = { title, story, loc, dateMillis, mood, photoPaths ->
                onAddMemory(couple, title, story, loc, dateMillis, mood, photoPaths)
                showAddDialog = false
            }
        )
    }

    viewerStartIndex?.let { startIndex ->
        if (galleryItems.isNotEmpty()) {
            FullScreenGalleryViewer(
                items = galleryItems,
                initialIndex = startIndex.coerceIn(0, galleryItems.lastIndex),
                dateFormatter = dateFormatter,
                onDismiss = { viewerStartIndex = null }
            )
        }
    }
}

@Composable
private fun MemoryJournalCard(
    memory: CoupleMemory,
    dateFormatter: SimpleDateFormat,
    onToggleFav: () -> Unit,
    onDelete: () -> Unit,
    onPhotoClick: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = memory.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${dateFormatter.format(Date(memory.memoryDateMillis))} • ${memory.moodTag} • ${memory.authorName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row {
                    IconButton(onClick = onToggleFav) {
                        Icon(
                            imageVector = if (memory.favorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Favori",
                            tint = if (memory.favorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Anıyı Sil",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (memory.photoPaths.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(memory.photoPaths) { path ->
                        AsyncImage(
                            model = File(path),
                            contentDescription = memory.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 164.dp, height = 132.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onPhotoClick(path) }
                        )
                    }
                }
            }

            Text(
                text = memory.story,
                style = MaterialTheme.typography.bodyMedium
            )

            if (memory.location.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = memory.location,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenGalleryViewer(
    items: List<GalleryPhotoItem>,
    initialIndex: Int,
    dateFormatter: SimpleDateFormat,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { items.size })
    val currentItem = items[pagerState.currentPage]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val photo = items[page]
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(photo.path),
                    contentDescription = photo.memory.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top Bar Overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${pagerState.currentPage + 1} / ${items.size}",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_gallery_viewer_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Galeriyi Kapat",
                    tint = Color.White
                )
            }
        }

        // Bottom Memory Caption Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = currentItem.memory.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = buildString {
                    append(dateFormatter.format(Date(currentItem.memory.memoryDateMillis)))
                    if (currentItem.memory.location.isNotBlank()) {
                        append(" • ")
                        append(currentItem.memory.location)
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFFFD9E2)
            )
            Text(
                text = currentItem.memory.story,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyMemoriesHint(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddMemoryWithPhotosDialog(
    onLaunchingSystemPicker: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        story: String,
        location: String,
        dateMillis: Long,
        moodTag: String,
        photoPaths: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var story by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var moodTag by remember { mutableStateOf("Romantik") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedPhotoPaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var isCopyingPhotos by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale("tr")) }
    val moods = listOf("Romantik", "Eğlenceli", "Seyahat", "İlkler", "Sürpriz")

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        onLaunchingSystemPicker(false)
        if (uris.isNotEmpty()) {
            isCopyingPhotos = true
            scope.launch {
                val copied = MediaStorageHelper.copyPickedImagesToAppStorage(context, uris)
                selectedPhotoPaths = (selectedPhotoPaths + copied).distinct().take(5)
                isCopyingPhotos = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            MediaStorageHelper.deleteMediaFiles(selectedPhotoPaths)
            onDismiss()
        },
        title = { Text("Yeni Anı & Fotoğraf Ekle 📸") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onLaunchingSystemPicker(true)
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isCopyingPhotos && selectedPhotoPaths.size < 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_memory_photos_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isCopyingPhotos) "Fotoğraflar Hazırlanıyor..."
                        else "Fotoğraf Seç (${selectedPhotoPaths.size}/5)"
                    )
                }

                if (selectedPhotoPaths.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedPhotoPaths) { path ->
                            Box(modifier = Modifier.size(74.dp)) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Seçilen anı fotoğrafı",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Surface(
                                    onClick = {
                                        MediaStorageHelper.deleteMediaFile(path)
                                        selectedPhotoPaths = selectedPhotoPaths - path
                                    },
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Fotoğrafı Kaldır",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Anı Başlığı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = story,
                    onValueChange = { story = it.take(1500) },
                    label = { Text("Anı Notunuz / Hikayesi") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it.take(80) },
                    label = { Text("Mekan / Şehir") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    moods.forEach { m ->
                        FilterChip(selected = moodTag == m, onClick = { moodTag = m }, label = { Text(m) })
                    }
                }
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Tarih: ${dateFormatter.format(Date(dateMillis))}")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, story, location, dateMillis, moodTag, selectedPhotoPaths) },
                enabled = title.isNotBlank() && story.isNotBlank() && !isCopyingPhotos,
                modifier = Modifier.testTag("save_memory_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    MediaStorageHelper.deleteMediaFiles(selectedPhotoPaths)
                    onDismiss()
                }
            ) { Text("İptal") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateMillis = it }
                    showDatePicker = false
                }) { Text("Seç") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("İptal") } }
        ) {
            DatePicker(state = state)
        }
    }
}
