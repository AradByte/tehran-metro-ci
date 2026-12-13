package com.ma.tehro.common.ui.ios

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ma.tehro.common.isIosUi
import kotlin.math.min

/**
 * Apple ships "continuous" corners: the curve leaves the straight edge gradually
 * instead of switching to a circular arc at a tangent point. A circular corner is
 * one of the clearest tells of a ported Material app, so the iOS chrome uses this
 * shape instead of [androidx.compose.foundation.shape.RoundedCornerShape].
 */
class IosContinuousCornerShape(private val radius: Dp) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val r = with(density) { radius.toPx() }
            .coerceIn(0f, min(size.width, size.height) / 2f)

        if (r <= 0f) return Outline.Rectangle(Rect(Offset.Zero, size))

        // Control points pulled towards the corner (a circle would use 0.5523).
        val k = r * 0.44f
        val path = Path().apply {
            moveTo(r, 0f)
            lineTo(size.width - r, 0f)
            cubicTo(size.width - r + k, 0f, size.width, r - k, size.width, r)
            lineTo(size.width, size.height - r)
            cubicTo(
                size.width, size.height - r + k,
                size.width - r + k, size.height,
                size.width - r, size.height,
            )
            lineTo(r, size.height)
            cubicTo(r - k, size.height, 0f, size.height - r + k, 0f, size.height - r)
            lineTo(0f, r)
            cubicTo(0f, r - k, r - k, 0f, r, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * The shared iOS material. Compose renders through Skia, so a real backdrop blur is
 * out of reach for content that Compose itself paints; this approximates Liquid Glass
 * with a translucent tint, a bright specular rim, and a soft shadow. Surfaces that are
 * genuinely native (MapKit controls, the share sheet, alerts) get the system material.
 */
@Composable
fun IosGlass(
    modifier: Modifier = Modifier,
    shape: Shape = IosContinuousCornerShape(28.dp),
    tint: Color = MaterialTheme.colorScheme.onBackground,
    fillAlpha: Float = 0.12f,
    strokeAlpha: Float = 0.36f,
    elevation: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = Color.Black,
                spotColor = Color.Black,
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tint.copy(alpha = fillAlpha * 1.4f),
                        tint.copy(alpha = fillAlpha * 0.55f),
                    )
                )
            )
            .border(
                width = 0.7.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        tint.copy(alpha = strokeAlpha),
                        tint.copy(alpha = strokeAlpha * 0.12f),
                    )
                ),
                shape = shape,
            ),
        content = content,
    )
}

/**
 * iOS buttons highlight on touch-down and settle back on release instead of emitting
 * a Material ripple. The tiny scale/dim also gives list rows a press state without
 * scaling them, which would expose the background at the edges.
 */
@Composable
fun Modifier.iosPressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "iosPressScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.88f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "iosPressAlpha",
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

@Composable
fun IosHairline(
    modifier: Modifier = Modifier,
    alpha: Float = 0.1f,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = alpha))
    )
}

@Composable
fun IosIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    buttonSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
) {
    Box(
        modifier = modifier
            .size(buttonSize)
            .iosPressable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Circular floating button. iOS 26 renders these with Liquid Glass, so the shared
 * implementation uses the glass material instead of Material's tonal FAB.
 */
@Composable
fun TehroFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable () -> Unit,
) {
    if (!isIosUi) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.size(size),
            containerColor = tint,
            contentColor = contentColor,
            content = content,
        )
        return
    }

    IosGlass(
        modifier = modifier
            .size(size)
            .iosPressable(onClick = onClick),
        shape = CircleShape,
        tint = tint,
        fillAlpha = 0.66f,
        strokeAlpha = 0.58f,
        elevation = 18.dp,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

/**
 * Pill-shaped floating button (the iOS counterpart of [ExtendedFloatingActionButton]).
 */
@Composable
fun TehroPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable RowScope.() -> Unit,
) {
    if (!isIosUi) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            modifier = modifier,
            containerColor = tint,
            contentColor = contentColor,
            content = content,
        )
        return
    }

    IosGlass(
        modifier = modifier.iosPressable(onClick = onClick),
        shape = CircleShape,
        tint = tint,
        fillAlpha = 0.66f,
        strokeAlpha = 0.58f,
        elevation = 18.dp,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}
