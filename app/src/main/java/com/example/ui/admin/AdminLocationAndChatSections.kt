package com.example.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CoupleBundle
import com.example.ui.GamferViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminChatSection(
    bundle: CoupleBundle,
    viewModel: GamferViewModel
) {
    val timeFormatter = remember { SimpleDateFormat("dd MMM HH:mm", Locale("tr")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sohbet Mesajları (${bundle.chatMessages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (bundle.chatMessages.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.adminClearCollection("chatMessages", "Sohbet geçmişi") },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Sohbeti Temizle")
                    }
                }
            }
        }

        if (bundle.chatMessages.isEmpty()) {
            item {
                Text(
                    text = "Sohbette mesaj bulunmuyor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(bundle.chatMessages.reversed(), key = { "chat_${it.id}" }) { msg ->
                val photoBadge = if (msg.photoPath.isNotBlank()) "📷 " else ""
                AdminRowCard(
                    title = "$photoBadge${msg.senderName}: ${msg.text.ifBlank { "Fotoğraf" }}",
                    subtitle = timeFormatter.format(Date(msg.createdAtMillis)),
                    onEdit = null,
                    onDelete = { viewModel.deleteChatMessage(msg.id) }
                )
            }
        }
    }
}
