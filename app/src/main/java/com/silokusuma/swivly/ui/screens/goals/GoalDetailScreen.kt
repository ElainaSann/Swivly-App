package com.silokusuma.swivly.ui.screens.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CategoryBadge
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.LiquidGlassPanel
import com.silokusuma.swivly.ui.components.SwivlyErrorState
import com.silokusuma.swivly.ui.components.SwivlyLoadingState
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.GoalDetailUiState

@Composable
fun GoalDetailScreen(
    goalId: Long,
    currentUserId: Long,
    uiState: GoalDetailUiState,
    onLoad: (Long) -> Unit,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onUpdateProgress: (Long, Double, String) -> Unit,
    onUpdateStatus: (Long, String) -> Unit,
    onLogJournalForGoal: (Long, Long?) -> Unit,
    onOpenJournal: (Long) -> Unit
) {
    LaunchedEffect(goalId) { onLoad(goalId) }
    LaunchedEffect(uiState.deleted) {
        if (uiState.deleted) onBack()
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.goal != null }?.let {
            SwivlyToastManager.showError(it)
        }
    }
    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.takeIf { it.isNotBlank() }?.let {
            SwivlyToastManager.showSuccess(it)
        }
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var sliderProgress by remember(uiState.goal?.currentProgress) {
        mutableFloatStateOf(uiState.goal?.currentProgress?.toFloat() ?: 0f)
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Goal?") },
            text = { Text("Target belajar dan riwayat progresnya akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(goalId)
                }) { Text("Hapus", color = SwivlyColors.ErrorRose) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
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
            val goal = uiState.goal
            val isOwner = goal != null && (goal.userId == currentUserId || currentUserId == 0L)
            SwivlyTopBar(
                title = "Detail Learning Goal",
                onBack = onBack,
                actions = {
                    if (isOwner) {
                        IconButton(onClick = { onEdit(goalId) }, modifier = Modifier.testTag("edit_goal_btn")) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Goal")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.testTag("delete_goal_btn")) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Hapus Goal", tint = SwivlyColors.ErrorRose)
                        }
                    }
                }
            )

            when {
                uiState.isLoading -> SwivlyLoadingState("Memuat detail target...")
                uiState.errorMessage != null && goal == null -> SwivlyErrorState(uiState.errorMessage, onRetry = { onLoad(goalId) })
                goal != null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!goal.coverUrl.isNullOrBlank()) {
                            item {
                                AsyncImage(
                                    model = goal.coverUrl,
                                    contentDescription = goal.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                )
                            }
                        }

                        item {
                            LiquidGlassPanel(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CategoryBadge(goal.category)
                                        CategoryBadge(
                                            label = goal.status.uppercase(),
                                            containerColor = if (goal.status == "completed") SwivlyColors.SuccessSoft else SwivlyColors.SoftPurple,
                                            contentColor = if (goal.status == "completed") SwivlyColors.SuccessEmerald else SwivlyColors.DeepPurple
                                        )
                                        CategoryBadge(label = goal.visibility)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(goal.title, style = MaterialTheme.typography.headlineSmall, color = SwivlyColors.PrimaryText)
                                    if (goal.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(goal.description, style = MaterialTheme.typography.bodyMedium, color = SwivlyColors.SecondaryText)
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${goal.currentProgress.toInt()} / ${goal.targetProgress.toInt()} ${goal.unit}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SwivlyColors.PrimaryPurple
                                        )
                                        Text(
                                            text = "${goal.progressPercent.toInt()}%",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SwivlyColors.PrimaryText
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (goal.progressPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                                        color = SwivlyColors.PrimaryPurple,
                                        trackColor = SwivlyColors.SoftPurple,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(CircleShape)
                                    )
                                    if (!goal.targetDate.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Target selesai: ${goal.targetDate} • Prioritas: ${goal.priority}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SwivlyColors.SecondaryText
                                        )
                                    }
                                }
                            }
                        }

                        if (isOwner) {
                            item {
                                CleanSurfacePanel(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Perbarui Progress Manual", style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Nilai baru: ${sliderProgress.toInt()} / ${goal.targetProgress.toInt()} ${goal.unit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SwivlyColors.PrimaryPurple
                                        )
                                        Slider(
                                            value = sliderProgress,
                                            onValueChange = { sliderProgress = it },
                                            valueRange = 0f..goal.targetProgress.toFloat().coerceAtLeast(1f),
                                            colors = SliderDefaults.colors(
                                                thumbColor = SwivlyColors.PrimaryPurple,
                                                activeTrackColor = SwivlyColors.PrimaryPurple
                                            )
                                        )
                                        OutlinedTextField(
                                            value = note,
                                            onValueChange = { note = it },
                                            label = { Text("Catatan perkembangan (opsional)") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    onUpdateProgress(goalId, sliderProgress.toDouble(), note)
                                                    note = ""
                                                },
                                                enabled = !uiState.isSubmitting,
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Simpan Progress")
                                            }
                                            OutlinedButton(
                                                onClick = { onLogJournalForGoal(goal.id, goal.groupId) },
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Journal")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (goal.status == "active") {
                                                OutlinedButton(
                                                    onClick = { onUpdateStatus(goalId, "paused") },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Jeda")
                                                }
                                            } else if (goal.status == "paused") {
                                                OutlinedButton(
                                                    onClick = { onUpdateStatus(goalId, "active") },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Lanjutkan")
                                                }
                                            }
                                            if (goal.status != "completed") {
                                                OutlinedButton(
                                                    onClick = { onUpdateStatus(goalId, "completed") },
                                                    shape = RoundedCornerShape(50),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SwivlyColors.SuccessEmerald, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Tandai Selesai")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.progressHistory.isNotEmpty()) {
                            item {
                                Text("Riwayat Perkembangan", style = MaterialTheme.typography.titleLarge)
                            }
                            items(uiState.progressHistory, key = { "hist_${it.id}" }) { hist ->
                                CleanSurfacePanel(modifier = Modifier.fillMaxWidth().animateItem()) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${hist.previousValue.toInt()} -> ${hist.newValue.toInt()} ${goal.unit} (${hist.source})",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            if (hist.note.isNotBlank()) {
                                                Text(hist.note, style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                            }
                                        }
                                        Text(hist.createdAt.take(10), style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
                                    }
                                }
                            }
                        }

                        if (uiState.linkedJournals.isNotEmpty()) {
                            item {
                                Text("Journal Terkait", style = MaterialTheme.typography.titleLarge)
                            }
                            items(uiState.linkedJournals, key = { "gj_${it.id}" }) { j ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenJournal(j.id) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(j.whatLearned, style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${j.durationMinutes} menit • ${j.createdAt.take(10)}", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
