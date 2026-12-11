package com.silokusuma.swivly.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SwivlyLightColorScheme = lightColorScheme(
    primary = SwivlyColors.PrimaryPurple,
    onPrimary = SwivlyColors.Surface,
    primaryContainer = SwivlyColors.SoftPurple,
    onPrimaryContainer = SwivlyColors.DeepPurple,
    secondary = SwivlyColors.DeepPurple,
    onSecondary = SwivlyColors.Surface,
    secondaryContainer = SwivlyColors.SoftPurple,
    onSecondaryContainer = SwivlyColors.PrimaryText,
    tertiary = SwivlyColors.SuccessEmerald,
    onTertiary = SwivlyColors.Surface,
    background = SwivlyColors.Background,
    onBackground = SwivlyColors.PrimaryText,
    surface = SwivlyColors.Surface,
    onSurface = SwivlyColors.PrimaryText,
    surfaceVariant = SwivlyColors.SoftPurple,
    onSurfaceVariant = SwivlyColors.SecondaryText,
    outline = SwivlyColors.DividerSubtle,
    outlineVariant = SwivlyColors.GlassStrokePurple,
    error = SwivlyColors.ErrorRose,
    onError = SwivlyColors.Surface,
    errorContainer = SwivlyColors.ErrorSoft,
    onErrorContainer = SwivlyColors.ErrorRose
)

val SwivlyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SwivlyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SwivlyLightColorScheme,
        typography = SwivlyTypography,
        shapes = SwivlyShapes,
        content = content
    )
}
