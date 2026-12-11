package com.silokusuma.swivly.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.silokusuma.swivly.ui.navigation.SwivlyRoutes
import com.silokusuma.swivly.ui.theme.SwivlyColors
import kotlin.math.abs
import kotlin.math.roundToInt

data class SwivlyNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isCreate: Boolean = false
)

val SwivlyBottomTabs = listOf(
    SwivlyNavTab(
        route = SwivlyRoutes.HOME,
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    SwivlyNavTab(
        route = SwivlyRoutes.EXPLORE,
        label = "Explore",
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore
    ),
    SwivlyNavTab(
        route = SwivlyRoutes.CREATE_MENU,
        label = "Create",
        selectedIcon = Icons.Rounded.Add,
        unselectedIcon = Icons.Rounded.Add,
        isCreate = true
    ),
    SwivlyNavTab(
        route = SwivlyRoutes.GROUPS,
        label = "Groups",
        selectedIcon = Icons.Rounded.Groups,
        unselectedIcon = Icons.Outlined.Groups
    ),
    SwivlyNavTab(
        route = SwivlyRoutes.PROFILE,
        label = "Profile",
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person
    )
)

@Composable
fun FloatingJellyNavBar(
    currentRoute: String?,
    onTabSelected: (SwivlyNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = SwivlyBottomTabs.indexOfFirst { it.route == currentRoute }
        .let { if (it >= 0) it else 0 }

    // Continuous spring animatable — never resets on rapid tab switches
    val indicatorPos = remember { Animatable(selectedIndex.toFloat()) }

    LaunchedEffect(selectedIndex) {
        indicatorPos.animateTo(
            targetValue = selectedIndex.toFloat(),
            animationSpec = spring(
                dampingRatio = 0.62f,
                stiffness = 380f
            )
        )
    }

    val capsuleShape = RoundedCornerShape(36.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = capsuleShape,
                    ambientColor = SwivlyColors.PrimaryPurple.copy(alpha = 0.25f),
                    spotColor = SwivlyColors.PrimaryPurple.copy(alpha = 0.22f)
                )
                .clip(capsuleShape)
        ) {
            // Translucent frosted glass backdrop layer (Android 12+ RenderEffect blur)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.graphicsLayer {
                                renderEffect = RenderEffect
                                    .createBlurEffect(24f, 24f, Shader.TileMode.CLAMP)
                                    .asComposeRenderEffect()
                            }
                        } else {
                            Modifier
                        }
                    )
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.88f),
                                Color(0xFFF6F3FF).copy(alpha = 0.82f)
                            )
                        )
                    )
            )

            // Crisp specular liquid-glass border & inner reflection
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f),
                                SwivlyColors.PrimaryPurple.copy(alpha = 0.16f)
                            )
                        ),
                        shape = capsuleShape
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val tabWidth = maxWidth / SwivlyBottomTabs.size
                    val currentPos = indicatorPos.value
                    val distance = abs(selectedIndex - currentPos)
                    val velocityStretch = (abs(indicatorPos.velocity) * 0.045f + distance * 0.24f)
                        .coerceIn(0f, 0.42f)

                    // Elastic jelly indicator pill gliding behind active non-Create tabs (or softly framing Create)
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (currentPos * tabWidth.toPx()).roundToInt(),
                                    y = 0
                                )
                            }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                            .graphicsLayer {
                                scaleX = 1f + velocityStretch
                                scaleY = 1f - (velocityStretch * 0.32f)
                            }
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        SwivlyColors.PrimaryPurple.copy(alpha = 0.17f),
                                        SwivlyColors.SoftPurple.copy(alpha = 0.95f)
                                    )
                                )
                            )
                            .border(
                                width = 0.8.dp,
                                color = SwivlyColors.PrimaryPurple.copy(alpha = 0.24f),
                                shape = RoundedCornerShape(28.dp)
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SwivlyBottomTabs.forEachIndexed { index, tab ->
                            val isSelected = index == selectedIndex
                            val interactionSource = remember { MutableInteractionSource() }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = { onTabSelected(tab) }
                                    )
                                    .testTag("nav_tab_${tab.label.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (tab.isCreate) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .shadow(
                                                elevation = 6.dp,
                                                shape = CircleShape,
                                                spotColor = SwivlyColors.PrimaryPurple.copy(alpha = 0.45f)
                                            )
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        SwivlyColors.PrimaryPurple,
                                                        SwivlyColors.DeepPurple
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.selectedIcon,
                                            contentDescription = tab.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            tint = if (isSelected) SwivlyColors.PrimaryPurple else SwivlyColors.SecondaryText,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer {
                                                    val pop = if (isSelected) 1.08f else 1f
                                                    scaleX = pop
                                                    scaleY = pop
                                                }
                                        )
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (isSelected) SwivlyColors.DeepPurple else SwivlyColors.SecondaryText,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
