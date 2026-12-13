package com.ma.tehro.common.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ma.tehro.common.isIosUi
import com.ma.tehro.common.ui.ios.iosPressable

@Composable
fun FloatingToolbarContainer(
    modifier: Modifier,
    containerColor: Color,
    contentColor: Color,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    content: @Composable RowScope.() -> Unit,
    fab: @Composable (() -> Unit)?,
) {
    if (isIosUi) {
        // The Material floating toolbar is already the right shape for iOS 26's
        // floating tab bar; only the material changes: a translucent capsule with
        // a specular rim instead of a tonal Material surface.
        val glassTint = MaterialTheme.colorScheme.onBackground
        val glassModifier = modifier
            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
            .offset(y = -FloatingToolbarDefaults.ScreenOffset)
            .drawBehind {
                val stroke = 1.2.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.4f),
                            Color.White.copy(alpha = 0.06f),
                        )
                    ),
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius((size.height - stroke) / 2f),
                    style = Stroke(width = stroke),
                )
            }
        val glassColors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = glassTint.copy(alpha = 0.14f),
            toolbarContentColor = glassTint,
        )

        // The expressive toolbar has two overloads; the one with a FAB does not
        // accept a nullable slot, so only pass it when the screen provides one.
        if (fab != null) {
            HorizontalFloatingToolbar(
                expanded = true,
                floatingActionButton = fab,
                modifier = glassModifier,
                colors = glassColors,
                expandedShadowElevation = 18.dp,
                content = content,
                scrollBehavior = scrollBehavior,
            )
        } else {
            HorizontalFloatingToolbar(
                expanded = true,
                modifier = glassModifier,
                colors = glassColors,
                expandedShadowElevation = 18.dp,
                content = content,
                scrollBehavior = scrollBehavior,
            )
        }
        return
    }

    if (fab != null) {
        HorizontalFloatingToolbar(
            expanded = true,
            floatingActionButton = {
                FloatingToolbarDefaults.VibrantFloatingActionButton(
                    onClick = {},
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    fab.invoke()
                }
            },
            modifier = modifier
                .padding(
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
                .offset(y = -FloatingToolbarDefaults.ScreenOffset),
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(
                toolbarContainerColor = containerColor,
                toolbarContentColor = contentColor
            ),
            expandedShadowElevation = 0.dp,
            content = content,
            scrollBehavior = scrollBehavior
        )
    } else {
        HorizontalFloatingToolbar(
            expanded = true,
            modifier = modifier
                .padding(
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
                .offset(y = -FloatingToolbarDefaults.ScreenOffset),
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = containerColor,
                toolbarContentColor = contentColor
            ),
            expandedShadowElevation = 4.dp,
            content = content,
            scrollBehavior = scrollBehavior
        )
    }
}

@Composable
fun ToolbarIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
) {
    if (isIosUi) {
        Box(
            modifier = modifier
                .width(64.dp)
                .height(54.dp)
                .iosPressable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tint,
                    maxLines = 1,
                )
            }
        }
        return
    }

    IconButton(
        modifier = modifier.width(54.dp).height(56.dp),
        onClick = onClick
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}
