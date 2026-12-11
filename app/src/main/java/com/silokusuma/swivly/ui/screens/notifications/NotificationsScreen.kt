package com.silokusuma.swivly.ui.screens.notifications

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.SwivlyAvatar
import com.silokusuma.swivly.ui.components.SwivlyEmptyState
import com.silokusuma.swivly.ui.components.SwivlyErrorState
import com.silokusuma.swivly.ui.components.SwivlyLoadingState
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.NotificationsUiState

@Composable
fun NotificationsScreen(
    uiState: NotificationsUiState,
    onLoad: () -> Unit,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenEntity: (entityType: String?, entityId: Long?) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) { onLoad() }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.notifications.isNotEmpty() }?.let {
            SwivlyToastManager.showError(it)
        }
    }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            SwivlyTopBar(
                title = "Notifikasi",
                subtitle = if (uiState.unreadCount > 0) "${uiState.unreadCount} belum dibaca" else "Semua sudah dibaca",
                onBack = onBack,
                actions = {
                    if (uiState.unreadCount > 0) {
                        IconButton(onClick = onMarkAllRead) {
                            Icon(Icons.Outlined.DoneAll, contentDescription = "Tandai semua dibaca", tint = SwivlyColors.PrimaryPurple)
                        }
                    }
                }
            )

            when {
                uiState.isLoading -> SwivlyLoadingState("Memuat notifikasi...")
                uiState.errorMessage != null && uiState.notifications.isEmpty() -> {
                    SwivlyErrorState(uiState.errorMessage, onRetry = onLoad)
                }
                uiState.notifications.isEmpty() -> {
                    SwivlyEmptyState(
                        title = "Belum ada notifikasi",
                        subtitle = "Interaksi teman belajar, undangan kelompok, dan tantangan baru akan muncul di sini.",
                        icon = Icons.Outlined.NotificationsNone
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.notifications, key = { "nt_${it.id}" }) { notif ->
                            CleanSurfacePanel(
                                modifier = Modifier.fillMaxWidth().animateItem(),
                                onClick = {
                                    if (!notif.isRead) onMarkRead(notif.id)
                                    onOpenEntity(notif.entityType, notif.entityId)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (!notif.isRead) SwivlyColors.SoftPurple.copy(alpha = 0.45f) else SwivlyColors.Surface)
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SwivlyAvatar(
                                        name = notif.actor?.name ?: "SWIVLY",
                                        avatarUrl = notif.actor?.avatarUrl,
                                        size = 40.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(notif.body, style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(notif.createdAt.take(16), style = MaterialTheme.typography.labelSmall, color = SwivlyColors.SecondaryText)
                                    }
                                    if (!notif.isRead) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(SwivlyColors.PrimaryPurple)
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
}
