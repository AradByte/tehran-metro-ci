package com.ma.tehro.common.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ma.tehro.common.isIosUi
import com.ma.tehro.common.ui.ios.IosContinuousCornerShape
import com.ma.tehro.common.ui.ios.IosGlass
import com.ma.tehro.common.ui.ios.iosPressable

@Composable
fun TehroSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
) {
    if (isIosUi) {
        // A floating glass toast, the iOS counterpart of Material's snackbar.
        IosGlass(
            modifier = modifier
                .padding(start = 16.dp, end = 16.dp, bottom = 112.dp)
                .wrapContentSize(),
            shape = IosContinuousCornerShape(22.dp),
            fillAlpha = 0.16f,
            strokeAlpha = 0.32f,
            elevation = 14.dp,
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = data.visuals.message,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                data.visuals.actionLabel?.let { actionLabel ->
                    Text(
                        text = actionLabel,
                        modifier = Modifier
                            .iosPressable(onClick = { data.performAction() })
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        return
    }

    Surface(
        modifier = modifier
            .padding(start = 16.dp, end = 16.dp, bottom = 112.dp)
            .wrapContentSize(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(32.dp),
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp)
                .wrapContentSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = data.visuals.message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSecondaryContainer),
            )
            data.visuals.actionLabel?.let { actionLabel ->
                TextButton(
                    onClick = { data.performAction() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
