package com.silokusuma.swivly.ui.screens.explore

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.data.remote.UserDto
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
import com.silokusuma.swivly.ui.viewmodel.ExploreUiState

private val exploreCategories = listOf("Programming", "UI/UX", "Language", "Mathematics", "Science", "General")
private val exploreTypes = listOf(
    "all" to "Semua",
    "users" to "Pengguna",
    "groups" to "Kelompok",
    "challenges" to "Tantangan",
    "goals" to "Target",
    "journals" to "Journal"
)

@Composable
fun ExploreScreen(
    uiState: ExploreUiState,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectType: (String) -> Unit,
    onToggleFollow: (UserDto) -> Unit,
    onOpenUserProfile: (Long) -> Unit,
    onOpenGroupDetail: (Long) -> Unit,
    onOpenChallengeDetail: (Long) -> Unit,
    onOpenGoalDetail: (Long) -> Unit,
    onOpenJournalDetail: (Long) -> Unit
) {
    val d = uiState.data
    val isEmpty = d.users.isEmpty() && d.groups.isEmpty() && d.challenges.isEmpty() && d.goals.isEmpty() && d.journals.isEmpty()

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() && !isEmpty }?.let { SwivlyToastManager.showError(it) }
    }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SwivlyTopBar(
                title = "Explore",
                subtitle = "Temukan teman belajar, kelompok, dan tantangan"
            )

            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Cari topik, nama, atau kelompok...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = {
                            onQueryChange("")
                            onSearchSubmit()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SwivlyColors.Surface,
                    unfocusedContainerColor = SwivlyColors.Surface,
                    focusedBorderColor = SwivlyColors.PrimaryPurple,
                    unfocusedBorderColor = SwivlyColors.DividerSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("explore_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(exploreTypes) { (key, label) ->
                    FilterChip(
                        selected = uiState.selectedType == key,
                        onClick = { onSelectType(key) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SwivlyColors.PrimaryPurple,
                            selectedLabelColor = SwivlyColors.Surface
                        )
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(exploreCategories) { cat ->
                    FilterChip(
                        selected = uiState.selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SwivlyColors.SoftPurple,
                            selectedLabelColor = SwivlyColors.DeepPurple
                        )
                    )
                }
            }

            when {
                uiState.isLoading -> SwivlyLoadingState("Mencari di komunitas SWIVLY...")
                uiState.errorMessage != null && isEmpty -> SwivlyErrorState(uiState.errorMessage, onRetry = onSearchSubmit)
                isEmpty -> SwivlyEmptyState(
                    title = "Belum ada hasil ditemukan",
                    subtitle = "Coba kata kunci atau kategori lain untuk menjelajahi jaringan belajar.",
                    icon = Icons.Rounded.Explore
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (d.users.isNotEmpty()) {
                            item { Text("Pembelajar", style = MaterialTheme.typography.titleLarge) }
                            items(d.users, key = { "eu_${it.id}" }) { user ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenUserProfile(user.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SwivlyAvatar(name = user.name, avatarUrl = user.avatarUrl, size = 44.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.name, style = MaterialTheme.typography.titleMedium)
                                            Text("@${user.username} • ${user.goalsCompleted} goal selesai", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                        }
                                        if (user.isFollowing) {
                                            OutlinedButton(
                                                onClick = { onToggleFollow(user) },
                                                shape = RoundedCornerShape(50)
                                            ) { Text("Mengikuti") }
                                        } else {
                                            Button(
                                                onClick = { onToggleFollow(user) },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple)
                                            ) { Text("Ikuti") }
                                        }
                                    }
                                }
                            }
                        }

                        if (d.groups.isNotEmpty()) {
                            item { Text("Kelompok Belajar", style = MaterialTheme.typography.titleLarge) }
                            items(d.groups, key = { "egr_${it.id}" }) { gr ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenGroupDetail(gr.id) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(gr.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            CategoryBadge(gr.category)
                                        }
                                        if (gr.description.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(gr.description, style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("${gr.membersCount} anggota • Progress rata-rata ${gr.overallProgress.toInt()}%", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.PrimaryPurple)
                                    }
                                }
                            }
                        }

                        if (d.challenges.isNotEmpty()) {
                            item { Text("Tantangan", style = MaterialTheme.typography.titleLarge) }
                            items(d.challenges, key = { "ech_${it.id}" }) { ch ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenChallengeDetail(ch.id) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(ch.title, style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${ch.groupName} • ${ch.durationDays} hari • ${ch.participantsCount} peserta", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                    }
                                }
                            }
                        }

                        if (d.goals.isNotEmpty()) {
                            item { Text("Target Belajar Publik", style = MaterialTheme.typography.titleLarge) }
                            items(d.goals, key = { "egl_${it.id}" }) { goal ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenGoalDetail(goal.id) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(goal.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            CategoryBadge("${goal.progressPercent.toInt()}%")
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Oleh ${goal.author?.name ?: "Peer"} • ${goal.category}", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                                    }
                                }
                            }
                        }

                        if (d.journals.isNotEmpty()) {
                            item { Text("Journal Belajar Publik", style = MaterialTheme.typography.titleLarge) }
                            items(d.journals, key = { "ej_${it.id}" }) { j ->
                                CleanSurfacePanel(
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                    onClick = { onOpenJournalDetail(j.id) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(j.whatLearned, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${j.author.name} • ${j.durationMinutes} menit • ${j.likesCount} suka", style = MaterialTheme.typography.labelMedium, color = SwivlyColors.SecondaryText)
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
