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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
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
import com.silokusuma.swivly.ui.viewmodel.GroupListUiState

@Composable
fun GroupListScreen(
    uiState: GroupListUiState,
    onFilterSelected: (String) -> Unit,
    onRefresh: () -> Unit,
    onJoinByCode: (String) -> Unit,
    onOpenGroupDetail: (Long) -> Unit,
    onCreateGroup: () -> Unit,
    onOpenChallenges: () -> Unit
) {
    var showCodeDialog by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }

    LaunchedEffect(uiState.infoMessage) {
        uiState.infoMessage?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showSuccess(it) }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.groups.isNotEmpty() }?.let { SwivlyToastManager.showError(it) }
    }

    if (showCodeDialog) {
        AlertDialog(
            onDismissRequest = { showCodeDialog = false },
            title = { Text("Gabung via Kode Undangan") },
            text = {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.uppercase() },
                    label = { Text("Kode Kelompok (mis. SWV-9K2A4B)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCodeDialog = false
                        onJoinByCode(codeInput)
                        codeInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple)
                ) { Text("Gabung") }
            },
            dismissButton = {
                TextButton(onClick = { showCodeDialog = false }) { Text("Batal") }
            }
        )
    }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SwivlyTopBar(
                title = "Study Groups",
                subtitle = "Kolaborasi target & tantangan belajar",
                actions = {
                    IconButton(onClick = onOpenChallenges, modifier = Modifier.testTag("open_challenges_btn")) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Tantangan", tint = SwivlyColors.WarningAmber)
                    }
                    IconButton(onClick = { showCodeDialog = true }, modifier = Modifier.testTag("join_by_code_btn")) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "Gabung Kode", tint = SwivlyColors.PrimaryPurple)
                    }
                    IconButton(onClick = onCreateGroup, modifier = Modifier.testTag("create_group_btn")) {
                        Icon(Icons.Rounded.Add, contentDescription = "Buat Kelompok", tint = SwivlyColors.PrimaryPurple)
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("all" to "Semua", "joined" to "Diikuti", "discover" to "Jelajah").forEach { (key, label) ->
                    FilterChip(
                        selected = uiState.filter == key,
                        onClick = { onFilterSelected(key) },
                        label = { Text(label) }
                    )
                }
            }

            when {
                uiState.isLoading -> SwivlyLoadingState("Memuat kelompok belajar...")
                uiState.errorMessage != null && uiState.groups.isEmpty() -> SwivlyErrorState(uiState.errorMessage, onRetry = onRefresh)
                uiState.groups.isEmpty() -> {
                    SwivlyEmptyState(
                        title = "Belum ada kelompok belajar",
                        subtitle = "Buat kelompok baru atau gabung menggunakan kode undangan dari temanmu.",
                        icon = Icons.Rounded.Groups,
                        actionLabel = "Buat Kelompok",
                        onAction = onCreateGroup
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { showCodeDialog = true },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Kode Undangan")
                                }
                                Button(
                                    onClick = onCreateGroup,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+ Kelompok Baru")
                                }
                            }
                        }

                        items(uiState.groups, key = { "gr_${it.id}" }) { group ->
                            CleanSurfacePanel(
                                modifier = Modifier.fillMaxWidth().animateItem(),
                                onClick = { onOpenGroupDetail(group.id) }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryBadge(group.category)
                                        if (group.isMember) {
                                            CategoryBadge(
                                                label = (group.myRole ?: "member").uppercase(),
                                                containerColor = SwivlyColors.SuccessSoft,
                                                contentColor = SwivlyColors.SuccessEmerald
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(group.name, style = MaterialTheme.typography.titleLarge, color = SwivlyColors.PrimaryText)
                                    if (group.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(group.description, style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { (group.overallProgress.toFloat() / 100f).coerceIn(0f, 1f) },
                                        color = SwivlyColors.PrimaryPurple,
                                        trackColor = SwivlyColors.SoftPurple,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${group.membersCount} anggota", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
                                        Text("Progress ${group.overallProgress.toInt()}%", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.PrimaryPurple)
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
