package com.silokusuma.swivly.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.UpdateUiState
import java.util.Locale

@Composable
fun SwivlyUpdateDialog(
    uiState: UpdateUiState,
    onApplyUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    val latest = uiState.latestVersion ?: return

    Dialog(
        onDismissRequest = {
            if (!uiState.forceUpdate && !uiState.isDownloading) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !uiState.forceUpdate && !uiState.isDownloading,
            dismissOnClickOutside = !uiState.forceUpdate && !uiState.isDownloading
        )
    ) {
        LiquidGlassPanel(
            shape = RoundedCornerShape(28.dp),
            alpha = 0.96f,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ota_update_dialog")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SwivlyColors.SoftPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            tint = SwivlyColors.PrimaryPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        CategoryBadge(label = "Update Ringan Tersedia")
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.title.ifBlank { "Pembaruan v$latest" },
                            style = MaterialTheme.typography.titleMedium,
                            color = SwivlyColors.PrimaryText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                CleanSurfacePanel(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Versi v${uiState.currentVersion} → v$latest",
                                style = MaterialTheme.typography.labelLarge,
                                color = SwivlyColors.DeepPurple,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("ota_version_transition")
                            )
                            Text(
                                text = formatPatchSize(uiState.packageSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = SwivlyColors.SecondaryText
                            )
                        }
                        Text(
                            text = "Untuk SWIVLY dasar v${uiState.targetBaseVersion} • Hanya unduh paket konfigurasi kecil",
                            style = MaterialTheme.typography.bodySmall,
                            color = SwivlyColors.SecondaryText
                        )
                    }
                }

                if (uiState.releaseNotes.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = SwivlyColors.PrimaryPurple,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = uiState.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = SwivlyColors.PrimaryText
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!uiState.forceUpdate) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !uiState.isDownloading,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ota_dismiss_update_button")
                        ) {
                            Text("Nanti")
                        }
                    }

                    Button(
                        onClick = onApplyUpdate,
                        enabled = !uiState.isDownloading,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SwivlyColors.PrimaryPurple,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("ota_apply_update_button")
                    ) {
                        if (uiState.isDownloading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Memasang...")
                        } else {
                            Text("Pasang Update")
                        }
                    }
                }
            }
        }
    }
}

private fun formatPatchSize(bytes: Long): String {
    if (bytes <= 0L) return "Paket kecil"
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    return String.format(Locale.US, "%.1f KB", kb)
}
