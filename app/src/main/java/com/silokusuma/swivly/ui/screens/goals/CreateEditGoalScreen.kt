package com.silokusuma.swivly.ui.screens.goals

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
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.silokusuma.swivly.data.remote.GoalDto
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.CleanSurfacePanel
import com.silokusuma.swivly.ui.components.SwivlyLoadingState
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.GoalFormUiState

private val goalCategories = listOf("Programming", "UI/UX", "Language", "Mathematics", "Science", "General")
private val goalPriorities = listOf("low" to "Rendah", "medium" to "Sedang", "high" to "Tinggi")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEditGoalScreen(
    editingGoalId: Long?,
    groupId: Long?,
    uiState: GoalFormUiState,
    onInitCreate: () -> Unit,
    onLoadEdit: (Long) -> Unit,
    onUploadCover: (android.net.Uri) -> Unit,
    onSave: (
        editingGoalId: Long?,
        title: String,
        description: String,
        category: String,
        targetDate: String?,
        priority: String,
        targetProgress: String,
        currentProgress: String,
        unit: String,
        visibility: String,
        groupId: Long?
    ) -> Unit,
    onSavedSuccess: (GoalDto) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(editingGoalId) {
        if (editingGoalId == null) onInitCreate() else onLoadEdit(editingGoalId)
    }

    LaunchedEffect(uiState.savedGoal) {
        uiState.savedGoal?.let(onSavedSuccess)
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showError(it) }
    }
    LaunchedEffect(uiState.fieldErrors) {
        if (uiState.fieldErrors.isNotEmpty() && uiState.errorMessage.isNullOrBlank()) {
            SwivlyToastManager.showWarning(uiState.fieldErrors.values.first())
        }
    }

    var title by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.title ?: "") }
    var description by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.description ?: "") }
    var category by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.category ?: "Programming") }
    var targetDate by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.targetDate ?: "") }
    var priority by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.priority ?: "medium") }
    var targetProgress by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.targetProgress?.toInt()?.toString() ?: "30") }
    var currentProgress by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.currentProgress?.toInt()?.toString() ?: "0") }
    var unit by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.unit ?: "hari") }
    var visibility by remember(uiState.initialGoal) { mutableStateOf(uiState.initialGoal?.visibility ?: "public") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUploadCover(uri)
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
                title = if (editingGoalId == null) "Buat Learning Goal" else "Edit Learning Goal",
                onBack = onBack
            )

            if (uiState.isLoading) {
                SwivlyLoadingState("Menyiapkan form target...")
            } else {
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
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Judul Target (mis. Belajar Python 30 hari)") },
                                isError = uiState.fieldErrors.containsKey("title"),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("goal_title_input")
                            )

                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Deskripsi & rencana belajar") },
                                minLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Kategori", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                goalCategories.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SwivlyColors.SoftPurple,
                                            selectedLabelColor = SwivlyColors.DeepPurple
                                        )
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = targetProgress,
                                    onValueChange = { targetProgress = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text("Target Angka") },
                                    isError = uiState.fieldErrors.containsKey("target_progress"),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = unit,
                                    onValueChange = { unit = it },
                                    label = { Text("Satuan (hari/modul/%)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (editingGoalId == null) {
                                OutlinedTextField(
                                    value = currentProgress,
                                    onValueChange = { currentProgress = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text("Progress Awal") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            OutlinedTextField(
                                value = targetDate,
                                onValueChange = { targetDate = it },
                                label = { Text("Target Tanggal Selesai (YYYY-MM-DD, opsional)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Prioritas", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                goalPriorities.forEach { (key, label) ->
                                    FilterChip(
                                        selected = priority == key,
                                        onClick = { priority = key },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Text("Visibilitas", style = MaterialTheme.typography.titleSmall)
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

                            if (!uiState.uploadedCoverUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = uiState.uploadedCoverUrl,
                                    contentDescription = "Cover Goal",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !uiState.isUploadingCover,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (uiState.isUploadingCover) "Mengunggah cover..." else "Pilih Cover Opsional")
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSave(
                                editingGoalId,
                                title,
                                description,
                                category,
                                targetDate,
                                priority,
                                targetProgress,
                                currentProgress,
                                unit,
                                visibility,
                                groupId
                            )
                        },
                        enabled = !uiState.isSaving && !uiState.isUploadingCover,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_goal_button")
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                        } else {
                            Text(if (editingGoalId == null) "Buat Target Belajar" else "Simpan Perubahan")
                        }
                    }
                }
            }
        }
    }
}
