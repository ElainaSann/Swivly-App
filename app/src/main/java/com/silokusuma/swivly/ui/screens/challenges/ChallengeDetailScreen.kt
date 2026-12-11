package com.silokusuma.swivly.ui.screens.challenges

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CategoryBadge
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.LiquidGlassPanel
import com.silokusuma.swivly.ui.components.SwivlyAvatar
import com.silokusuma.swivly.ui.components.SwivlyErrorState
import com.silokusuma.swivly.ui.components.SwivlyLoadingState
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.ChallengeDetailUiState

@Composable
fun ChallengeDetailScreen(
    challengeId: Long,
    uiState: ChallengeDetailUiState,
    onLoad: (Long) -> Unit,
    onJoin: (Long) -> Unit,
    onSubmitProgress: (Long, Double, String) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(challengeId) { onLoad(challengeId) }
    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showSuccess(it) }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.challenge != null }?.let { SwivlyToastManager.showError(it) }
    }

    var deltaText by remember { mutableStateOf("1") }
    var noteText by remember { mutableStateOf("") }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val ch = uiState.challenge
            SwivlyTopBar(
                title = ch?.title ?: "Detail Tantangan",
                subtitle = ch?.groupName,
                onBack = onBack
            )

            when {
                uiState.isLoading -> SwivlyLoadingState("Memuat tantangan & leaderboard...")
                uiState.errorMessage != null && ch == null -> SwivlyErrorState(uiState.errorMessage, onRetry = { onLoad(challengeId) })
                ch != null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            LiquidGlassPanel(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CategoryBadge("${ch.durationDays} Hari")
                                        CategoryBadge("Target: ${ch.targetValue.toInt()} ${ch.unit}")
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(ch.description.ifBlank { "Selesaikan tantangan bersama anggota kelompok." }, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("${ch.startDate} s/d ${ch.endDate} • ${ch.participantsCount} peserta", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)

                                    if (ch.isJoined) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("Progress kamu: ${ch.myProgress.toInt()} / ${ch.targetValue.toInt()} ${ch.unit} (${ch.myCompletionRate.toInt()}%)", style = MaterialTheme.typography.titleSmall, color = SwivlyColors.PrimaryPurple)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { (ch.myCompletionRate.toFloat() / 100f).coerceIn(0f, 1f) },
                                            color = SwivlyColors.PrimaryPurple,
                                            trackColor = SwivlyColors.SoftPurple,
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(9.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = { onJoin(challengeId) },
                                            enabled = !uiState.isSubmitting,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Ikuti Tantangan")
                                        }
                                    }
                                }
                            }
                        }

                        if (ch.isJoined && ch.status == "active") {
                            item {
                                CleanSurfacePanel(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Kirim Update Progress", style = MaterialTheme.typography.titleMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = deltaText,
                                                onValueChange = { deltaText = it.filter { c -> c.isDigit() || c == '.' } },
                                                label = { Text("+ ${ch.unit}") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.width(110.dp)
                                            )
                                            OutlinedTextField(
                                                value = noteText,
                                                onValueChange = { noteText = it },
                                                label = { Text("Catatan aktivitas") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                val delta = deltaText.toDoubleOrNull() ?: 0.0
                                                onSubmitProgress(challengeId, delta, noteText)
                                                noteText = ""
                                            },
                                            enabled = !uiState.isSubmitting,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Catat Progress Terverifikasi")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text("Leaderboard Terverifikasi", style = MaterialTheme.typography.titleLarge)
                        }

                        items(uiState.leaderboard, key = { "lb_${it.userId}" }) { entry ->
                            CleanSurfacePanel(modifier = Modifier.fillMaxWidth().animateItem()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${entry.rank}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (entry.rank <= 3) SwivlyColors.PrimaryPurple else SwivlyColors.SecondaryText,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(34.dp)
                                    )
                                    SwivlyAvatar(name = entry.name, avatarUrl = entry.avatarUrl, size = 38.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${entry.totalProgress.toInt()} / ${ch.targetValue.toInt()} ${ch.unit}", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
                                    }
                                    CategoryBadge("${entry.completionRate.toInt()}%")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
