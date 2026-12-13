@file:OptIn(
    ExperimentalForeignApi::class,
    ExperimentalComposeUiApi::class
)

package com.ma.tehro.feature.map.city

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.ma.tehro.common.toFarsiNumber
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreLocation.CLLocationCoordinate2DMake
import platform.MapKit.MKAnnotationProtocol
import platform.MapKit.MKAnnotationView
import platform.MapKit.MKCoordinateRegionMakeWithDistance
import platform.MapKit.MKMapView
import platform.MapKit.MKMapViewDelegateProtocol
import platform.MapKit.MKMarkerAnnotationView
import platform.MapKit.MKPointAnnotation
import platform.UIKit.NSLayoutConstraint
import platform.UIKit.UIColor
import platform.UIKit.UIImage
import platform.UIKit.UIImageView
import platform.UIKit.UIViewContentMode
import platform.darwin.NSObject

private const val TEHRAN_LAT = 35.6892
private const val TEHRAN_LON = 51.3890

/** Matches the line palette used by the Android marker drawable. */
private val LINE_COLORS = mapOf(
    1 to 0xD3443F,
    2 to 0x2D69A8,
    3 to 0x4EABCD,
    4 to 0xF0A634,
    5 to 0x49977C,
    6 to 0xE8629F,
    7 to 0x994CA1,
)

/**
 * Native MapKit implementation. Apple renders the tiles, annotations and callouts,
 * so the map follows the system look (including Liquid Glass controls on iOS 26)
 * and needs no web view, JavaScript bridge or bundled tile page.
 */
@Composable
actual fun StationsMap(
    modifier: Modifier,
    viewState: MapUiState,
    isSelection: Boolean,
    onMarkerCenterChanged: ((Double, Double) -> Unit)?,
) {
    val centerCallback = rememberUpdatedState(onMarkerCenterChanged)
    val controller = remember {
        MapController { latitude, longitude ->
            centerCallback.value?.invoke(latitude, longitude)
        }
    }

    // The center pin is visible while picking a point and whenever a location
    // has been resolved, which is when the map is centred on the user.
    val pinVisible = isSelection || viewState.myLocationLat != null
    val location = viewState.myLocationLat?.let { latitude ->
        viewState.myLocationLon?.let { longitude -> latitude to longitude }
    }

    UIKitView(
        factory = { controller.mapView },
        modifier = modifier.fillMaxSize(),
        update = {
            controller.update(
                stations = viewState.stations,
                pinVisible = pinVisible,
                location = location,
                isLocating = viewState.isLocating,
            )
        },
        onRelease = { controller.release() },
        properties = UIKitInteropProperties(
            interactionMode = UIKitInteropInteractionMode.NonCooperative
        )
    )
}

