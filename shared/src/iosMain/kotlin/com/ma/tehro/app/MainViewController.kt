package com.ma.tehro.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController

/**
 * Launch argument used by the CI smoke test to open the map directly, which also
 * forces the bundled station JSON through Compose resources. It has to be passed
 * explicitly (`-StartOnMap YES`), so a normal launch is unaffected.
 */
private const val START_ON_MAP_KEY = "StartOnMap"

/**
 * Android declares `android:supportsRtl="false"`, so the root layout direction is always
 * LTR and Farsi-only sections opt into RTL themselves. Mirror that on iOS instead of
 * letting UIKit flip the whole app when the device language is Persian.
 */
fun MainViewController(): UIViewController {
    val startOnMap = NSUserDefaults.standardUserDefaults.boolForKey(START_ON_MAP_KEY)

    return ComposeUIViewController {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            TehroApp(startOnMap = startOnMap)
        }
    }
}
