@file:OptIn(
    ExperimentalForeignApi::class,
    ExperimentalComposeUiApi::class,
    ExperimentalResourceApi::class
)

package com.ma.tehro.feature.map.city

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.ma.tehro.shared.BuildKonfig
import com.ma.thero.resources.Res
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.UIKit.UIScrollViewContentInsetAdjustmentBehavior
import platform.WebKit.WKScriptMessage
import platform.WebKit.WKScriptMessageHandlerProtocol
import platform.WebKit.WKUserContentController
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject

@Serializable
private data class MapStationPayload(
    val lat: Double,
    val lon: Double,
    val fa: String,
    val en: String,
    val lines: List<Int>
)

@Composable
actual fun StationsMap(
    modifier: Modifier,
    viewState: MapUiState,
    isSelection: Boolean,
    onMarkerCenterChanged: ((Double, Double) -> Unit)?,
) {
    val uriHandler = LocalUriHandler.current
    val centerCallback = rememberUpdatedState(onMarkerCenterChanged)

    val controller = remember {
        MapWebController { latitude, longitude ->
            centerCallback.value?.invoke(latitude, longitude)
        }
    }

    val stationsJson = remember(viewState.stations) {
        Json.encodeToString(
            viewState.stations.map { station ->
                MapStationPayload(
                    lat = station.lat,
                    lon = station.lon,
                    fa = station.name.fa,
                    en = station.name.en,
                    lines = station.lines
                )
            }
        )
    }
    val pinVisible = isSelection || viewState.myLocationLat != null
    val location = viewState.myLocationLat?.let { latitude ->
        viewState.myLocationLon?.let { longitude -> latitude to longitude }
    }

    Box(modifier = modifier.fillMaxSize()) {
        UIKitView(
            factory = { controller.webView },
            modifier = Modifier.fillMaxSize(),
            update = { controller.update(stationsJson, pinVisible, location, viewState.isLocating) },
            onRelease = { controller.release() },
            properties = UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.NonCooperative
            )
        )

        Text(
            text = "© OpenStreetMap contributors",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .clickable { uriHandler.openUri("https://www.openstreetmap.org/copyright") }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.Black.copy(alpha = 0.6f)
        )
    }
}

/**
 * Owns the WKWebView and keeps the Leaflet page in sync with Compose state.
 *
 * The map is loaded from Compose resources, so it works offline. Leaflet talks back
 * to Kotlin only for the viewport center and a one-time "ready" signal.
 */
private class MapWebController(
    onCenterChanged: (Double, Double) -> Unit
) {
    val webView: WKWebView

    private var ready = false
    private var stationsJson: String? = null
    private var pinVisible: Boolean? = null
    private var location: Pair<Double, Double>? = null

    private var appliedStations: String? = null
    private var appliedPin: Boolean? = null
    private var appliedLocation: Pair<Double, Double>? = null
    private var wasLocating = false

    init {
        val configuration = WKWebViewConfiguration()
        configuration.applicationNameForUserAgent =
            "TehranMetro/${BuildKonfig.VERSION_NAME} (com.ma.tehro)"
        val contentController = WKUserContentController()
        contentController.addScriptMessageHandler(
            MapScriptMessageHandler(
                onCenterChanged = onCenterChanged,
                onReady = {
                    ready = true
                    pushAll()
                }
            ),
            "map"
        )
        configuration.userContentController = contentController

        webView = WKWebView(
            frame = CGRectMake(0.0, 0.0, 0.0, 0.0),
            configuration = configuration
        )
        // Compose already insets the interop view, so WebKit must not apply the
        // safe area a second time.
        webView.scrollView.contentInsetAdjustmentBehavior =
            UIScrollViewContentInsetAdjustmentBehavior.UIScrollViewContentInsetAdjustmentNever

        loadPage()
    }

    fun update(
        stations: String,
        pin: Boolean,
        location: Pair<Double, Double>?,
        isLocating: Boolean
    ) {
        stationsJson = stations
        pinVisible = pin
        this.location = location

        if (ready) {
            if (appliedStations != stations) {
                appliedStations = stations
                evaluate("window.tehroMap.setStations($stations);")
            }
            if (appliedPin != pin) {
                appliedPin = pin
                evaluate("window.tehroMap.setCenterPin($pin);")
            }

            // Center on a freshly resolved location, and re-center when the user
            // taps "locate" again without the coordinates having changed.
            val shouldCenter = location != null &&
                (appliedLocation != location || (wasLocating && !isLocating))
            if (shouldCenter) {
                appliedLocation = location
                evaluate("window.tehroMap.moveTo(${location.first}, ${location.second}, 15);")
            }
        }

        wasLocating = isLocating
    }

    fun release() {
        ready = false
        webView.stopLoading()
        webView.configuration.userContentController.removeScriptMessageHandlerForName("map")
    }

    private fun loadPage() {
        val url = NSURL.URLWithString(Res.getUri("files/map/map.html")) ?: return
        val directory = url.URLByDeletingLastPathComponent ?: return
        webView.loadFileURL(url, directory)
    }

    private fun pushAll() {
        if (!ready) return

        stationsJson?.let { stations ->
            appliedStations = stations
            evaluate("window.tehroMap.setStations($stations);")
        }
        pinVisible?.let { pin ->
            appliedPin = pin
            evaluate("window.tehroMap.setCenterPin($pin);")
        }
        location?.let { target ->
            if (appliedLocation != target) {
                appliedLocation = target
                evaluate("window.tehroMap.moveTo(${target.first}, ${target.second}, 15);")
            }
        }
    }

    private fun evaluate(script: String) {
        webView.evaluateJavaScript(script, null)
    }
}

private class MapScriptMessageHandler(
    private val onCenterChanged: (Double, Double) -> Unit,
    private val onReady: () -> Unit
) : NSObject(), WKScriptMessageHandlerProtocol {

    override fun userContentController(
        userContentController: WKUserContentController,
        didReceiveScriptMessage: WKScriptMessage
    ) {
        val body = didReceiveScriptMessage.body as? Map<*, *> ?: return
        when (body["type"] as? String) {
            "center" -> {
                val latitude = body["lat"].asDoubleOrNull() ?: return
                val longitude = body["lng"].asDoubleOrNull() ?: return
                onCenterChanged(latitude, longitude)
            }

            "ready" -> onReady()
        }
    }
}

private fun Any?.asDoubleOrNull(): Double? = when (this) {
    is NSNumber -> doubleValue
    is Double -> this
    is Float -> toDouble()
    is Int -> toDouble()
    is Long -> toDouble()
    is Short -> toDouble()
    is Byte -> toDouble()
    else -> null
}
