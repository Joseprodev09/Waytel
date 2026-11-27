package co.baq360.waytel.ui

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Opcion
import co.baq360.waytel.data.Paso
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.io.File

private fun LatLon.g() = GeoPoint(lat, lon)

/**
 * Mapa de OpenStreetMap (osmdroid): no necesita clave de API.
 *
 * @param claveEncuadre cuando cambia, el mapa se encuadra de nuevo sobre [puntosEncuadre].
 * @param dibujar agrega las líneas y puntos; se llama cada vez que cambia lo que se muestra.
 */
@Composable
fun MapaOsm(
    claveEncuadre: Any?,
    puntosEncuadre: List<LatLon>,
    modifier: Modifier = Modifier,
    dibujar: MapView.() -> Unit,
) {
    val contexto = LocalContext.current
    val vista = remember {
        // osmdroid pide identificar la app ante el servidor de mapas y guarda los mosaicos en la caché de la app.
        Configuration.getInstance().apply {
            userAgentValue = contexto.packageName
            osmdroidBasePath = File(contexto.cacheDir, "osmdroid")
            osmdroidTileCache = File(osmdroidBasePath, "tiles")
        }
        MapView(contexto).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 9.0
            maxZoomLevel = 19.0
            controller.setZoom(12.0)
            controller.setCenter(GeoPoint(10.975, -74.81))
        }
    }

    // El mapa se pausa y reanuda con la pantalla.
    val ciclo = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(ciclo) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> vista.onResume()
                Lifecycle.Event.ON_PAUSE -> vista.onPause()
                else -> Unit
            }
        }
        ciclo.addObserver(observador)
        onDispose {
            ciclo.removeObserver(observador)
            vista.onDetach()
        }
    }

    // Última clave encuadrada (no es estado de Compose: no debe provocar otra recomposición).
    val ultimaClave = remember { arrayOfNulls<Any>(1).also { it[0] = Any() } }

    AndroidView(
        factory = { vista },
        modifier = modifier,
        update = { mapa ->
            mapa.overlays.clear()
            mapa.dibujar()
            mapa.overlays.add(CopyrightOverlay(mapa.context)) // "© OpenStreetMap contributors"
            mapa.invalidate()
            if (ultimaClave[0] != claveEncuadre) {
                ultimaClave[0] = claveEncuadre
                encuadrar(mapa, puntosEncuadre)
            }
        },
    )
}

private fun encuadrar(mapa: MapView, puntos: List<LatLon>) {
    if (puntos.isEmpty()) return
    val accion = {
        if (puntos.size == 1) {
            mapa.controller.animateTo(puntos[0].g(), 15.0, 600L)
        } else {
            val caja = BoundingBox.fromGeoPointsSafe(puntos.map { it.g() })
            val borde = (48 * mapa.resources.displayMetrics.density).toInt()
            mapa.zoomToBoundingBox(caja, true, borde)
        }
    }
    // Antes del primer dibujo el mapa no tiene tamaño: se espera a que lo tenga.
    if (mapa.width == 0) {
        mapa.addOnFirstLayoutListener { _, _, _, _, _ -> accion() }
    } else {
        mapa.post { accion() }
    }
}

/* ---------- Ayudas para dibujar ---------- */

private fun MapView.dp(v: Float) = v * resources.displayMetrics.density

/** Línea; punteada para los tramos a pie. */
fun MapView.linea(puntos: List<LatLon>, color: Color, anchoDp: Float, punteada: Boolean = false) {
    if (puntos.size < 2) return
    val p = Polyline(this)
    p.setPoints(puntos.map { it.g() })
    p.outlinePaint.apply {
        this.color = color.toArgb()
        strokeWidth = dp(anchoDp)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        if (punteada) pathEffect = DashPathEffect(floatArrayOf(dp(1f), dp(7f)), 0f)
    }
    p.infoWindow = null
    overlays.add(p)
}

/** Punto redondo (o cuadrado, para los puntos de evento) con borde blanco; si tiene título, al tocarlo muestra el nombre. */
fun MapView.punto(
    pos: LatLon,
    color: Color,
    diametroDp: Float,
    titulo: String? = null,
    borde: Color = Color.White,
    cuadrado: Boolean = false,
) {
    val m = Marker(this)
    m.position = pos.g()
    m.icon = GradientDrawable().apply {
        shape = if (cuadrado) GradientDrawable.RECTANGLE else GradientDrawable.OVAL
        if (cuadrado) cornerRadius = dp(3f)
        setColor(color.toArgb())
        setStroke(dp(2.5f).toInt(), borde.toArgb())
        val d = dp(diametroDp).toInt()
        setSize(d, d)
    }
    m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    if (titulo != null) m.title = titulo else m.infoWindow = null
    overlays.add(m)
}

