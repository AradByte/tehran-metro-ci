package com.ma.tehro.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/**
 * Android declares `android:supportsRtl="false"`, so the root layout direction is always
 * LTR and Farsi-only sections opt into RTL themselves. Mirror that on iOS instead of
 * letting UIKit flip the whole app when the device language is Persian.
 */
fun MainViewController(): UIViewController = ComposeUIViewController {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        TehroApp()
    }
}
