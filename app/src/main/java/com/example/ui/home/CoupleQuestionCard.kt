package com.example.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CoupleQuestion
import com.example.data.CoupleSpace

@Composable
fun CoupleQuestionCard(
    couple: CoupleSpace,
    questions: List<CoupleQuestion>,
    onAnswerQuestion: (CoupleSpace, CoupleQuestion, String) -> Unit,
    onAddQuestion: (String) -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    var revealPartnerAnswer by remember { mutableStateOf(true) }
    var showAnswerDialog by remember { mutableStateOf(false) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }

    val safeIndex = if (questions.isEmpty()) 0 else currentIndex.coerceIn(0, questions.lastIndex)
    val currentQuestion = questions.getOrNull(safeIndex)
    val isOwner = couple.activeRole == "OWNER"

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("couple_question_card")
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
                        imageVector = Icons.Rounded.QuestionAnswer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "İkimizin Sorusu 💬",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (questions.size > 1) {
                        IconButton(
                            onClick = {
                                currentIndex = if (safeIndex == 0) questions.lastIndex else safeIndex - 1
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Önceki Soru")
                        }
                        Text(
                            text = "${safeIndex + 1}/${questions.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = {
                                currentIndex = if (safeIndex == questions.lastIndex) 0 else safeIndex + 1
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Sonraki Soru")
                        }
                    }
                    IconButton(
                        onClick = { showAddQuestionDialog = true },
                        modifier = Modifier.testTag("add_couple_question_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Yeni Soru Ekle")
                    }
                }
            }

            if (currentQuestion == null) {
                Text(
                    text = "Henüz soru yok. Sağ üstteki + ile sevgiline soracağın ilk soruyu ekle!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = currentQuestion.question,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnswerTile(
                        name = couple.ownerName,
                        answer = currentQuestion.ownerAnswer,
                        isMine = isOwner,
                        visible = isOwner || revealPartnerAnswer,
                        modifier = Modifier.weight(1f)
                    )
                    AnswerTile(
                        name = couple.partnerName,
                        answer = currentQuestion.partnerAnswer,
                        isMine = !isOwner,
                        visible = !isOwner || revealPartnerAnswer,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showAnswerDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("answer_question_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        val myAns = if (isOwner) currentQuestion.ownerAnswer else currentQuestion.partnerAnswer
                        Text(if (myAns.isBlank()) "Cevabını Yaz" else "Cevabını Düzenle")
                    }
                    OutlinedButton(
                        onClick = { revealPartnerAnswer = !revealPartnerAnswer },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (revealPartnerAnswer) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (revealPartnerAnswer) "Gizle" else "Gör")
                    }
                }
            }
        }
    }

    if (showAnswerDialog && currentQuestion != null) {
        val initialAnswer = if (isOwner) currentQuestion.ownerAnswer else currentQuestion.partnerAnswer
        var answerInput by remember(currentQuestion.id, isOwner) { mutableStateOf(initialAnswer) }
        AlertDialog(
            onDismissRequest = { showAnswerDialog = false },
            title = { Text("${if (isOwner) couple.ownerName else couple.partnerName} - Cevabın") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = currentQuestion.question,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = { answerInput = it.take(400) },
                        label = { Text("Düşüncen / Cevabın") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAnswerQuestion(couple, currentQuestion, answerInput)
                        showAnswerDialog = false
                    },
                    enabled = answerInput.isNotBlank()
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showAnswerDialog = false }) { Text("İptal") }
            }
        )
    }

    if (showAddQuestionDialog) {
        var newQuestion by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddQuestionDialog = false },
            title = { Text("Yeni Çift Sorusu Ekle 💬") },
            text = {
                OutlinedTextField(
                    value = newQuestion,
                    onValueChange = { newQuestion = it.take(200) },
                    label = { Text("Sevgiline ne sormak istersin?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddQuestion(newQuestion)
                        showAddQuestionDialog = false
                    },
                    enabled = newQuestion.isNotBlank()
                ) { Text("Ekle") }
            },
            dismissButton = {
                TextButton(onClick = { showAddQuestionDialog = false }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun AnswerTile(
    name: String,
    answer: String,
    isMine: Boolean,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isMine) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isMine) "$name (Sen)" else name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = when {
                    answer.isBlank() -> "Henüz cevaplanmadı"
                    !visible -> "•••••• (Gizli)"
                    else -> answer
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (answer.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
