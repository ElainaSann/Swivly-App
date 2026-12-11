package com.silokusuma.swivly.ui.screens.home

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.silokusuma.swivly.data.remote.ChallengeDto
import com.silokusuma.swivly.data.remote.FeedItemDto
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CategoryBadge
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.LiquidGlassPanel
import com.silokusuma.swivly.ui.components.SwivlyAvatar
import com.silokusuma.swivly.ui.components.SwivlyEmptyState
import com.silokusuma.swivly.ui.components.SwivlyErrorState
import com.silokusuma.swivly.ui.components.SwivlyLoadingState
import com.silokusuma.swivly.ui.components.SwivlySkeletonCard
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.HomeUiState
import java.time.LocalTime

@Composable
fun HomeDashboardScreen(
    uiState: HomeUiState,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCreateGoal: () -> Unit,
    onOpenCreateJournal: () -> Unit,
    onOpenJournalsTimeline: () -> Unit,
    onOpenGoalDetail: (Long) -> Unit,
    onOpenChallengeDetail: (Long) -> Unit,
    onOpenJournalComments: (Long) -> Unit,
    onOpenUserProfile: (Long) -> Unit,
    onOpenGroupDetail: (Long) -> Unit,
    onToggleLike: (FeedItemDto) -> Unit,
    onToggleBookmark: (FeedItemDto) -> Unit
) {
    val context = LocalContext.current
    val greeting = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 11 -> "Selamat Pagi"
            hour < 15 -> "Selamat Siang"
            hour < 19 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    }

    val listState = rememberLazyListState()
    val shouldLoadMore by remember(uiState.canLoadMore, uiState.isLoadingMore, uiState.feedItems.size) {
        derivedStateOf {
            if (!uiState.canLoadMore || uiState.isLoadingMore || uiState.feedItems.isEmpty()) return@derivedStateOf false
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = listState.layoutInfo.totalItemsCount
            totalItems > 0 && lastVisible >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && uiState.feedItems.isNotEmpty() }?.let {
            SwivlyToastManager.showError(it)
        }
    }

    AmbientSwivlyBackdrop {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Greeting + Notification Bell
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SwivlyAvatar(
                        name = uiState.user?.name ?: "Learner",
                        avatarUrl = uiState.user?.avatarUrl,
                        size = 46.dp,
                        modifier = Modifier.clickable {
                            uiState.user?.id?.let(onOpenUserProfile)
                        }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.bodySmall,
                            color = SwivlyColors.SecondaryText
                        )
                        Text(
                            text = uiState.user?.name?.ifBlank { "Pembelajar SWIVLY" } ?: "Pembelajar SWIVLY",
                            style = MaterialTheme.typography.headlineSmall,
                            color = SwivlyColors.PrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = SwivlyColors.GlassWhite,
                        border = BorderStroke(1.dp, SwivlyColors.DividerSubtle)
                    ) {
                        IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Muat ulang", tint = SwivlyColors.PrimaryText)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = SwivlyColors.GlassWhite,
                        border = BorderStroke(1.dp, SwivlyColors.DividerSubtle)
                    ) {
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (uiState.summary.unreadNotifications > 0) {
                                        Badge(containerColor = SwivlyColors.PrimaryPurple) {
                                            Text(uiState.summary.unreadNotifications.coerceAtMost(99).toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                    tint = SwivlyColors.PrimaryText
                                )
                            }
                        }
                    }
                }
            }

            // Liquid Glass Learning Summary Hero
            item {
                LiquidGlassPanel(
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Ringkasan Belajar",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SwivlyColors.PrimaryText
                                )
                                Text(
                                    text = "${uiState.summary.activeGoals} target aktif • ${uiState.summary.completedGoals} selesai",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SwivlyColors.SecondaryText
                                )
                            }
                            CategoryBadge(label = "${uiState.summary.overallProgress.toInt()}%")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { (uiState.summary.overallProgress.toFloat() / 100f).coerceIn(0f, 1f) },
                            color = SwivlyColors.PrimaryPurple,
                            trackColor = SwivlyColors.SoftPurple,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Total durasi: ${uiState.summary.totalStudyMinutes} menit",
                                style = MaterialTheme.typography.labelMedium,
                                color = SwivlyColors.SecondaryText
                            )
                            Text(
                                text = "Learn together. Grow consistently.",
                                style = MaterialTheme.typography.labelMedium,
                                color = SwivlyColors.PrimaryPurple
                            )
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        AssistChip(
                            onClick = onOpenCreateGoal,
                            label = { Text("Buat Target") },
                            leadingIcon = {
                                Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = SwivlyColors.Surface,
                                leadingIconContentColor = SwivlyColors.PrimaryPurple
                            ),
                            modifier = Modifier.testTag("quick_create_goal")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenCreateJournal,
                            label = { Text("Tulis Journal") },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = SwivlyColors.Surface,
                                leadingIconContentColor = SwivlyColors.PrimaryPurple
                            ),
                            modifier = Modifier.testTag("quick_create_journal")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenJournalsTimeline,
                            label = { Text("Timeline Journal") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = SwivlyColors.Surface,
                                leadingIconContentColor = SwivlyColors.DeepPurple
                            ),
                            modifier = Modifier.testTag("quick_open_journals")
                        )
                    }
                }
            }

            // Active Goals Horizontal Strip
            if (uiState.activeGoals.isNotEmpty()) {
                item {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Target Aktifmu", style = MaterialTheme.typography.titleLarge, color = SwivlyColors.PrimaryText)
                            TextButton(onClick = onOpenCreateGoal) {
                                Text("+ Baru", color = SwivlyColors.PrimaryPurple)
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.activeGoals, key = { "goal_${it.id}" }) { goal ->
                                ActiveGoalStripItem(
                                    goal = goal,
                                    onClick = { onOpenGoalDetail(goal.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }

            // Ongoing Group Challenges
            if (uiState.ongoingChallenges.isNotEmpty()) {
                item {
                    Column {
                        Text(
                            text = "Tantangan Kelompok Berlangsung",
                            style = MaterialTheme.typography.titleLarge,
                            color = SwivlyColors.PrimaryText,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.ongoingChallenges, key = { "ch_${it.id}" }) { ch ->
                                ChallengeMiniItem(
                                    ch = ch,
                                    onClick = { onOpenChallengeDetail(ch.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }

            // Social Learning Feed Header
            item {
                Text(
                    text = "Perkembangan Belajar Komunitas",
                    style = MaterialTheme.typography.titleLarge,
                    color = SwivlyColors.PrimaryText,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            when {
                uiState.isLoading -> {
                    item { SwivlyLoadingState("Memuat aktivitas belajar teman...") }
                }
                uiState.errorMessage != null && uiState.feedItems.isEmpty() -> {
                    item {
                        SwivlyErrorState(
                            message = uiState.errorMessage,
                            onRetry = onRefresh,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
                uiState.feedItems.isEmpty() -> {
                    item {
                        SwivlyEmptyState(
                            title = "Belum ada aktivitas belajar",
                            subtitle = "Buat target belajar atau dokumentasikan sesi belajarmu yang pertama!",
                            actionLabel = "Tulis Journal Pertama",
                            onAction = onOpenCreateJournal
                        )
                    }
                }
                else -> {
                    items(
                        items = uiState.feedItems,
                        key = { "${it.itemType}_${it.entityId}_${it.createdAt}" }
                    ) { item ->
                        FeedActivityItem(
                            item = item,
                            onAuthorClick = { onOpenUserProfile(item.author.id) },
                            onGoalClick = { item.goalId?.let(onOpenGoalDetail) },
                            onGroupClick = { item.groupId?.let(onOpenGroupDetail) },
                            onLikeClick = { onToggleLike(item) },
                            onCommentClick = { onOpenJournalComments(item.entityId) },
                            onBookmarkClick = { onToggleBookmark(item) },
                            onShareClick = {
                                val text = "${item.author.name} berbagi progres di SWIVLY:\n${item.title}\n\nLearn together. Grow consistently."
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Bagikan Progres Belajar"))
                            },
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .animateItem()
                        )
                    }

                    if (uiState.isLoadingMore) {
                        item(key = "feed_lazy_loading_footer") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SwivlySkeletonCard()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = SwivlyColors.PrimaryPurple,
                                        trackColor = SwivlyColors.SoftPurple,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Memuat lebih banyak progres...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SwivlyColors.SecondaryText
                                    )
                                }
                            }
                        }
                    } else if (uiState.canLoadMore) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                TextButton(onClick = onLoadMore) {
                                    Text("Muat lebih banyak", color = SwivlyColors.PrimaryPurple)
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
private fun ActiveGoalStripItem(
    goal: GoalDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CleanSurfacePanel(
        modifier = modifier.width(235.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(label = goal.category)
                Text(
                    text = "${goal.progressPercent.toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = SwivlyColors.PrimaryPurple
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = goal.title,
                style = MaterialTheme.typography.titleMedium,
                color = SwivlyColors.PrimaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (goal.progressPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                color = SwivlyColors.PrimaryPurple,
                trackColor = SwivlyColors.SoftPurple,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${goal.currentProgress.toInt()} / ${goal.targetProgress.toInt()} ${goal.unit}",
                style = MaterialTheme.typography.labelMedium,
                color = SwivlyColors.SecondaryText
            )
        }
    }
}

@Composable
private fun ChallengeMiniItem(
    ch: ChallengeDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CleanSurfacePanel(
        modifier = modifier.width(240.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = SwivlyColors.WarningAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = ch.groupName,
                    style = MaterialTheme.typography.labelMedium,
                    color = SwivlyColors.SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = ch.title,
                style = MaterialTheme.typography.titleMedium,
                color = SwivlyColors.PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${ch.participantsCount} peserta • ${ch.durationDays} hari",
                style = MaterialTheme.typography.bodySmall,
                color = SwivlyColors.SecondaryText
            )
        }
    }
}

@Composable
private fun FeedActivityItem(
    item: FeedItemDto,
    onAuthorClick: () -> Unit,
    onGoalClick: () -> Unit,
    onGroupClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CleanSurfacePanel(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SwivlyAvatar(
                    name = item.author.name,
                    avatarUrl = item.author.avatarUrl,
                    size = 40.dp,
                    modifier = Modifier.clickable(onClick = onAuthorClick)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorClick)
                ) {
                    Text(
                        text = item.author.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = SwivlyColors.PrimaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "@${item.author.username} • ${item.createdAt.take(10)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SwivlyColors.SecondaryText
                    )
                }
                val badgeLabel = when (item.itemType) {
                    "goal_completed" -> "Goal Selesai"
                    "goal_created" -> "Target Baru"
                    else -> "${item.durationMinutes} mnt"
                }
                val badgeBg = if (item.itemType == "goal_completed") SwivlyColors.SuccessSoft else SwivlyColors.SoftPurple
                val badgeTint = if (item.itemType == "goal_completed") SwivlyColors.SuccessEmerald else SwivlyColors.DeepPurple
                CategoryBadge(label = badgeLabel, containerColor = badgeBg, contentColor = badgeTint)
            }

            if (!item.goalTitle.isNullOrBlank() || !item.groupName.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!item.goalTitle.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SwivlyColors.Background)
                                .clickable(onClick = onGoalClick)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SwivlyColors.PrimaryPurple,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.goalTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = SwivlyColors.PrimaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!item.groupName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SwivlyColors.Background)
                                .clickable(onClick = onGroupClick)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = SwivlyColors.DeepPurple,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.groupName,
                                style = MaterialTheme.typography.labelMedium,
                                color = SwivlyColors.PrimaryText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = SwivlyColors.PrimaryText
            )
            if (item.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SwivlyColors.SecondaryText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.itemType != "journal") {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (item.progressPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                    color = if (item.itemType == "goal_completed") SwivlyColors.SuccessEmerald else SwivlyColors.PrimaryPurple,
                    trackColor = SwivlyColors.SoftPurple,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape)
                )
            }

            if (!item.mediaUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                AsyncImage(
                    model = item.mediaUrl,
                    contentDescription = "Dokumentasi belajar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            if (item.itemType == "journal") {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onLikeClick) {
                            Icon(
                                imageVector = if (item.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Suka",
                                tint = if (item.isLiked) SwivlyColors.ErrorRose else SwivlyColors.SecondaryText
                            )
                        }
                        Text("${item.likesCount}", style = MaterialTheme.typography.labelLarge, color = SwivlyColors.SecondaryText)

                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = onCommentClick) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Komentar",
                                tint = SwivlyColors.SecondaryText
                            )
                        }
                        Text("${item.commentsCount}", style = MaterialTheme.typography.labelLarge, color = SwivlyColors.SecondaryText)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBookmarkClick) {
                            Icon(
                                imageVector = if (item.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Simpan",
                                tint = if (item.isBookmarked) SwivlyColors.PrimaryPurple else SwivlyColors.SecondaryText
                            )
                        }
                        IconButton(onClick = onShareClick) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.action_share),
                                tint = SwivlyColors.SecondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}
