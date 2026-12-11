package com.silokusuma.swivly.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.silokusuma.swivly.ui.theme.SwivlyColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.compose.runtime.collectAsState

enum class SwivlyToastType {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

data class SwivlyToastMessage(
    val id: Long = System.nanoTime(),
    val message: String,
    val type: SwivlyToastType = SwivlyToastType.INFO
)

object SwivlyToastManager {
    private val _currentToast = MutableStateFlow<SwivlyToastMessage?>(null)
    val currentToast: StateFlow<SwivlyToastMessage?> = _currentToast.asStateFlow()

    fun show(message: String, type: SwivlyToastType = SwivlyToastType.INFO) {
        if (message.isBlank()) return
        _currentToast.value = SwivlyToastMessage(message = message, type = type)
    }

    fun showError(message: String) = show(message, SwivlyToastType.ERROR)
    fun showSuccess(message: String) = show(message, SwivlyToastType.SUCCESS)
    fun showWarning(message: String) = show(message, SwivlyToastType.WARNING)

    fun dismiss(id: Long? = null) {
        val current = _currentToast.value ?: return
        if (id == null || current.id == id) {
            _currentToast.value = null
        }
    }
}

data class SwivlyUiPatchConfig(
    val toastBorderEnabled: Boolean = false,
    val toastShadowElevationDp: Int = 16,
    val toastCornerRadiusDp: Int = 50
)

object SwivlyUiConfig {
    private val _config = MutableStateFlow(SwivlyUiPatchConfig())
    val config: StateFlow<SwivlyUiPatchConfig> = _config.asStateFlow()

    fun apply(
        toastBorderEnabled: Boolean = false,
        toastShadowElevationDp: Int = 16,
        toastCornerRadiusDp: Int = 50
    ) {
        _config.value = SwivlyUiPatchConfig(
            toastBorderEnabled = toastBorderEnabled,
            toastShadowElevationDp = toastShadowElevationDp.coerceIn(0, 32),
            toastCornerRadiusDp = toastCornerRadiusDp.coerceIn(8, 50)
        )
    }
}

@Composable
fun SwivlyToastHost(modifier: Modifier = Modifier) {
    val activeToast by SwivlyToastManager.currentToast.collectAsState()
    val uiConfig by SwivlyUiConfig.config.collectAsState()

    LaunchedEffect(activeToast?.id) {
        val id = activeToast?.id ?: return@LaunchedEffect
        delay(3200)
        SwivlyToastManager.dismiss(id)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = activeToast != null,
            enter = slideInVertically(spring(dampingRatio = 0.72f, stiffness = 420f)) { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            activeToast?.let { toast ->
                val (icon, tint, pillBg) = when (toast.type) {
                    SwivlyToastType.SUCCESS -> Triple(Icons.Rounded.CheckCircle, SwivlyColors.SuccessEmerald, SwivlyColors.SuccessSoft)
                    SwivlyToastType.WARNING -> Triple(Icons.Rounded.WarningAmber, SwivlyColors.WarningAmber, SwivlyColors.WarningSoft)
                    SwivlyToastType.ERROR -> Triple(Icons.Rounded.ErrorOutline, SwivlyColors.ErrorRose, SwivlyColors.ErrorSoft)
                    SwivlyToastType.INFO -> Triple(Icons.Rounded.Info, SwivlyColors.PrimaryPurple, SwivlyColors.SoftPurple)
                }

                Surface(
                    shape = RoundedCornerShape(uiConfig.toastCornerRadiusDp),
                    color = SwivlyColors.Surface.copy(alpha = 0.96f),
                    border = if (uiConfig.toastBorderEnabled) BorderStroke(1.dp, tint.copy(alpha = 0.35f)) else null,
                    shadowElevation = uiConfig.toastShadowElevationDp.dp,
                    modifier = Modifier
                        .clickable { SwivlyToastManager.dismiss(toast.id) }
                        .testTag("swivly_toast_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(pillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = toast.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = SwivlyColors.PrimaryText,
                            fontWeight = FontWeight.Medium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "swivly_shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )
    return Brush.linearGradient(
        colors = listOf(
            SwivlyColors.SoftPurple.copy(alpha = 0.55f),
            Color.White.copy(alpha = 0.95f),
            SwivlyColors.SoftPurple.copy(alpha = 0.55f)
        ),
        start = Offset(translateAnim - 300f, 0f),
        end = Offset(translateAnim, 300f)
    )
}

@Composable
fun SwivlySkeletonCard(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerBrush()
    CleanSurfacePanel(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(shimmer)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .width(130.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmer)
                    )
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmer)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(shimmer)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(shimmer)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(shimmer)
            )
        }
    }
}

@Composable
fun AmbientSwivlyBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SwivlyColors.Background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SwivlyColors.PrimaryPurple.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.88f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SwivlyColors.SoftPurple.copy(alpha = 0.85f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.10f, size.height * 0.42f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.10f, size.height * 0.42f)
                )
            },
        content = content
    )
}

