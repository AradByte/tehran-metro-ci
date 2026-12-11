@file:OptIn(ExperimentalForeignApi::class)

package com.ma.tehro.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.Foundation.NSURL
import platform.UIKit.UIAlertAction
import platform.UIKit.UIAlertActionStyleCancel
import platform.UIKit.UIAlertActionStyleDefault
import platform.UIKit.UIAlertController
import platform.UIKit.UIAlertControllerStyleAlert
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIViewController
import platform.darwin.NSObject

actual class LocationPermissionHandler(
    private val viewController: UIViewController
) {
    private val manager = CLLocationManager()
    private val delegate = PermissionDelegate { status -> onAuthorizationChanged(status) }
    private var pendingSuccessCallback: (() -> Unit)? = null

    init {
        manager.delegate = delegate
    }

    actual fun checkLocationPermission(onSuccess: () -> Unit) {
        if (!CLLocationManager.locationServicesEnabled()) {
            showLocationServicesDialog()
            return
        }

        when (manager.authorizationStatus) {
            kCLAuthorizationStatusAuthorizedWhenInUse,
            kCLAuthorizationStatusAuthorizedAlways -> onSuccess()

            kCLAuthorizationStatusNotDetermined -> {
                pendingSuccessCallback = onSuccess
                manager.requestWhenInUseAuthorization()
            }

            else -> showSettingsDialog()
        }
    }

    private fun onAuthorizationChanged(status: CLAuthorizationStatus) {
        if (status == kCLAuthorizationStatusNotDetermined) return
        val callback = pendingSuccessCallback ?: return
        pendingSuccessCallback = null

        if (status == kCLAuthorizationStatusAuthorizedWhenInUse ||
            status == kCLAuthorizationStatusAuthorizedAlways
        ) {
            if (CLLocationManager.locationServicesEnabled()) {
                callback()
            } else {
                showLocationServicesDialog()
            }
        } else {
            showSettingsDialog()
        }
    }

    private fun showSettingsDialog() {
        val alert = UIAlertController.alertControllerWithTitle(
            "نیاز به دسترسی موقعیت مکانی",
            "برای استفاده از این ویژگی، لطفا در تنظیمات برنامه، دسترسی موقعیت مکانی را فعال کنید.",
            UIAlertControllerStyleAlert
        )
        alert.addAction(
            UIAlertAction.actionWithTitle("تنظیمات", UIAlertActionStyleDefault) {
                openAppSettings()
            }
        )
        alert.addAction(
            UIAlertAction.actionWithTitle("انصراف", UIAlertActionStyleCancel, null)
        )
        present(alert)
    }

    private fun showLocationServicesDialog() {
        val alert = UIAlertController.alertControllerWithTitle(
            "فعال‌سازی موقعیت مکانی",
            "برای یافتن نزدیک‌ترین ایستگاه، لطفا در تنظیمات، سرویس موقعیت مکانی را فعال کنید.",
            UIAlertControllerStyleAlert
        )
        alert.addAction(
            UIAlertAction.actionWithTitle("تنظیمات", UIAlertActionStyleDefault) {
                openAppSettings()
            }
        )
        alert.addAction(
            UIAlertAction.actionWithTitle("لغو", UIAlertActionStyleCancel, null)
        )
        present(alert)
    }

    private fun present(alert: UIAlertController) {
        val presenter = viewController.presentedViewController ?: viewController
        presenter.presentViewController(alert, animated = true, completion = null)
    }

    private fun openAppSettings() {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
        UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any>(), null)
    }
}

private class PermissionDelegate(
    private val onAuthorizationChanged: (CLAuthorizationStatus) -> Unit
) : NSObject(), CLLocationManagerDelegateProtocol {

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        onAuthorizationChanged(manager.authorizationStatus)
    }
}

@Composable
actual fun rememberLocationPermissionHandler(): LocationPermissionHandler {
    val viewController = LocalUIViewController.current
    return remember(viewController) { LocationPermissionHandler(viewController) }
}
