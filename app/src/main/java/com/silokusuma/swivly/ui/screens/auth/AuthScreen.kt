package com.silokusuma.swivly.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.silokusuma.swivly.ui.components.AmbientSwivlyBackdrop
import com.silokusuma.swivly.ui.components.LiquidGlassPanel
import com.silokusuma.swivly.ui.components.SwivlyToastManager
import com.silokusuma.swivly.ui.theme.SwivlyColors
import com.silokusuma.swivly.ui.viewmodel.AuthUiState
import kotlin.math.roundToInt

@Composable
fun AuthScreen(
    uiState: AuthUiState,
    initialSignUp: Boolean = false,
    onLogin: (String, String) -> Unit,
    onRegister: (name: String, username: String, email: String, password: String) -> Unit,
    onNavigateForgotPassword: () -> Unit,
    onClearMessages: () -> Unit
) {
    var isSignUp by remember { mutableStateOf(initialSignUp) }

    // Sign In fields
    var identifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Sign Up fields
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var registerPassword by remember { mutableStateOf("") }
    var registerPasswordVisible by remember { mutableStateOf(false) }

    // Show Toast whenever an error, warning, or info message occurs
    LaunchedEffect(uiState.errorMessage, uiState.alertNonce) {
        val msg = uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            SwivlyToastManager.showError(msg)
        }
    }

    LaunchedEffect(uiState.fieldErrors, uiState.alertNonce) {
        if (uiState.fieldErrors.isNotEmpty() && uiState.errorMessage.isNullOrBlank()) {
            SwivlyToastManager.showWarning(uiState.fieldErrors.values.first())
        }
    }

    LaunchedEffect(uiState.infoMessage, uiState.alertNonce) {
        val info = uiState.infoMessage
        if (!info.isNullOrBlank()) {
            SwivlyToastManager.showSuccess(info)
        }
    }

    AmbientSwivlyBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier.widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.swivly_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (isSignUp) "Bergabung dengan SWIVLY" else "Selamat datang kembali",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SwivlyColors.PrimaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isSignUp) {
                            "Buat akun untuk belajar bersama dan catat progresmu"
                        } else {
                            "Masuk untuk melanjutkan target dan jurnal belajarmu"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SwivlyColors.SecondaryText
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Segmented Pill Switcher (Sign In / Sign Up) inspired by user reference
                    AuthModePillSwitcher(
                        isSignUp = isSignUp,
                        onSelectMode = { signUpSelected ->
                            if (isSignUp != signUpSelected) {
                                isSignUp = signUpSelected
                                onClearMessages()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    LiquidGlassPanel(
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = isSignUp,
                            transitionSpec = {
                                fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                                    fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                            },
                            label = "auth_form_transition"
                        ) { signUpMode ->
                            if (!signUpMode) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = identifier,
                                        onValueChange = { identifier = it },
                                        label = { Text("Email atau Username") },
                                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                        singleLine = true,
                                        isError = uiState.fieldErrors.containsKey("identifier"),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SwivlyColors.PrimaryPurple,
                                            unfocusedBorderColor = SwivlyColors.DividerSubtle
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_identifier_input")
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = loginPassword,
                                        onValueChange = { loginPassword = it },
                                        label = { Text("Password") },
                                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { loginPasswordVisible = !loginPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (loginPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Tampilkan password"
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        isError = uiState.fieldErrors.containsKey("password"),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SwivlyColors.PrimaryPurple,
                                            unfocusedBorderColor = SwivlyColors.DividerSubtle
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("login_password_input")
                                    )

                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                        TextButton(
                                            onClick = onNavigateForgotPassword,
                                            modifier = Modifier.testTag("forgot_password_link")
                                        ) {
                                            Text("Lupa password?", color = SwivlyColors.PrimaryPurple)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Button(
                                        onClick = { onLogin(identifier, loginPassword) },
                                        enabled = !uiState.isLoading,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("login_submit_button")
                                    ) {
                                        if (uiState.isLoading) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Signing In...", style = MaterialTheme.typography.titleMedium)
                                        } else {
                                            Text("Sign In", style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text("Nama Lengkap") },
                                        leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                                        singleLine = true,
                                        isError = uiState.fieldErrors.containsKey("name"),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SwivlyColors.PrimaryPurple,
                                            unfocusedBorderColor = SwivlyColors.DividerSubtle
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("register_name_input")
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = username,
                                        onValueChange = { username = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' } },
                                        label = { Text("Username") },
                                        leadingIcon = { Icon(Icons.Outlined.AlternateEmail, contentDescription = null) },
                                        singleLine = true,
                                        isError = uiState.fieldErrors.containsKey("username"),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SwivlyColors.PrimaryPurple,
                                            unfocusedBorderColor = SwivlyColors.DividerSubtle
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("register_username_input")
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text("Email") },
                                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                        singleLine = true,
                                        isError = uiState.fieldErrors.containsKey("email"),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SwivlyColors.PrimaryPurple,
                                            unfocusedBorderColor = SwivlyColors.DividerSubtle
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("register_email_input")
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = registerPassword,
                                        onValueChange = { registerPassword = it },
                                        label = { Text("Password (min. 8 karakter)") },
                                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { registerPasswordVisible = !registerPasswordVisible }) {
                                                Icon(
                                                    imageVector = if (registerPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = "Tampilkan password"
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        visualTransformation = if (registerPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        isError = uiState.fieldErrors.containsKey("password"),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = SwivlyColors.PrimaryPurple,
                                            unfocusedBorderColor = SwivlyColors.DividerSubtle
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("register_password_input")
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))

                                    Button(
                                        onClick = { onRegister(name, username, email, registerPassword) },
                                        enabled = !uiState.isLoading,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("register_submit_button")
                                    ) {
                                        if (uiState.isLoading) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Signing Up...", style = MaterialTheme.typography.titleMedium)
                                        } else {
                                            Text("Sign Up", style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Spinning loading overlay during Sign In / Sign Up
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("auth_loading_overlay"),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassPanel(shape = RoundedCornerShape(24.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = SwivlyColors.PrimaryPurple,
                                trackColor = SwivlyColors.SoftPurple,
                                strokeWidth = 3.5.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (isSignUp) "Membuat akun..." else "Memverifikasi akun...",
                                style = MaterialTheme.typography.titleSmall,
                                color = SwivlyColors.PrimaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthModePillSwitcher(
    isSignUp: Boolean,
    onSelectMode: (Boolean) -> Unit
) {
    val targetIndex = if (isSignUp) 1f else 0f
    val slidePos = remember { Animatable(targetIndex) }

    LaunchedEffect(isSignUp) {
        slidePos.animateTo(
            targetValue = targetIndex,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(4.dp, CircleShape, spotColor = SwivlyColors.PrimaryPurple.copy(alpha = 0.12f))
            .clip(CircleShape)
            .background(Color(0xFFF3F1F9))
            .border(1.dp, SwivlyColors.DividerSubtle, CircleShape)
            .padding(4.dp)
    ) {
        val halfWidth = maxWidth / 2
        Box(
            modifier = Modifier
                .offset { IntOffset(x = (slidePos.value * halfWidth.toPx()).roundToInt(), y = 0) }
                .width(halfWidth)
                .fillMaxHeight()
                .shadow(4.dp, CircleShape, spotColor = SwivlyColors.PrimaryPurple.copy(alpha = 0.30f))
                .clip(CircleShape)
                .background(SwivlyColors.PrimaryPurple)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectMode(false) }
                    )
                    .testTag("auth_tab_sign_in"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sign In",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!isSignUp) Color.White else SwivlyColors.PrimaryPurple
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectMode(true) }
                    )
                    .testTag("auth_tab_sign_up"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Sign Up",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSignUp) Color.White else SwivlyColors.PrimaryPurple
                )
            }
        }
    }
}
