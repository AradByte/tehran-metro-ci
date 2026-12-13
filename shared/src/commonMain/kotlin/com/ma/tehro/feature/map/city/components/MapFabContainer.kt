package com.ma.tehro.feature.map.city.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ma.tehro.common.ui.ios.TehroFab
import com.ma.tehro.common.ui.ios.TehroPillButton

@Composable
fun MapFabContainer(
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean,
    isLocating: Boolean,
    onConfirmLocation: (() -> Unit)? = null,
    onFindCurrentLocationClick: () -> Unit,
) {
    if (isSelectionMode && onConfirmLocation != null) {
        Row(
            modifier = modifier.padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TehroPillButton(
                onClick = onConfirmLocation,
                tint = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Rounded.NearMe,
                    contentDescription = null,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "یافتن ایستگاه‌های نزدیک",
                    color = LocalContentColor.current,
                )
            }

            TehroFab(
                onClick = { if (!isLocating) onFindCurrentLocationClick() },
                tint = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "یافتن موقعیت فعلی",
                    tint = LocalContentColor.current,
                )
                if (isLocating) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(1.dp)
                            .size(17.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 3.dp
                    )
                }
            }
        }
    } else {
        TehroFab(
            onClick = { if (!isLocating) onFindCurrentLocationClick() },
            modifier = modifier,
            tint = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = "یافتن موقعیت فعلی",
                tint = LocalContentColor.current,
            )
            if (isLocating) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(1.dp)
                        .size(17.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 3.dp
                )
            }
        }
    }
}