@Composable
fun LiquidGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    alpha: Float = 0.84f,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = SwivlyColors.PrimaryPurple.copy(alpha = 0.12f),
                spotColor = SwivlyColors.PrimaryPurple.copy(alpha = 0.12f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (alpha + 0.08f).coerceAtMost(0.96f)),
                        Color.White.copy(alpha = alpha)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SwivlyColors.GlassStrokeLight,
                        SwivlyColors.GlassStrokePurple
                    )
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun CleanSurfacePanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = shape,
        color = SwivlyColors.Surface,
        border = BorderStroke(1.dp, SwivlyColors.DividerSubtle),
        shadowElevation = 2.dp
    ) {
        content()
    }
}

@Composable
fun SwivlyTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Surface(
                shape = CircleShape,
                color = SwivlyColors.GlassWhite,
                border = BorderStroke(1.dp, SwivlyColors.DividerSubtle)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("top_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = SwivlyColors.PrimaryText
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = SwivlyColors.PrimaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SwivlyColors.SecondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

@Composable
fun SwivlyAvatar(
    name: String,
    avatarUrl: String?,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "S" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(SwivlyColors.SoftPurple)
            .border(1.5.dp, SwivlyColors.PrimaryPurple.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            color = SwivlyColors.DeepPurple,
            fontWeight = FontWeight.Bold
        )
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = stringResource(R.string.cd_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun CategoryBadge(
    label: String,
    containerColor: Color = SwivlyColors.SoftPurple,
    contentColor: Color = SwivlyColors.DeepPurple
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SwivlyLoadingState(
    message: String = "Memuat data belajar...",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(3) {
            SwivlySkeletonCard()
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            CircularProgressIndicator(
                color = SwivlyColors.PrimaryPurple,
                trackColor = SwivlyColors.SoftPurple,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = SwivlyColors.SecondaryText
            )
        }
    }
}

@Composable
fun SwivlyEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.Inbox,
    illustrationResId: Int? = R.drawable.ill_swivly_empty_state,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (illustrationResId != null) {
            Image(
                painter = painterResource(id = illustrationResId),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(164.dp)
                    .testTag("empty_state_illustration")
            )
        } else {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SwivlyColors.SoftPurple),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SwivlyColors.PrimaryPurple,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = SwivlyColors.PrimaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SwivlyColors.SecondaryText,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun SwivlyErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    illustrationResId: Int? = R.drawable.ill_swivly_error_state
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (illustrationResId != null) {
            Image(
                painter = painterResource(id = illustrationResId),
                contentDescription = message,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(164.dp)
                    .testTag("error_state_illustration")
            )
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SwivlyColors.ErrorSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = SwivlyColors.ErrorRose,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = SwivlyColors.PrimaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = SwivlyColors.PrimaryPurple),
            modifier = Modifier.testTag("retry_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_retry))
        }
    }
}
