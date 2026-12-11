package com.silokusuma.swivly.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.SettingsUiState
import com.silokusuma.swivly.ui.viewmodel.UpdateUiState

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    updateState: UpdateUiState = UpdateUiState(),
    onLoad: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onTogglePrivacy: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit = {},
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) { onLoad() }
    LaunchedEffect(uiState.message) {
        uiState.message?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showSuccess(it) }
    }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            SwivlyTopBar(title = "Pengaturan", subtitle = "Akun, privasi, dan aplikasi", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CleanSurfacePanel(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Akun Privat", style = MaterialTheme.typography.titleMedium)
                                Text("Sembunyikan target privat dari eksplorasi publik", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                            }
                            Switch(
                                checked = uiState.isPrivateAccount,
                                onCheckedChange = onTogglePrivacy,
                                enabled = !uiState.isUpdatingPrivacy
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Notifikasi Aktivitas", style = MaterialTheme.typography.titleMedium)
                                Text("Tampilkan pengingat dan dukungan peer learning", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                            }
                            Switch(
                                checked = uiState.notificationsEnabled,
                                onCheckedChange = onToggleNotifications
                            )
                        }
                    }
                }

                CleanSurfacePanel(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Tentang SWIVLY & Pembaruan", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Versi ${updateState.currentVersion} (Base ${updateState.baseVersion}) • Peer Learning Progress Network",
                            style = MaterialTheme.typography.bodySmall,
                            color = SwivlyColors.SecondaryText
                        )
                        OutlinedButton(
                            onClick = onCheckUpdate,
                            enabled = !updateState.isChecking && !updateState.isDownloading,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("check_update_button")
                        ) {
                            if (updateState.isChecking) {
                                CircularProgressIndicator(
                                    color = SwivlyColors.PrimaryPurple,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Memeriksa Pembaruan...")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdateAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cek Update Ringan")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = onLogout,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.ErrorRose),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("logout_button")
                ) {
                    Text("Keluar dari Akun")
                }
            }
        }
    }
}
