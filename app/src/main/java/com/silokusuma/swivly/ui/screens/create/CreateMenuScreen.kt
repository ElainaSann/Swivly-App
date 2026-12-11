package com.silokusuma.swivly.ui.screens.create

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.LiquidGlassPanel
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors

@Composable
fun CreateMenuScreen(
    onCreateGoal: () -> Unit,
    onCreateJournal: () -> Unit,
    onCreateGroup: () -> Unit,
    onOpenChallenges: () -> Unit
) {
    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SwivlyTopBar(
                title = "Buat & Dokumentasikan",
                subtitle = "Pilih langkah belajar berikutnya"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    CreateActionGlassTile(
                        title = "Buat Learning Goal",
                        subtitle = "Tetapkan target belajar, prioritas, durasi, dan visibilitas.",
                        icon = Icons.Rounded.Flag,
                        accentBg = SwivlyColors.SoftPurple,
                        accentTint = SwivlyColors.PrimaryPurple,
                        tag = "create_menu_goal",
                        onClick = onCreateGoal
                    )
                }
                item {
                    CreateActionGlassTile(
                        title = "Tulis Progress Journal",
                        subtitle = "Catat materi yang dipelajari, pemahaman, kendala, dan durasi belajar.",
                        icon = Icons.Rounded.AutoStories,
                        accentBg = SwivlyColors.SuccessSoft,
                        accentTint = SwivlyColors.SuccessEmerald,
                        tag = "create_menu_journal",
                        onClick = onCreateJournal
                    )
                }
                item {
                    CreateActionGlassTile(
                        title = "Buat Kelompok Belajar",
                        subtitle = "Ajak teman dengan kode undangan untuk bertumbuh konsisten.",
                        icon = Icons.Rounded.GroupAdd,
                        accentBg = SwivlyColors.SoftPurple,
                        accentTint = SwivlyColors.DeepPurple,
                        tag = "create_menu_group",
                        onClick = onCreateGroup
                    )
                }
                item {
                    CreateActionGlassTile(
                        title = "Tantangan Kelompok",
                        subtitle = "Buat atau ikuti tantangan komunitas seperti 7 Days Coding Challenge.",
                        icon = Icons.Rounded.EmojiEvents,
                        accentBg = SwivlyColors.WarningSoft,
                        accentTint = SwivlyColors.WarningAmber,
                        tag = "create_menu_challenge",
                        onClick = onOpenChallenges
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateActionGlassTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentBg: Color,
    accentTint: Color,
    tag: String,
    onClick: () -> Unit
) {
    LiquidGlassPanel(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentTint, modifier = Modifier.size(28.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = SwivlyColors.PrimaryText)
                Spacer(modifier = Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = SwivlyColors.PrimaryPurple
            )
        }
    }
}
