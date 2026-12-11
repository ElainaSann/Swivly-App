package com.silokusuma.swivly.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.data.remote.UserDto
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.SwivlyAvatar
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.EditProfileUiState

@Composable
fun EditProfileScreen(
    currentUser: UserDto?,
    uiState: EditProfileUiState,
    onInit: () -> Unit,
    onUploadAvatar: (android.net.Uri) -> Unit,
    onSave: (name: String, username: String, bio: String, isPrivate: Boolean) -> Unit,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) { onInit() }
    LaunchedEffect(uiState.saved) { if (uiState.saved) onSaved() }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showError(it) }
    }
    LaunchedEffect(uiState.fieldErrors) {
        if (uiState.fieldErrors.isNotEmpty() && uiState.errorMessage.isNullOrBlank()) {
            SwivlyToastManager.showWarning(uiState.fieldErrors.values.first())
        }
    }

    var name by remember(currentUser) { mutableStateOf(currentUser?.name ?: "") }
    var username by remember(currentUser) { mutableStateOf(currentUser?.username ?: "") }
    var bio by remember(currentUser) { mutableStateOf(currentUser?.bio ?: "") }
    var isPrivate by remember(currentUser) { mutableStateOf(currentUser?.isPrivate ?: false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadAvatar(uri)
    }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            SwivlyTopBar(title = "Edit Profil", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SwivlyAvatar(
                    name = name.ifBlank { "S" },
                    avatarUrl = uiState.uploadedAvatarUrl ?: currentUser?.avatarUrl,
                    size = 86.dp
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !uiState.isUploadingAvatar,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(if (uiState.isUploadingAvatar) "Mengunggah foto..." else "Ubah Foto Profil")
                }

                CleanSurfacePanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nama Lengkap") },
                            isError = uiState.fieldErrors.containsKey("name"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' } },
                            label = { Text("Username") },
                            isError = uiState.fieldErrors.containsKey("username"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("Bio belajar & minat") },
                            minLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Akun Privat", style = MaterialTheme.typography.titleSmall)
                                Text("Batasi visibilitas profil di komunitas", style = MaterialTheme.typography.bodySmall, color = SwivlyColors.SecondaryText)
                            }
                            Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { onSave(name, username, bio, isPrivate) },
                    enabled = !uiState.isSaving && !uiState.isUploadingAvatar,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                    } else {
                        Text("Simpan Profil")
                    }
                }
            }
        }
    }
}
