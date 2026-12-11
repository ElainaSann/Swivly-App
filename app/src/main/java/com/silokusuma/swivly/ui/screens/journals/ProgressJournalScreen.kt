package com.silokusuma.swivly.ui.screens.journals

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.silokusuma.swivly.data.remote.JournalDto
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CategoryBadge
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.SwivlyAvatar
import com.silokusuma.swivly.ui.components.SwivlyEmptyState
import com.silokusuma.swivly.ui.components.SwivlyErrorState
import com.silokusuma.swivly.ui.components.SwivlyLoadingState
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.JournalScreenUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressJournalScreen(
    initialJournalId: Long?,
    goalId: Long?,
    currentUserId: Long,
    uiState: JournalScreenUiState,
    onLoad: (journalId: Long?, goalId: Long?, bookmarkedOnly: Boolean) -> Unit,
    onBack: () -> Unit,
    onCreateJournal: () -> Unit,
    onSelectForComments: (JournalDto) -> Unit,
    onDismissComments: () -> Unit,
    onPostComment: (Long, String) -> Unit,
    onToggleLike: (JournalDto) -> Unit,
    onToggleBookmark: (JournalDto) -> Unit,
    onDeleteJournal: (Long) -> Unit,
    onOpenUserProfile: (Long) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(initialJournalId, goalId) {
        onLoad(initialJournalId, goalId, false)
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.journals.isNotEmpty() }?.let {
            SwivlyToastManager.showError(it)
        }
    }

    if (uiState.selectedJournal != null) {
        val selected = uiState.selectedJournal
        var commentText by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = onDismissComments,
            containerColor = SwivlyColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Komentar (${selected.commentsCount})", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                if (uiState.isLoadingComments) {
                    SwivlyLoadingState("Memuat komentar...")
                } else if (uiState.comments.isEmpty()) {
                    Text(
                        text = "Belum ada komentar. Beri dukungan belajar pertamamu!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SwivlyColors.SecondaryText,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.comments, key = { "c_${it.id}" }) { c ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                SwivlyAvatar(name = c.author.name, avatarUrl = c.author.avatarUrl, size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SwivlyColors.Background)
                                        .padding(10.dp)
                                ) {
                                    Text(c.author.name, style = MaterialTheme.typography.labelLarge)
                                    Text(c.body, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Tulis komentar dukungan...") },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            onPostComment(selected.id, commentText)
                            commentText = ""
                        },
                        enabled = !uiState.isPostingComment && commentText.isNotBlank()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim", tint = SwivlyColors.PrimaryPurple)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateJournal,
                containerColor = SwivlyColors.PrimaryPurple,
                contentColor = Color.White
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Tulis Journal")
            }
        }
    ) { innerPadding ->
        AmbientSwivlyBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                SwivlyTopBar(
                    title = "Progress Journal",
                    subtitle = "Timeline dokumentasi belajar",
                    onBack = onBack
                )

                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !uiState.bookmarkedOnly,
                        onClick = { onLoad(null, goalId, false) },
                        label = { Text("Semua") }
                    )
                    FilterChip(
                        selected = uiState.bookmarkedOnly,
                        onClick = { onLoad(null, goalId, true) },
                        label = { Text("Tersimpan") }
                    )
                }

                when {
                    uiState.isLoading -> SwivlyLoadingState("Memuat journal belajar...")
                    uiState.errorMessage != null && uiState.journals.isEmpty() -> {
                        SwivlyErrorState(uiState.errorMessage, onRetry = { onLoad(null, goalId, uiState.bookmarkedOnly) })
                    }
                    uiState.journals.isEmpty() -> {
                        SwivlyEmptyState(
                            title = "Belum ada catatan journal",
                            subtitle = "Dokumentasikan apa yang kamu pelajari hari ini agar konsisten bertumbuh.",
                            icon = Icons.Rounded.AutoStories,
                            actionLabel = "Tulis Journal",
                            onAction = onCreateJournal
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.journals, key = { "jr_${it.id}" }) { j ->
                                CleanSurfacePanel(modifier = Modifier.fillMaxWidth().animateItem()) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            SwivlyAvatar(
                                                name = j.author.name,
                                                avatarUrl = j.author.avatarUrl,
                                                size = 40.dp,
                                                modifier = Modifier.clickable { onOpenUserProfile(j.author.id) }
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(j.author.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text("@${j.author.username} • ${j.createdAt.take(10)}", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
                                            }
                                            CategoryBadge("${j.durationMinutes} mnt")
                                            if (j.userId == currentUserId) {
                                                IconButton(onClick = { onDeleteJournal(j.id) }) {
                                                    Icon(Icons.Outlined.Delete, contentDescription = "Hapus", tint = SwivlyColors.ErrorRose, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }

                                        if (!j.goalTitle.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            CategoryBadge("Target: ${j.goalTitle}")
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text("Yang dipelajari", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.PrimaryPurple)
                                        Text(j.whatLearned, style = MaterialTheme.typography.bodyLarge, color = SwivlyColors.PrimaryText)

                                        if (j.understood.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("Berhasil dipahami", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SuccessEmerald)
                                            Text(j.understood, style = MaterialTheme.typography.bodyMedium, color = SwivlyColors.SecondaryText)
                                        }

                                        if (j.difficulties.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("Kendala / Tantangan", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.WarningAmber)
                                            Text(j.difficulties, style = MaterialTheme.typography.bodyMedium, color = SwivlyColors.SecondaryText)
                                        }

                                        if (!j.photoUrl.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            AsyncImage(
                                                model = j.photoUrl,
                                                contentDescription = "Foto hasil belajar",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(180.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { onToggleLike(j) }) {
                                                    Icon(
                                                        imageVector = if (j.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                                        contentDescription = "Suka",
                                                        tint = if (j.isLiked) SwivlyColors.ErrorRose else SwivlyColors.SecondaryText
                                                    )
                                                }
                                                Text("${j.likesCount}", style = MaterialTheme.typography.labelLarge)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                IconButton(onClick = { onSelectForComments(j) }) {
                                                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Komentar")
                                                }
                                                Text("${j.commentsCount}", style = MaterialTheme.typography.labelLarge)
                                            }
                                            Row {
                                                IconButton(onClick = { onToggleBookmark(j) }) {
                                                    Icon(
                                                        imageVector = if (j.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                                        contentDescription = "Simpan",
                                                        tint = if (j.isBookmarked) SwivlyColors.PrimaryPurple else SwivlyColors.SecondaryText
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, "${j.author.name} di SWIVLY: ${j.whatLearned}")
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, "Bagikan Journal"))
                                                }) {
                                                    Icon(Icons.Outlined.Share, contentDescription = "Bagikan")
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
        }
    }
}
