package com.silokusuma.swivly.ui.screens.groups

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
import com.silokusuma.swivly.ui.viewmodel.GroupDetailUiState

@Composable
fun GroupDetailScreen(
    groupId: Long,
    uiState: GroupDetailUiState,
    onLoad: (Long) -> Unit,
    onBack: () -> Unit,
    onJoinGroup: (Long) -> Unit,
    onInviteMember: (Long, String) -> Unit,
    onLeaveGroup: (Long) -> Unit,
    onCreateGroupGoal: (Long) -> Unit,
    onOpenGoalDetail: (Long) -> Unit,
    onOpenChallenges: (Long) -> Unit,
    onOpenChallengeDetail: (Long) -> Unit,
    onOpenUserProfile: (Long) -> Unit
) {
    LaunchedEffect(groupId) { onLoad(groupId) }
    LaunchedEffect(uiState.leftGroup) { if (uiState.leftGroup) onBack() }
    LaunchedEffect(uiState.actionMessage) {
        uiState.actionMessage?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showSuccess(it) }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.group != null }?.let { SwivlyToastManager.showError(it) }
    }

    var showInviteDialog by remember { mutableStateOf(false) }
    var inviteUsername by remember { mutableStateOf("") }

    if (showInviteDialog) {
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = { Text("Undang Teman ke Kelompok") },
            text = {
                OutlinedTextField(
                    value = inviteUsername,
                    onValueChange = { inviteUsername = it.lowercase() },
                    label = { Text("Username teman") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showInviteDialog = false
                        onInviteMember(groupId, inviteUsername)
                        inviteUsername = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple)
                ) { Text("Kirim Undangan") }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("Batal") }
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
            val group = uiState.group
            SwivlyTopBar(
                title = group?.name ?: "Detail Kelompok",
                subtitle = group?.let { "${it.membersCount} anggota • Kode: ${it.inviteCode}" },
                onBack = onBack,
                actions = {
                    if (group != null && (group.myRole == "owner" || group.myRole == "admin")) {
                        IconButton(onClick = { showInviteDialog = true }) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = "Undang Teman", tint = SwivlyColors.PrimaryPurple)
                        }
                    }
                    if (group != null && group.isMember) {
                        IconButton(onClick = { onLeaveGroup(groupId) }) {
                            Icon(Icons.Rounded.ExitToApp, contentDescription = "Keluar Kelompok", tint = SwivlyColors.ErrorRose)
                        }
                    }
                }
            )

            when {
                uiState.isLoading -> SwivlyLoadingState("Memuat detail kelompok...")
                uiState.errorMessage != null && group == null -> SwivlyErrorState(uiState.errorMessage, onRetry = { onLoad(groupId) })
                group != null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            LiquidGlassPanel(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (!group.photoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = group.photoUrl,
                                            contentDescription = group.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CategoryBadge(group.category)
                                        CategoryBadge("Kode: ${group.inviteCode}")
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(group.description.ifBlank { "Kelompok belajar kolaboratif di SWIVLY." }, style = MaterialTheme.typography.bodyMedium)
                                    if (group.targetSummary.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("Target Kelompok: ${group.targetSummary}", style = MaterialTheme.typography.labelLarge, color = SwivlyColors.DeepPurple)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    LinearProgressIndicator(
                                        progress = { (group.overallProgress.toFloat() / 100f).coerceIn(0f, 1f) },
                                        color = SwivlyColors.PrimaryPurple,
                                        trackColor = SwivlyColors.SoftPurple,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(9.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Progress keseluruhan: ${group.overallProgress.toInt()}%", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
                                    Spacer(modifier = Modifier.height(12.dp))

                                    if (!group.isMember) {
                                        Button(
                                            onClick = { onJoinGroup(groupId) },
                                            enabled = !uiState.isSubmitting,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Gabung Kelompok")
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onCreateGroupGoal(groupId) },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Target Kelompok")
                                            }
                                            OutlinedButton(
                                                onClick = { onOpenChallenges(groupId) },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Tantangan")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.challenges.isNotEmpty()) {
                            item { Text("Tantangan Kelompok", style = MaterialTheme.typography.titleLarge) }
                            items(uiState.challenges, key = { "gch_${it.id}" }) { ch ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenChallengeDetail(ch.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ch.title, style = MaterialTheme.typography.titleMedium)
                                            Text("${ch.durationDays} hari • ${ch.participantsCount} peserta", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                        }
                                        CategoryBadge("${ch.avgCompletionRate.toInt()}%")
                                    }
                                }
                            }
                        }

                        if (uiState.goals.isNotEmpty()) {
                            item { Text("Target Belajar Kelompok", style = MaterialTheme.typography.titleLarge) }
                            items(uiState.goals, key = { "gg_${it.id}" }) { g ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenGoalDetail(g.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(g.title, style = MaterialTheme.typography.titleMedium)
                                            Text("Oleh ${g.author?.name ?: "Anggota"}", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                        }
                                        CategoryBadge("${g.progressPercent.toInt()}%")
                                    }
                                }
                            }
                        }

                        if (uiState.members.isNotEmpty()) {
                            item { Text("Anggota & Progress (${uiState.members.size})", style = MaterialTheme.typography.titleLarge) }
                            items(uiState.members, key = { "gm_${it.userId}" }) { m ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenUserProfile(m.userId) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SwivlyAvatar(name = m.name, avatarUrl = m.avatarUrl, size = 40.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.name, style = MaterialTheme.typography.titleSmall)
                                            Text("@${m.username} • ${m.role} • ${m.studyMinutes} mnt", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
                                        }
                                        CategoryBadge("${m.avgProgress.toInt()}%")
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
