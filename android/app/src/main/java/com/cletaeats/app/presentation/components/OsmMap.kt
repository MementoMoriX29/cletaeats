package com.cletaeats.app.presentation.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.PathParser
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cletaeats.app.core.location.GeoPoint
import com.cletaeats.app.ui.theme.Accent400
import com.cletaeats.app.ui.theme.Brand600
import com.cletaeats.app.ui.theme.Ink
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.util.GeoPoint as OsmPoint

/** Qué marca un punto del mapa; cada uno se dibuja igual que en la web (web/src/components/map/markers.ts). */
enum class MarkerKind { Restaurant, Home, Courier, Picker }

data class MapMarker(val point: GeoPoint, val kind: MarkerKind, val title: String? = null)

/**
 * Mapa de OpenStreetMap (osmdroid) dentro de Compose. Sin llave de API, igual que la web.
 * - route: línea punteada del restaurante a la entrega.
 * - fitToMarkers: encuadra todos los puntos (se vuelve a encuadrar solo si cambia la cantidad,
 *   para que el mapa no "salte" cada vez que el repartidor se mueve).
 * - focus: cuando cambia, el mapa se mueve a ese punto.
 * - onTap: si se pasa, tocar el mapa elige un punto (para marcar la dirección de entrega).
 */
@Composable
fun OsmMap(
    center: GeoPoint,
    markers: List<MapMarker>,
    modifier: Modifier = Modifier,
    zoom: Double = 14.0,
    route: Boolean = false,
    fitToMarkers: Boolean = false,
    focus: GeoPoint? = null,
    onTap: ((GeoPoint) -> Unit)? = null
) {
    val context = LocalContext.current
    val currentOnTap by rememberUpdatedState(onTap)
    val icons = remember { MarkerIcons(context) }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(zoom)
            controller.setCenter(OsmPoint(center.lat, center.lng))
            // Dentro de una pantalla que se desplaza, los gestos sobre el mapa mueven el mapa, no la pantalla
            setOnTouchListener { view, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) view.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }

    // El mapa sigue el ciclo de vida de la pantalla (pausa descargas en segundo plano)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(focus) {
        focus?.let {
            if (mapView.zoomLevelDouble < 16.0) mapView.controller.setZoom(16.0)
            mapView.controller.animateTo(OsmPoint(it.lat, it.lng))
        }
    }

    LaunchedEffect(markers.size, fitToMarkers) {
        if (!fitToMarkers || markers.isEmpty()) return@LaunchedEffect
        val fit = {
            if (markers.size == 1) {
                mapView.controller.setZoom(16.0)
                mapView.controller.setCenter(OsmPoint(markers[0].point.lat, markers[0].point.lng))
            } else {
                val box = BoundingBox.fromGeoPoints(markers.map { OsmPoint(it.point.lat, it.point.lng) })
                mapView.zoomToBoundingBox(box, false, (48 * context.resources.displayMetrics.density).toInt(), 16.0, null)
            }
        }
        if (mapView.width > 0) fit() else mapView.addOnFirstLayoutListener { _, _, _, _, _ -> fit() }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlays.clear()
            if (currentOnTap != null) {
                map.overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: OsmPoint): Boolean {
                        currentOnTap?.invoke(GeoPoint(p.latitude, p.longitude))
                        return true
                    }

                    override fun longPressHelper(p: OsmPoint): Boolean = false
                }))
            }
            val restaurant = markers.firstOrNull { it.kind == MarkerKind.Restaurant }
            val home = markers.firstOrNull { it.kind == MarkerKind.Home }
            if (route && restaurant != null && home != null) {
                // Sin MapView en el constructor: la línea no abre una burbuja al tocarla
                map.overlays.add(Polyline().apply {
                    setPoints(listOf(OsmPoint(restaurant.point.lat, restaurant.point.lng), OsmPoint(home.point.lat, home.point.lng)))
                    outlinePaint.apply {
                        color = Brand600.toArgb()
                        strokeWidth = 3 * icons.density
                        strokeCap = Paint.Cap.ROUND
                        pathEffect = DashPathEffect(floatArrayOf(2 * icons.density, 8 * icons.density), 0f)
                    }
                })
            }
            // El repartidor queda encima de los demás puntos
            markers.sortedBy { it.kind == MarkerKind.Courier }.forEach { marker ->
                map.overlays.add(Marker(map).apply {
                    position = OsmPoint(marker.point.lat, marker.point.lng)
                    title = marker.title
                    icon = icons.forKind(marker.kind)
                    if (marker.kind == MarkerKind.Picker) setAnchor(Marker.ANCHOR_CENTER, 44f / 46f)
                    else setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                })
            }
            map.invalidate()
        }
    )
}

/** Íconos de los puntos, dibujados con los mismos trazos SVG que la web. */
private class MarkerIcons(private val context: Context) {
    val density = context.resources.displayMetrics.density
    private val white = android.graphics.Color.WHITE

    private val restaurant by lazy {
        pin("M4 9.5 5.6 5h12.8L20 9.5M4 9.5V19h16V9.5M4 9.5h16M10 19v-5h4v5", Brand600.toArgb())
    }
    private val home by lazy { pin("M4 11.5 12 5l8 6.5V19h-5v-5H9v5H4z", Ink.toArgb()) }
    private val courier by lazy {
        draw(44, 44) { canvas ->
            canvas.drawCircle(22f, 22f, 20f, fill(Accent400.toArgb()))
            canvas.drawCircle(22f, 22f, 20f, stroke(white, 3f))
            val ink = stroke(Ink.toArgb(), 2.2f)
            canvas.drawCircle(14f, 25f, 5f, ink)
            canvas.drawCircle(30f, 25f, 5f, ink)
            canvas.drawPath(PathParser.createPathFromPathData("M14 25 18.5 17h8L30 25M18.5 17l3.5 8h-8M24 13h3l-.5 4"), ink)
        }
    }
    private val picker by lazy {
        draw(36, 46) { canvas ->
            val drop = PathParser.createPathFromPathData("M18 44s15-15.2 15-26A15 15 0 0 0 3 18c0 10.8 15 26 15 26Z")
            canvas.drawPath(drop, fill(Brand600.toArgb()))
            canvas.drawPath(drop, stroke(white, 3f))
            canvas.drawCircle(18f, 18f, 5.5f, fill(Accent400.toArgb()))
        }
    }

    fun forKind(kind: MarkerKind) = when (kind) {
        MarkerKind.Restaurant -> restaurant
        MarkerKind.Home -> home
        MarkerKind.Courier -> courier
        MarkerKind.Picker -> picker
    }

    private fun pin(body: String, color: Int) = draw(36, 36) { canvas ->
        canvas.drawCircle(18f, 18f, 16f, fill(color))
        canvas.drawCircle(18f, 18f, 16f, stroke(white, 3f))
        canvas.save()
        canvas.translate(6f, 6f)
        canvas.drawPath(PathParser.createPathFromPathData(body), stroke(white, 2f))
        canvas.restore()
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.color = color
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    // Se dibuja en unidades del SVG y se escala a la densidad de la pantalla
    private fun draw(width: Int, height: Int, block: (Canvas) -> Unit): BitmapDrawable {
        val bitmap = Bitmap.createBitmap((width * density).toInt(), (height * density).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(density, density)
        block(canvas)
        return BitmapDrawable(context.resources, bitmap)
    }
}
