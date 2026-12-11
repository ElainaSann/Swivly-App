package com.silokusuma.swivly.ui.screens.auth

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.LiquidGlassPanel
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.components.SwivlyTopBar
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.AuthUiState

@Composable
fun ForgotPasswordScreen(
    uiState: AuthUiState,
    onRequestReset: (String) -> Unit,
    onResetPassword: (token: String, newPassword: String) -> Unit,
    onBackToLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    LaunchedEffect(uiState.resetCompleted) {
        if (uiState.resetCompleted) {
            onBackToLogin()
        }
    }
    LaunchedEffect(uiState.errorMessage, uiState.alertNonce) {
        uiState.errorMessage?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showError(it) }
    }
    LaunchedEffect(uiState.infoMessage, uiState.alertNonce) {
        uiState.infoMessage?.takeIf { it.isNotBlank() }?.let { SwivlyToastManager.showSuccess(it) }
    }
    LaunchedEffect(uiState.fieldErrors, uiState.alertNonce) {
        if (uiState.fieldErrors.isNotEmpty() && uiState.errorMessage.isNullOrBlank()) {
            SwivlyToastManager.showWarning(uiState.fieldErrors.values.first())
        }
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
                title = "Lupa Password",
                subtitle = "Reset kata sandi akun SWIVLY",
                onBack = onBackToLogin
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiquidGlassPanel(
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {

                        Text(
                            text = "1. Minta Token Reset",
                            style = MaterialTheme.typography.titleMedium,
                            color = SwivlyColors.PrimaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Masukkan email akunmu untuk mendapatkan token reset password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SwivlyColors.SecondaryText
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Terdaftar") },
                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                            singleLine = true,
                            isError = uiState.fieldErrors.containsKey("email"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SwivlyColors.PrimaryPurple,
                                unfocusedBorderColor = SwivlyColors.DividerSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_email_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onRequestReset(email) },
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_reset_button")
                        ) {
                            if (uiState.isLoading && !uiState.resetStepActive) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Kirim Permintaan Reset")
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(color = SwivlyColors.DividerSubtle)
                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "2. Masukkan Token & Password Baru",
                            style = MaterialTheme.typography.titleMedium,
                            color = SwivlyColors.PrimaryText
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = token,
                            onValueChange = { token = it.uppercase() },
                            label = { Text("Token Reset (contoh: A1B2C3D4)") },
                            leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                            singleLine = true,
                            isError = uiState.fieldErrors.containsKey("token"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SwivlyColors.PrimaryPurple,
                                unfocusedBorderColor = SwivlyColors.DividerSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_token_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = { Text("Password Baru (min. 8 karakter)") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            isError = uiState.fieldErrors.containsKey("password"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SwivlyColors.PrimaryPurple,
                                unfocusedBorderColor = SwivlyColors.DividerSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reset_password_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { onResetPassword(token, newPassword) },
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("confirm_reset_button")
                        ) {
                            if (uiState.isLoading && uiState.resetStepActive) {
                                CircularProgressIndicator(color = SwivlyColors.PrimaryPurple, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Simpan Password Baru", color = SwivlyColors.PrimaryPurple)
                            }
                        }
                    }
                }
            }
        }
    }
}
