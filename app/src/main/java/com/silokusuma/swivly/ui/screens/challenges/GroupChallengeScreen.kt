package com.silokusuma.swivly.ui.screens.challenges

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CategoryBadge
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.SwivlyEmptyState
import com.silokusuma.swivly.ui.components.SwivlyErrorState
import com.silokusuma.swivly.ui.components.SwivlyLoadingState
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.ChallengeListUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupChallengeScreen(
    groupId: Long?,
    uiState: ChallengeListUiState,
    onLoad: (Long?) -> Unit,
    onCreateChallenge: (groupId: Long, title: String, description: String, durationDays: Int, targetValue: Double, unit: String) -> Unit,
    onOpenChallengeDetail: (Long) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(groupId) { onLoad(groupId) }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.challenges.isNotEmpty() }?.let {
            SwivlyToastManager.showError(it)
        }
    }
    LaunchedEffect(uiState.createdChallenge) {
        uiState.createdChallenge?.let {
            SwivlyToastManager.showSuccess("Tantangan \"${it.title}\" berhasil dibuat.")
        }
    }

    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        var selectedGroupId by remember(uiState.manageableGroups) {
            mutableStateOf(groupId ?: uiState.manageableGroups.firstOrNull()?.id)
        }
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var durationDays by remember { mutableStateOf("7") }
        var targetValue by remember { mutableStateOf("7") }
        var unit by remember { mutableStateOf("sesi") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Buat Tantangan Kelompok") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (uiState.manageableGroups.isEmpty()) {
                        Text(
                            "Anda harus menjadi owner atau admin suatu kelompok untuk membuat tantangan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SwivlyColors.SecondaryText
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.manageableGroups.forEach { gr ->
                                FilterChip(
                                    selected = selectedGroupId == gr.id,
                                    onClick = { selectedGroupId = gr.id },
                                    label = { Text(gr.name) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Judul (mis. 7 Days Coding Challenge)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Deskripsi tantangan") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = durationDays,
                                onValueChange = { durationDays = it.filter { c -> c.isDigit() } },
                                label = { Text("Durasi (hari)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetValue,
                                onValueChange = { targetValue = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Target") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Satuan (sesi/jam/modul)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (uiState.manageableGroups.isNotEmpty()) {
                    Button(
                        onClick = {
                            val gid = selectedGroupId ?: return@Button
                            showCreateDialog = false
                            onCreateChallenge(
                                gid,
                                title,
                                description,
                                durationDays.toIntOrNull() ?: 7,
                                targetValue.toDoubleOrNull() ?: 7.0,
                                unit
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple)
                    ) { Text("Buat") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Tutup") }
            }
        )
    }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            SwivlyTopBar(
                title = "Group Challenges",
                subtitle = "Konsistensi belajar bersama tim",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Buat Tantangan", tint = SwivlyColors.PrimaryPurple)
                    }
                }
            )

            when {
                uiState.isLoading -> SwivlyLoadingState("Memuat tantangan kelompok...")
                uiState.errorMessage != null && uiState.challenges.isEmpty() -> {
                    SwivlyErrorState(uiState.errorMessage, onRetry = { onLoad(groupId) })
                }
                uiState.challenges.isEmpty() -> {
                    SwivlyEmptyState(
                        title = "Belum ada tantangan aktif",
                        subtitle = "Buat tantangan untuk kelompokmu agar belajar terasa lebih seru dan konsisten.",
                        icon = Icons.Rounded.EmojiEvents,
                        actionLabel = "Buat Tantangan",
                        onAction = { showCreateDialog = true }
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.challenges, key = { "ch_${it.id}" }) { ch ->
                            CleanSurfacePanel(
                                modifier = Modifier.fillMaxWidth().animateItem(),
                                onClick = { onOpenChallengeDetail(ch.id) }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryBadge(ch.groupName)
                                        CategoryBadge(
                                            label = if (ch.isJoined) "Diikuti (${ch.myCompletionRate.toInt()}%)" else "${ch.durationDays} hari",
                                            containerColor = if (ch.isJoined) SwivlyColors.SuccessSoft else SwivlyColors.SoftPurple,
                                            contentColor = if (ch.isJoined) SwivlyColors.SuccessEmerald else SwivlyColors.DeepPurple
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(ch.title, style = MaterialTheme.typography.titleLarge)
                                    if (ch.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(ch.description, style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { (ch.avgCompletionRate.toFloat() / 100f).coerceIn(0f, 1f) },
                                        color = SwivlyColors.PrimaryPurple,
                                        trackColor = SwivlyColors.SoftPurple,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${ch.participantsCount} peserta • Target ${ch.targetValue.toInt()} ${ch.unit} • Rata-rata ${ch.avgCompletionRate.toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SwivlyColors.SecondaryText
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
