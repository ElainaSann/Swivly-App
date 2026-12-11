package com.silokusuma.swivly.ui.screens.journals

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.silokusuma.swivly.data.remote.JournalDto
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.CreateJournalUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateJournalScreen(
    preselectedGoalId: Long?,
    preselectedGroupId: Long?,
    uiState: CreateJournalUiState,
    onInit: () -> Unit,
    onUploadPhoto: (android.net.Uri) -> Unit,
    onSubmit: (
        goalId: Long?,
        groupId: Long?,
        whatLearned: String,
        understood: String,
        difficulties: String,
        durationMinutes: String,
        progressIncrement: String,
        attachmentUrl: String,
        visibility: String
    ) -> Unit,
    onCreated: (JournalDto) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) { onInit() }
    LaunchedEffect(uiState.createdJournal) {
        uiState.createdJournal?.let(onCreated)
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showError(it) }
    }
    LaunchedEffect(uiState.fieldErrors) {
        if (uiState.fieldErrors.isNotEmpty() && uiState.errorMessage.isNullOrBlank()) {
            SwivlyToastManager.showWarning(uiState.fieldErrors.values.first())
        }
    }

    var selectedGoalId by remember(preselectedGoalId) { mutableStateOf(preselectedGoalId) }
    var whatLearned by remember { mutableStateOf("") }
    var understood by remember { mutableStateOf("") }
    var difficulties by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableStateOf("45") }
    var progressIncrement by remember { mutableStateOf("1") }
    var attachmentUrl by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("public") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadPhoto(uri)
    }

    AmbientSwivlyBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            SwivlyTopBar(
                title = "Tulis Progress Journal",
                subtitle = "Dokumentasikan hasil belajarmu",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CleanSurfacePanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.availableGoals.isNotEmpty()) {
                            Text("Kaitkan dengan Goal (opsional)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedGoalId == null,
                                    onClick = { selectedGoalId = null },
                                    label = { Text("Umum") }
                                )
                                uiState.availableGoals.forEach { goal ->
                                    FilterChip(
                                        selected = selectedGoalId == goal.id,
                                        onClick = { selectedGoalId = goal.id },
                                        label = { Text(goal.title) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = whatLearned,
                            onValueChange = { whatLearned = it },
                            label = { Text("Apa yang dipelajari hari ini?") },
                            isError = uiState.fieldErrors.containsKey("what_learned"),
                            minLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journal_what_learned_input")
                        )

                        OutlinedTextField(
                            value = understood,
                            onValueChange = { understood = it },
                            label = { Text("Hal yang berhasil dipahami") },
                            minLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = difficulties,
                            onValueChange = { difficulties = it },
                            label = { Text("Kesulitan yang ditemukan (opsional)") },
                            minLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = durationMinutes,
                                onValueChange = { durationMinutes = it.filter { c -> c.isDigit() } },
                                label = { Text("Durasi (menit)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            if (selectedGoalId != null) {
                                OutlinedTextField(
                                    value = progressIncrement,
                                    onValueChange = { progressIncrement = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("+ Progress Goal") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = attachmentUrl,
                            onValueChange = { attachmentUrl = it },
                            label = { Text("Tautan catatan / repository (opsional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (!uiState.uploadedPhotoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = uiState.uploadedPhotoUrl,
                                contentDescription = "Foto dokumentasi",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !uiState.isUploadingPhoto,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (uiState.isUploadingPhoto) "Mengunggah foto..." else "Tambah Foto Hasil Belajar")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = visibility == "public",
                                onClick = { visibility = "public" },
                                label = { Text("Publik") }
                            )
                            FilterChip(
                                selected = visibility == "private",
                                onClick = { visibility = "private" },
                                label = { Text("Privat") }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onSubmit(
                            selectedGoalId,
                            preselectedGroupId,
                            whatLearned,
                            understood,
                            difficulties,
                            durationMinutes,
                            if (selectedGoalId != null) progressIncrement else "0",
                            attachmentUrl,
                            visibility
                        )
                    },
                    enabled = !uiState.isSaving && !uiState.isUploadingPhoto,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_journal_button")
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                    } else {
                        Text("Bagikan Progress Journal")
                    }
                }
            }
        }
    }
}
