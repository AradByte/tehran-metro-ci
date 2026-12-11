@file:OptIn(ExperimentalForeignApi::class)

package com.ma.tehro.services

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLDistanceFilterNone
import platform.CoreLocation.kCLLocationAccuracyBest
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSince1970
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val LOCATION_TIMEOUT = 10_000L
private const val MAX_LOCATION_AGE = 30_000L

class IOSLocationClient : LocationClient {

    private val manager = CLLocationManager()
    private val delegate = LocationDelegate()

    init {
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyBest
        manager.distanceFilter = kCLDistanceFilterNone
    }

    override suspend fun getCurrentLocation(): PlatformLocation {
        if (!CLLocationManager.locationServicesEnabled()) {
            throw Exception("هیچ ارائه‌دهنده موقعیتی در دسترس نیست")
        }
        if (!manager.authorizationStatus.isAuthorized()) {
            throw Exception("دسترسی به موقعیت مکانی فعال نیست")
        }

        val cached = manager.location
        if (cached != null && isFresh(cached)) {
            return cached.toPlatformLocation()
        }

        val location = withTimeoutOrNull(LOCATION_TIMEOUT) { awaitLocation() }
        if (location != null) {
            return location.toPlatformLocation()
        }

        val fallback = manager.location
        if (fallback != null) {
            return fallback.toPlatformLocation()
        }

        throw Exception("دریافت موقعیت با تاخیر مواجه شد")
    }

    private suspend fun awaitLocation(): CLLocation = suspendCancellableCoroutine { continuation ->
        delegate.onLocation = { location ->
            if (continuation.isActive) {
                manager.stopUpdatingLocation()
                delegate.onLocation = null
                delegate.onError = null
                continuation.resume(location)
            }
        }
        delegate.onError = { error ->
            if (continuation.isActive) {
                manager.stopUpdatingLocation()
                delegate.onLocation = null
                delegate.onError = null
                continuation.resumeWithException(Exception(error.localizedDescription))
            }
        }
        continuation.invokeOnCancellation {
            manager.stopUpdatingLocation()
            delegate.onLocation = null
            delegate.onError = null
        }
        manager.startUpdatingLocation()
    }

    override suspend fun observeLocationUpdates(interval: Long): Flow<PlatformLocation> = callbackFlow {
        if (!CLLocationManager.locationServicesEnabled()) {
            close(Exception("هیچ ارائه‌دهنده موقعیتی در دسترس نیست"))
            return@callbackFlow
        }
        if (!manager.authorizationStatus.isAuthorized()) {
            close(Exception("دسترسی به موقعیت مکانی فعال نیست"))
            return@callbackFlow
        }

        var lastEmittedAt = 0L
        delegate.onLocation = { location ->
            val locationTime = (location.timestamp.timeIntervalSince1970 * 1000.0).toLong()
            if (lastEmittedAt == 0L || locationTime - lastEmittedAt >= interval) {
                lastEmittedAt = locationTime
                trySend(location.toPlatformLocation())
            }
        }
        delegate.onError = { error ->
            close(Exception(error.localizedDescription))
        }
        manager.startUpdatingLocation()

        awaitClose {
            manager.stopUpdatingLocation()
            delegate.onLocation = null
            delegate.onError = null
        }
    }

    private fun isFresh(location: CLLocation): Boolean {
        val age = currentTimeMillis() - (location.timestamp.timeIntervalSince1970 * 1000.0).toLong()
        return age < MAX_LOCATION_AGE
    }
}

private fun currentTimeMillis(): Long {
    return (NSDate().timeIntervalSince1970 * 1000.0).toLong()
}

private fun CLAuthorizationStatus.isAuthorized(): Boolean =
    this == kCLAuthorizationStatusAuthorizedWhenInUse || this == kCLAuthorizationStatusAuthorizedAlways

private class LocationDelegate : NSObject(), CLLocationManagerDelegateProtocol {

    var onLocation: ((CLLocation) -> Unit)? = null
    var onError: ((NSError) -> Unit)? = null

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        val location = didUpdateLocations.lastOrNull() as? CLLocation ?: return
        onLocation?.invoke(location)
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        onError?.invoke(didFailWithError)
    }
}
