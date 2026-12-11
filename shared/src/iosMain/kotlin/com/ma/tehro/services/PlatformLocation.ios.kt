@file:OptIn(ExperimentalForeignApi::class)

package com.ma.tehro.services

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocation
import platform.Foundation.timeIntervalSince1970

actual class PlatformLocation(
    location: CLLocation
) {
    actual val latitude: Double
    actual val longitude: Double
    actual val accuracy: Float?
    actual val time: Long?

    init {
        latitude = location.coordinate.useContents { latitude }
        longitude = location.coordinate.useContents { longitude }
        accuracy = location.horizontalAccuracy.takeIf { it > 0.0 }?.toFloat()
        time = (location.timestamp.timeIntervalSince1970 * 1000.0).toLong()
    }
}

fun CLLocation.toPlatformLocation(): PlatformLocation = PlatformLocation(this)
