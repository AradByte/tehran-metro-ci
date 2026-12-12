@file:OptIn(ExperimentalForeignApi::class)

package com.ma.tehro.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

actual class ShareManager(
    private val viewController: UIViewController
) {
    actual fun shareText(text: String, title: String?) {
        val activityViewController = UIActivityViewController(
            activityItems = listOf(text),
            applicationActivities = null
        )

        viewController.view?.let { view ->
            activityViewController.popoverPresentationController?.let { popover ->
                popover.sourceView = view
                popover.sourceRect = view.bounds.useContents {
                    CGRectMake(
                        x = origin.x + size.width / 2.0,
                        y = origin.y + size.height / 2.0,
                        width = 0.0,
                        height = 0.0
                    )
                }
                popover.permittedArrowDirections = 0uL
            }
        }

        viewController.presentViewController(activityViewController, animated = true, completion = null)
    }
}

@Composable
actual fun rememberShareManager(): ShareManager {
    val viewController = LocalUIViewController.current
    return remember(viewController) { ShareManager(viewController) }
}