/** Círculo de un radio en metros (zonas de los corredores, punto de tarjeta). */
fun MapView.circulo(centro: LatLon, radioM: Double, color: Color, alfaRelleno: Float = 0.25f) {
    val p = Polygon(this)
    p.points = Polygon.pointsAsCircle(centro.g(), radioM)
    p.fillPaint.color = color.copy(alpha = alfaRelleno).toArgb()
    p.outlinePaint.color = color.toArgb()
    p.outlinePaint.strokeWidth = dp(1.5f)
    p.infoWindow = null
    overlays.add(p)
}

/**
 * Mapa del viaje elegido: tramos a pie punteados, tramos en bus con el color de la ruta,
 * paradas, punto de tarjeta, tu posición y el destino. Sin viaje elegido, todas las rutas en tono suave.
 */
@Composable
fun MapaViaje(estado: EstadoUi, opcion: Opcion?, modifier: Modifier = Modifier) {
    val origen = estado.origen
    val destino = estado.destino
    val encuadre = buildList {
        origen?.let { add(it.pos) }
        destino?.let { add(it.pos) }
        opcion?.pasos?.forEach { p ->
            when (p) {
                is Paso.Caminar -> { add(p.desde); add(p.hasta) }
                is Paso.Bus -> addAll(p.ruta.tramo(p.sube.s, p.baja.s))
            }
        }
    }

    MapaOsm(
        claveEncuadre = Triple(opcion, origen, destino),
        puntosEncuadre = encuadre,
        modifier = modifier,
    ) {
        // Zonas de los corredores de orientación, siempre en tono suave (ver la leyenda).
        estado.red?.corredores?.forEach { c ->
            // Un corredor en contingencia se marca en rojo.
            val color = if (c.codigo in estado.corredoresEnContingencia) ColorContingencia else Color(c.color)
            c.anclas.forEach { circulo(it, 600.0, color, if (c.codigo in estado.corredoresEnContingencia) 0.22f else 0.10f) }
        }
        // Evento activo: puntos de articulación y lanzaderas (cuadrados).
        if (estado.eventoActivo) {
            estado.red?.articulacion?.forEach { punto(it.pos, ColorEvento, 16f, it.nombre, cuadrado = true) }
        }
        if (opcion == null) {
            estado.red?.rutas?.forEach { r -> linea(r.puntos, Color(r.color).copy(alpha = 0.5f), 4f) }
            // Paradas de las rutas: puntos blancos pequeños con borde del color de la ruta.
            estado.red?.rutas?.forEach { r -> r.paradas.forEach { punto(it.estacion.pos, Color.White, 7f, it.estacion.nombre, borde = Color(r.color)) } }
            // Sin viaje elegido: Paradas Áurea (verde), hidratación (azul) y tarjeta precargada (dorado).
            estado.red?.encuentro?.forEach { p ->
                when {
                    p.estado == co.baq360.waytel.data.ESTADO_FUERA -> punto(p.pos, SemGris, 11f, p.nombre)
                    "tarjeta" in p.servicios -> punto(p.pos, Dorado, 12f, p.nombre)
                    p.nombre.startsWith(PREFIJO_PARADA_AUREA) -> punto(p.pos, ColorEncuentro, 13f, p.nombre)
                    "agua" in p.servicios -> punto(p.pos, ColorAgua, 12f, p.nombre)
                }
            }
        }
        opcion?.pasos?.forEach { p ->
            when (p) {
                is Paso.Caminar -> linea(listOf(p.desde, p.hasta), AzulCaminata, 5f, punteada = true)
                is Paso.Bus -> {
                    val tramo = p.ruta.tramo(p.sube.s, p.baja.s)
                    val color = Color(p.ruta.color)
                    linea(tramo, Color.White, 9f)
                    linea(tramo, color, 6f)
                    p.paradasIntermedias.forEach { punto(it.estacion.pos, Color.White, 9f, it.estacion.nombre, borde = color) }
                    punto(p.sube.estacion.pos, color, 16f, p.sube.estacion.nombre)
                    punto(p.baja.estacion.pos, color, 16f, p.baja.estacion.nombre)
                }
            }
        }
        opcion?.puntoTarjeta?.let { circulo(it.pos, 35.0, ColorEncuentro, 0.35f) }
        origen?.let { punto(it.pos, AzulCaminata, 18f, it.nombre) }
        destino?.let { punto(it.pos, Dorado, 22f, it.nombre, borde = AzulOscuro) }
    }
}
