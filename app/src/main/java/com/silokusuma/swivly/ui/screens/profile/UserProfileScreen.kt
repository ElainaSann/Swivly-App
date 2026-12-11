package com.silokusuma.swivly.ui.screens.profile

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CategoryBadge
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.LiquidGlassPanel
import com.silokusuma.swivly.ui.components.SwivlyAvatar
import com.silokusuma.swivly.ui.components.SwivlyEmptyState
import com.silokusuma.swivly.ui.components.SwivlyErrorState
import com.silokusuma.swivly.ui.components.SwivlyLoadingState
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.ProfileUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserProfileScreen(
    targetUserId: Long?,
    uiState: ProfileUiState,
    onLoad: (Long?) -> Unit,
    onBack: (() -> Unit)?,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFollow: (Long, Boolean) -> Unit,
    onOpenGoalDetail: (Long) -> Unit,
    onOpenJournalDetail: (Long) -> Unit
) {
    LaunchedEffect(targetUserId) { onLoad(targetUserId) }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.user != null }?.let {
            SwivlyToastManager.showError(it)
        }
    }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SwivlyTopBar(
                title = if (uiState.isOwnProfile) "Profil Saya" else uiState.user?.name ?: "Profil",
                onBack = onBack,
                actions = {
                    if (uiState.isOwnProfile) {
                        IconButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_btn")) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Profil")
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("settings_btn")) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan")
                        }
                    }
                }
            )

            val user = uiState.user
            when {
                uiState.isLoading && user == null -> SwivlyLoadingState("Memuat profil...")
                uiState.errorMessage != null && user == null -> SwivlyErrorState(uiState.errorMessage, onRetry = { onLoad(targetUserId) })
                user != null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            LiquidGlassPanel(shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    SwivlyAvatar(name = user.name, avatarUrl = user.avatarUrl, size = 78.dp)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(user.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    Text("@${user.username}", style = MaterialTheme.typography.bodyMedium, color = SwivlyColors.PrimaryPurple)
                                    if (user.bio.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(user.bio, style = MaterialTheme.typography.bodyMedium, color = SwivlyColors.SecondaryText)
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        StatItem("${user.followersCount}", "Followers")
                                        StatItem("${user.followingCount}", "Following")
                                        StatItem("${user.goalsCompleted}", "Goal Selesai")
                                        StatItem("${user.totalJournals}", "Aktivitas")
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Total waktu belajar: ${user.totalStudyMinutes} menit",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SwivlyColors.DeepPurple
                                    )

                                    if (!uiState.isOwnProfile) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        if (user.isFollowing) {
                                            OutlinedButton(
                                                onClick = { onToggleFollow(user.id, true) },
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Mengikuti") }
                                        } else {
                                            Button(
                                                onClick = { onToggleFollow(user.id, false) },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Ikuti Pembelajar") }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedButton(
                                                onClick = onEditProfile,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Edit Profil") }
                                            OutlinedButton(
                                                onClick = onOpenSettings,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Pengaturan") }
                                        }
                                    }
                                }
                            }
                        }

                        if (user.achievements.isNotEmpty()) {
                            item {
                                Text("Achievements", style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    user.achievements.forEach { badge ->
                                        CleanSurfacePanel(shape = RoundedCornerShape(14.dp)) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = SwivlyColors.PrimaryPurple, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(badge.title, style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item { Text("Riwayat & Target Belajar", style = MaterialTheme.typography.titleLarge) }
                        if (uiState.goals.isEmpty()) {
                            item {
                                SwivlyEmptyState(
                                    title = "Belum ada target belajar",
                                    subtitle = "Target belajar yang dibuat akan muncul di sini."
                                )
                            }
                        } else {
                            items(uiState.goals, key = { "pg_${it.id}" }) { goal ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenGoalDetail(goal.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                            Text("${goal.category} • ${goal.status}", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                        }
                                        CategoryBadge("${goal.progressPercent.toInt()}%")
                                    }
                                }
                            }
                        }

                        item { Text("Public Journal", style = MaterialTheme.typography.titleLarge) }
                        items(uiState.journals, key = { "pj_${it.id}" }) { j ->
                            CleanSurfacePanel(
                                modifier = Modifier.fillMaxWidth().animateItem(),
                                onClick = { onOpenJournalDetail(j.id) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(j.whatLearned, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("${j.durationMinutes} menit • ${j.likesCount} suka • ${j.createdAt.take(10)}", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = SwivlyColors.PrimaryText, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
    }
}
