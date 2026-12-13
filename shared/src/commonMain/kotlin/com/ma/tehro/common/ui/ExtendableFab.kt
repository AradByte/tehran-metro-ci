package com.ma.tehro.common.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ma.tehro.common.isIosUi
import com.ma.tehro.common.ui.ios.TehroPillButton
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource


@Composable
fun ExtendableFab(
    lazyListState: LazyListState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    disabledContainerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    iconRes: DrawableResource,
    faText: String,
    enText: String,
    onClick: () -> Unit,
    textColor: Color
) {
    var isExtended by remember { mutableStateOf(true) }

    LaunchedEffect(lazyListState) {
        snapshotFlow { lazyListState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { isScrolling -> isExtended = !isScrolling }
    }

    if (isIosUi) {
        // iOS 26 collapses floating glass buttons while the content scrolls, which is
        // the same behaviour as the Material extended FAB but with the glass material.
        TehroPillButton(
            onClick = { if (enabled) onClick() },
            modifier = modifier,
            tint = if (enabled) containerColor else disabledContainerColor,
            contentColor = textColor,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(20.dp),
            )
            AnimatedVisibility(
                visible = isExtended,
                enter = fadeIn(tween(160)) + expandHorizontally(tween(200)),
                exit = fadeOut(tween(120)) + shrinkHorizontally(tween(160)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(8.dp))
                    BilingualText(
                        fa = faText,
                        en = enText,
                        style = MaterialTheme.typography.labelMedium,
                        maxLine = 2,
                        enSize = 8.sp,
                        spaceBetween = (-2).dp,
                        textAlign = TextAlign.Center,
                        textColor = textColor,
                    )
                }
            }
        }
        return
    }

    ExtendedFloatingActionButton(
        modifier = modifier,
        onClick = { if (enabled) onClick() },
        containerColor = if (enabled) containerColor else disabledContainerColor,
        expanded = isExtended,
        icon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary
            )
        },
        text = {
            if (isExtended) {
                BilingualText(
                    fa = faText,
                    en = enText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLine = 2,
                    textAlign = TextAlign.Center,
                    textColor = textColor
                )
            }
        }
    )
}
