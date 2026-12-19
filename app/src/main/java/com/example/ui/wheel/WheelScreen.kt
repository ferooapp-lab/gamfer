package com.example.ui.wheel

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoupleBundle
import com.example.data.CoupleSpace
import com.example.data.WHEEL_MODE_CLASSIC
import com.example.data.WHEEL_MODE_SPICY_18
import com.example.data.WheelSlice
import com.example.ui.theme.HeroDeepBurgundy
import com.example.ui.theme.HeroWineMid
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WheelScreen(
    bundle: CoupleBundle,
    onSpinCompleted: (CoupleSpace, category: String, title: String, emoji: String, wheelMode: String) -> Unit,
    onToggleSpicyPinLock: (CoupleSpace, Boolean) -> Unit
) {
    val couple = bundle.couple ?: return
    var selectedMode by remember { mutableStateOf(WHEEL_MODE_CLASSIC) }
    var spicyUnlocked by remember { mutableStateOf(false) }

    val isSpicy = selectedMode == WHEEL_MODE_SPICY_18
    val modeSlices = remember(bundle.wheelSlices, selectedMode) {
        bundle.wheelSlices.filter { it.wheelMode == selectedMode }
    }
    val modeHistory = remember(bundle.spinHistory, selectedMode) {
        bundle.spinHistory.filter { it.wheelMode == selectedMode }
    }

    val baseCategories = remember(selectedMode) {
        if (isSpicy) listOf("Ön Sevişme", "Pozisyon", "Fantezi & Rol", "Cesur Görev")
        else listOf("Ne Yiyelim?", "Ne Yapalım?", "Ödül & Ceza", "Özel")
    }
    val categories = remember(modeSlices, baseCategories) {
        val dynamicCats = modeSlices.map { it.category }.distinct()
        listOf("Tümü") + (baseCategories + dynamicCats).distinct()
    }
    var selectedCategory by remember(selectedMode) { mutableStateOf("Tümü") }

    val activeSlices = remember(modeSlices, selectedCategory) {
        if (selectedCategory == "Tümü") modeSlices
        else modeSlices.filter { it.category == selectedCategory }
    }

    val rotationAnim = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastResult by remember(selectedMode) { mutableStateOf<WheelSlice?>(null) }
    val scope = rememberCoroutineScope()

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
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isSpicy) "+18 Tutku Çarkı 🔥" else "Ortak Aşk Çarkı",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isSpicy) {
                            "Sadece ikinize özel cesur ve tutkulu anlar"
                        } else {
                            "Karar veremediğinizde çarkı çevirin!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Mode Switcher: Classic vs +18 Spicy Wheel
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isSpicy,
                        onClick = {
                            if (!isSpinning) {
                                selectedMode = WHEEL_MODE_CLASSIC
                                selectedCategory = "Tümü"
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("wheel_mode_classic")
                    ) {
                        Text("🎡 Ortak Çark", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = isSpicy,
                        onClick = {
                            if (!isSpinning) {
                                selectedMode = WHEEL_MODE_SPICY_18
                                selectedCategory = "Tümü"
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("wheel_mode_spicy")
                    ) {
                        Text("🔥 +18 Tutku", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (isSpicy && !spicyUnlocked) {
                item {
                    SpicyAgeAndPinGateCard(
                        pinLocked = couple.spicyWheelPinLocked,
                        expectedPin = couple.adminPin,
                        onUnlocked = { spicyUnlocked = true }
                    )
                }
            } else {
                // Discreet privacy controls when inside +18 mode
                if (isSpicy) {
                    item {
                        Surface(
                            color = HeroDeepBurgundy.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (couple.spicyWheelPinLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB1C8),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "PIN ile Koru",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                    Switch(
                                        checked = couple.spicyWheelPinLocked,
                                        onCheckedChange = { onToggleSpicyPinLock(couple, it) },
                                        modifier = Modifier.testTag("spicy_pin_lock_switch")
                                    )
                                }
                                TextButton(
                                    onClick = { spicyUnlocked = false },
                                    modifier = Modifier.testTag("spicy_hide_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = Color(0xFFFFDCC2),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Gizle", color = Color(0xFFFFDCC2))
                                }
                            }
                        }
                    }
                }

                // Category Filter Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { if (!isSpinning) selectedCategory = category },
                                label = { Text(category) }
                            )
                        }
                    }
                }

                // Spinning Wheel Canvas Card
                item {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSpicy) HeroDeepBurgundy else MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isSpicy) {
                                        Modifier.background(
                                            Brush.verticalGradient(
                                                colors = listOf(HeroDeepBurgundy, HeroWineMid)
                                            )
                                        )
                                    } else Modifier
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (activeSlices.isEmpty()) {
                                    Text(
                                        text = "Bu kategoride henüz seçenek bulunmuyor.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        color = if (isSpicy) Color(0xFFFFD9E2) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 32.dp)
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth(0.88f)
                                            .widthIn(max = 330.dp)
                                            .aspectRatio(1f)
                                    ) {
                                        SpinningWheelCanvas(
                                            slices = activeSlices,
                                            rotationDegrees = rotationAnim.value,
                                            isSpicyTheme = isSpicy,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSpicy) Color(0xFF2B0716) else MaterialTheme.colorScheme.surface,
                                            shadowElevation = 6.dp,
                                            modifier = Modifier.size(56.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = if (isSpicy) "🔥" else "💕",
                                                    style = MaterialTheme.typography.titleLarge
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    Button(
                                        onClick = {
                                            if (!isSpinning && activeSlices.isNotEmpty()) {
                                                scope.launch {
                                                    isSpinning = true
                                                    lastResult = null
                                                    val sliceAngle = 360f / activeSlices.size
                                                    val chosenIndex = Random.nextInt(activeSlices.size)
                                                    val sliceCenter = (chosenIndex + 0.5f) * sliceAngle
                                                    val jitter = (Random.nextFloat() - 0.5f) * (sliceAngle * 0.5f)
                                                    val targetMod = ((270f - sliceCenter + jitter) % 360f + 360f) % 360f
                                                    val currentMod = ((rotationAnim.value % 360f) + 360f) % 360f
                                                    val deltaMod = ((targetMod - currentMod) + 360f) % 360f
                                                    val extraSpins = 360f * (5 + Random.nextInt(3))
                                                    val targetRotation = rotationAnim.value + extraSpins + deltaMod

                                                    rotationAnim.animateTo(
                                                        targetValue = targetRotation,
                                                        animationSpec = tween(
                                                            durationMillis = 3600,
                                                            easing = CubicBezierEasing(0.12f, 0.85f, 0.18f, 1f)
                                                        )
                                                    )
                                                    val winner = activeSlices[chosenIndex]
                                                    lastResult = winner
                                                    isSpinning = false
                                                    onSpinCompleted(
                                                        couple,
                                                        selectedCategory,
                                                        winner.title,
                                                        winner.emoji,
                                                        selectedMode
                                                    )
                                                }
                                            }
                                        },
                                        enabled = !isSpinning && activeSlices.isNotEmpty(),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = if (isSpicy) {
                                            ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFE11D48),
                                                contentColor = Color.White
                                            )
                                        } else ButtonDefaults.buttonColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .testTag("spin_wheel_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isSpicy) Icons.Rounded.LocalFireDepartment else Icons.Rounded.Casino,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                isSpinning -> "Çark Dönüyor..."
                                                isSpicy -> "+18 TUTKU ÇARKINI ÇEVİR!"
                                                else -> "ÇARKI ÇEVİR!"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = lastResult != null) {
                                    lastResult?.let { winner ->
                                        Surface(
                                            color = if (isSpicy) Color(0xFF4C0D26) else MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 14.dp)
                                                .testTag("wheel_result_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = if (isSpicy) Color(0xFFFFDCC2) else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = if (isSpicy) "Gecenin Seçimi:" else "Çarkın Seçimi:",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSpicy) Color(0xFFFFB1C8) else MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    Text(
                                                        text = "${winner.emoji} ${winner.title}",
                                                        style = MaterialTheme.typography.titleLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSpicy) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Read-only Active Slices List (add/edit/delete restricted to Admin Panel)
                item {
                    Text(
                        text = if (isSpicy) "+18 Tutku Seçenekleri (${activeSlices.size})" else "Çarktaki Seçenekler (${activeSlices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(activeSlices, key = { it.id }) { slice ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = parseHexColor(slice.colorHex),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(slice.emoji.ifBlank { "✨" })
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slice.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = slice.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Mode-specific Spin History
                if (modeHistory.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isSpicy) "Son +18 Çevirmeler" else "Son Çevirmeler (Ortak Geçmiş)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(modeHistory.take(10), key = { it.id }) { spin ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${spin.resultEmoji} ${spin.resultTitle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${spin.spunByName} çevirdi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SpicyAgeAndPinGateCard(
    pinLocked: Boolean,
    expectedPin: String,
    onUnlocked: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spicy_gate_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(HeroDeepBurgundy, HeroWineMid)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE11D48).copy(alpha = 0.28f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("🔞", style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Text(
                    text = "+18 Çiftlere Özel Tutku Çarkı",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Bu bölüm yalnızca yetişkin çiftlerin rızalı özel anları için ön sevişme, pozisyon, fantezi ve cesur görevler içerir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFFD9E2),
                    textAlign = TextAlign.Center
                )

                if (pinLocked) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it.take(12)
                            pinError = false
                        },
                        label = { Text("Gizlilik PIN Kodu", color = Color(0xFFFFD9E2)) },
                        singleLine = true,
                        isError = pinError,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        supportingText = if (pinError) {
                            { Text("Hatalı PIN kodu", color = Color(0xFFFFB4AB)) }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spicy_pin_input")
                    )
                }

                Button(
                    onClick = {
                        if (!pinLocked || pinInput == expectedPin) {
                            onUnlocked()
                        } else {
                            pinError = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE11D48),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("spicy_unlock_button")
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (pinLocked) "Kilidi Aç & Giriş Yap" else "+18 Onaylıyorum & Çarkı Aç",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SpinningWheelCanvas(
    slices: List<WheelSlice>,
    rotationDegrees: Float,
    isSpicyTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSpicyTheme) Color(0xFFFFDCC2) else MaterialTheme.colorScheme.surface
    val pointerColor = if (isSpicyTheme) Color(0xFFFFD166) else MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val diameter = min(size.width, size.height) - 24f
        val radius = diameter / 2f
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f + 10f)
        val center = Offset(topLeft.x + radius, topLeft.y + radius)
        val sliceAngle = 360f / slices.size

        rotate(degrees = rotationDegrees, pivot = center) {
            slices.forEachIndexed { index, slice ->
                val startAngle = index * sliceAngle
                val sliceColor = parseHexColor(slice.colorHex)

                drawArc(
                    color = sliceColor,
                    startAngle = startAngle,
                    sweepAngle = sliceAngle,
                    useCenter = true,
                    topLeft = topLeft,
                    size = Size(diameter, diameter)
                )
                drawArc(
                    color = borderColor,
                    startAngle = startAngle,
                    sweepAngle = sliceAngle,
                    useCenter = true,
                    topLeft = topLeft,
                    size = Size(diameter, diameter),
                    style = Stroke(width = 4f)
                )

                val midAngleRad = Math.toRadians((startAngle + sliceAngle / 2f).toDouble())
                val textRadius = radius * 0.62f
                val tx = center.x + (textRadius * cos(midAngleRad)).toFloat()
                val ty = center.y + (textRadius * sin(midAngleRad)).toFloat()

                val label = buildString {
                    if (slice.emoji.isNotBlank()) append(slice.emoji).append(" ")
                    append(slice.title.take(11))
                    if (slice.title.length > 11) append("…")
                }

                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.rotate(
                    startAngle + sliceAngle / 2f,
                    tx,
                    ty
                )
                val paint = Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = if (slices.size > 8) 25f else 30f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                    setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(130, 0, 0, 0))
                }
                drawContext.canvas.nativeCanvas.drawText(label, tx, ty + 10f, paint)
                drawContext.canvas.nativeCanvas.restore()
            }
        }

        drawCircle(
            color = borderColor,
            radius = radius,
            center = center,
            style = Stroke(width = 10f)
        )

        val pointerPath = Path().apply {
            moveTo(center.x, topLeft.y + 18f)
            lineTo(center.x - 18f, topLeft.y - 14f)
            lineTo(center.x + 18f, topLeft.y - 14f)
            close()
        }
        drawPath(path = pointerPath, color = pointerColor)
    }
}

private fun parseHexColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        Color(0xFFE11D48)
    }
}
