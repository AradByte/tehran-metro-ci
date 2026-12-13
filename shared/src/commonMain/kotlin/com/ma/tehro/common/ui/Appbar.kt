package com.ma.tehro.common.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ma.tehro.common.isIosUi
import com.ma.tehro.common.ui.ios.IosHairline
import com.ma.tehro.common.ui.ios.IosIconButton

@Composable
fun Appbar(
    modifier: Modifier = Modifier,
    fa: String,
    en: String,
    onBackClick: (() -> Unit)? = null,
    backgroundColor: Color = MaterialTheme.colorScheme.secondary,
    startIcon: (@Composable () -> Unit)? = null,
) {
    if (isIosUi) {
        IosAppbar(
            modifier = modifier,
            fa = fa,
            en = en,
            onBackClick = onBackClick,
            backgroundColor = backgroundColor,
            startIcon = startIcon,
        )
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
            .height(56.dp)
            .padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (onBackClick != null) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "بازگشت",
                    tint = Color.White
                )
            }
        } else startIcon?.invoke()

        BilingualText(
            modifier = Modifier.weight(1f),
            fa = fa,
            en = en.uppercase(),
            style = MaterialTheme.typography.bodyMedium,
            maxLine = 2,
            textAlign = TextAlign.End,
        )
    }
}

/**
 * iOS navigation bar: a compact 48dp bar with the title centred, a chevron on the
 * leading edge, and a translucent material with a hairline instead of an opaque
 * Material surface. The status-bar inset keeps the content clear of the Dynamic
 * Island on newer iPhones.
 */
@Composable
private fun IosAppbar(
    modifier: Modifier,
    fa: String,
    en: String,
    onBackClick: (() -> Unit)?,
    backgroundColor: Color,
    startIcon: (@Composable () -> Unit)?,
) {
    val contentColor = MaterialTheme.colorScheme.onBackground
    val titlePadding = when {
        startIcon != null -> 104.dp
        onBackClick != null -> 56.dp
        else -> 16.dp
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        backgroundColor.copy(alpha = 0.98f),
                        backgroundColor.copy(alpha = 0.9f),
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    onBackClick != null -> IosIconButton(
                        icon = Icons.Rounded.KeyboardArrowLeft,
                        contentDescription = "بازگشت",
                        onClick = onBackClick,
                        tint = contentColor,
                        iconSize = 28.dp,
                    )

                    startIcon != null -> startIcon()
                }
            }

            BilingualText(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = titlePadding),
                fa = fa,
                en = en.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.W600,
                ),
                maxLine = 2,
                spaceBetween = (-3).dp,
                enSize = 9.sp,
                enAlpha = .55f,
                textAlign = TextAlign.Center,
                textColor = contentColor,
            )
        }

        IosHairline(alpha = 0.1f)
    }
}