private class MapController(
    onCenterChanged: (Double, Double) -> Unit,
) {
    val mapView: MKMapView

    private val centerPin = UIImageView(
        UIImage.systemImageNamed("mappin.circle.fill")
    ).apply {
        tintColor = UIColor.systemRedColor
        contentMode = UIViewContentMode.UIViewContentModeCenter
        translatesAutoresizingMaskIntoConstraints = false
        hidden = true
    }

    private var appliedStations: List<StationMarker>? = null
    private var appliedLocation: Pair<Double, Double>? = null
    private var wasLocating = false
    private var pinVisible = false

    private val delegate = MapDelegate(
        onCenterChanged = onCenterChanged,
    )

    init {
        mapView = MKMapView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)).apply {
            delegate = this@MapController.delegate
            pitchEnabled = false
            showsCompass = true
            setRegion(
                MKCoordinateRegionMakeWithDistance(
                    CLLocationCoordinate2DMake(TEHRAN_LAT, TEHRAN_LON),
                    12_000.0,
                    12_000.0,
                ),
                animated = false,
            )
        }

        mapView.addSubview(centerPin)
        NSLayoutConstraint.activateConstraints(
            listOf(
                centerPin.centerXAnchor.constraintEqualToAnchor(mapView.centerXAnchor),
                centerPin.bottomAnchor.constraintEqualToAnchor(mapView.centerYAnchor),
                centerPin.widthAnchor.constraintEqualToConstant(40.0),
                centerPin.heightAnchor.constraintEqualToConstant(40.0),
            )
        )
    }

    fun update(
        stations: List<StationMarker>,
        pinVisible: Boolean,
        location: Pair<Double, Double>?,
        isLocating: Boolean,
    ) {
        // The list itself is stable in the view model, so identity is enough and
        // re-adding every annotation on each recomposition is avoided.
        if (appliedStations !== stations) {
            appliedStations = stations
            mapView.removeAnnotations(
                mapView.annotations.mapNotNull { it as? MKAnnotationProtocol }
            )
            mapView.addAnnotations(stations.map { StationAnnotation(it) })
        }

        if (this.pinVisible != pinVisible) {
            this.pinVisible = pinVisible
            centerPin.hidden = !pinVisible
        }

        // Centre on a freshly resolved location, and again when the user taps
        // "locate" without the coordinates having changed.
        val shouldCenter = location != null &&
            (appliedLocation != location || (wasLocating && !isLocating))
        if (shouldCenter) {
            appliedLocation = location
            mapView.setRegion(
                MKCoordinateRegionMakeWithDistance(
                    CLLocationCoordinate2DMake(location.first, location.second),
                    1_800.0,
                    1_800.0,
                ),
                animated = true,
            )
        }

        wasLocating = isLocating
    }

    fun release() {
        mapView.delegate = null
        mapView.removeAnnotations(
            mapView.annotations.mapNotNull { it as? MKAnnotationProtocol }
        )
    }
}

private class MapDelegate(
    private val onCenterChanged: (Double, Double) -> Unit,
) : NSObject(), MKMapViewDelegateProtocol {

    override fun mapView(
        mapView: MKMapView,
        viewForAnnotation: MKAnnotationProtocol,
    ): MKAnnotationView? {
        val station = viewForAnnotation as? StationAnnotation ?: return null

        return MKMarkerAnnotationView(
            viewForAnnotation,
            "station",
        ).apply {
            canShowCallout = true
            animatesWhenAdded = false
            markerTintColor = station.lines.firstOrNull()
                ?.let { LINE_COLORS[it] }
                ?.let { colorOf(it) }
                ?: UIColor.systemGrayColor
            glyphText = station.lines
                .takeIf { it.isNotEmpty() }
                ?.joinToString("·") { it.toFarsiNumber() }
        }
    }

    override fun mapView(mapView: MKMapView, regionDidChangeAnimated: Boolean) {
        mapView.centerCoordinate.useContents {
            onCenterChanged(latitude, longitude)
        }
    }
}

/**
 * Point annotation carrying the station's line numbers, which the delegate turns
 * into a native marker tint and glyph.
 */
private class StationAnnotation(
    marker: StationMarker,
) : MKPointAnnotation() {

    val lines: List<Int> = marker.lines

    init {
        setCoordinate(CLLocationCoordinate2DMake(marker.lat, marker.lon))
        setTitle(marker.name.fa)
        setSubtitle(linesLabel(marker.lines))
    }
}

private fun linesLabel(lines: List<Int>): String {
    if (lines.isEmpty()) return ""
    val numbers = lines.map { it.toFarsiNumber() }
    return when (numbers.size) {
        1 -> "خط ${numbers[0]}"
        2 -> "خط ${numbers[0]} و ${numbers[1]}"
        else -> "خط " + numbers.dropLast(1).joinToString("، ") + " و " + numbers.last()
    }
}

private fun colorOf(rgb: Int): UIColor = UIColor.colorWithRed(
    red = ((rgb shr 16) and 0xFF) / 255.0,
    green = ((rgb shr 8) and 0xFF) / 255.0,
    blue = (rgb and 0xFF) / 255.0,
    alpha = 1.0,
)
