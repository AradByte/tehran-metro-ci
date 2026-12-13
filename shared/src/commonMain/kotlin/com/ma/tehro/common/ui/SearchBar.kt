package com.ma.tehro.common.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ma.tehro.common.isFarsi
import com.ma.tehro.common.isIosUi
import com.ma.tehro.common.ui.ios.iosPressable
import kotlinx.coroutines.launch

@Composable
fun TehroSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String,
    color : Color = MaterialTheme.colorScheme.secondary
) {
    val isRtl = remember(value) { isFarsi(value) }
    val customTextSelectionColors = TextSelectionColors(
        handleColor = MaterialTheme.colorScheme.onSecondary,
        backgroundColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.4f)
    )

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalTextSelectionColors provides customTextSelectionColors
    ) {
        if (isIosUi) {
            // Keep the chrome in RTL regardless of the query; otherwise the magnifier
            // and clear button swap sides the moment a Persian letter is typed.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                IosSearchField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = modifier,
                    placeholder = placeholder,
                    isRtl = isRtl,
                    focusRequester = focusRequester,
                    onSearch = { keyboardController?.hide() },
                    onClear = {
                        onValueChange("")
                        coroutineScope.launch {
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        }
                    },
                )
            }
            return@CompositionLocalProvider
        }

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    modifier = Modifier
                        .size(24.dp)
                )
            },
            trailingIcon = {
                AnimatedVisibility(
                    visible = value.isNotBlank(),
                    enter = fadeIn(
                        animationSpec = tween(
                            200
                        )
                    ),
                    exit = fadeOut(
                        animationSpec = tween(
                            200
                        )
                    )
                ) {
                    IconButton(
                        onClick = {
                            onValueChange("")
                            coroutineScope.launch {
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            }
                        },
                        modifier = Modifier.padding(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear"
                        )
                    }
                }
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSecondary,
                textDirection = TextDirection.Content,
                textAlign = if (isRtl) TextAlign.Right else TextAlign.Start,
            ),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = color,
                focusedContainerColor = color,
                focusedBorderColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = .75f),
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                cursorColor = MaterialTheme.colorScheme.onSecondary,
            ),
            shape = MaterialTheme.shapes.extraLarge,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textAlign = if (isRtl) TextAlign.Right else TextAlign.Start,
                        textDirection = TextDirection.Content,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions.Default.copy(
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboardController?.hide()
                }
            )
        )
    }
}

/**
 * iOS search field: a low-contrast capsule with the magnifier inline and no outline
 * or floating label, matching `UISearchTextField` rather than Material's outlined
 * text field.
 */
@Composable
private fun IosSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: String,
    isRtl: Boolean,
    focusRequester: FocusRequester,
    onSearch: () -> Unit,
    onClear: () -> Unit,
) {
    val contentColor = MaterialTheme.colorScheme.onBackground

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(38.dp)
            .clip(CircleShape)
            .background(contentColor.copy(alpha = 0.09f))
            .border(
                width = 0.5.dp,
                color = contentColor.copy(alpha = 0.12f),
                shape = CircleShape,
            )
            .padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = contentColor.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp),
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .focusRequester(focusRequester),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = contentColor,
                fontSize = 16.sp,
                textDirection = TextDirection.Content,
                textAlign = if (isRtl) TextAlign.Right else TextAlign.Start,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp),
                            color = contentColor.copy(alpha = 0.4f),
                            textAlign = if (isRtl) TextAlign.Right else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    innerTextField()
                }
            },
        )

        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .iosPressable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = "Clear",
                    tint = contentColor.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
