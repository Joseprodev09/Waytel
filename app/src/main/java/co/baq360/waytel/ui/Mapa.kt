package co.baq360.waytel.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.PaddingValues
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Opcion
import co.baq360.waytel.data.Paso
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.Dot
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

private fun LatLon.g() = LatLng(lat, lon)

/**
 * Mapa de Google con el viaje elegido: tramos a pie punteados, tramos en bus con el
 * color de la ruta, paradas donde subes y bajas, tu posición y el destino.
 * Sin viaje elegido, muestra todas las rutas en tono suave.
 */
@Composable
fun MapaViaje(
    estado: EstadoUi,
    opcion: Opcion?,
    miUbicacionVisible: Boolean,
    relleno: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val camara = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(10.975, -74.81), 11.5f)
    }
    var cargado by remember { mutableStateOf(false) }
    val origen = estado.origen?.pos
    val destino = estado.destino

    // Encuadra el viaje (o el origen) cada vez que cambia.
    LaunchedEffect(cargado, opcion, origen, destino) {
        if (!cargado) return@LaunchedEffect
        val puntos = buildList {
            origen?.let { add(it.g()) }
            destino?.let { add(it.pos.g()) }
            opcion?.pasos?.forEach { p ->
                when (p) {
                    is Paso.Caminar -> { add(p.desde.g()); add(p.hasta.g()) }
                    is Paso.Bus -> p.ruta.tramo(p.sube.s, p.baja.s).forEach { add(it.g()) }
                }
            }
        }
        runCatching {
            when {
                puntos.size >= 2 -> {
                    val b = LatLngBounds.builder().apply { puntos.forEach { include(it) } }.build()
                    camara.animate(CameraUpdateFactory.newLatLngBounds(b, 120), 700)
                }
                puntos.size == 1 -> camara.animate(CameraUpdateFactory.newLatLngZoom(puntos[0], 14f), 700)
            }
        }
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = camara,
        contentPadding = relleno,
        properties = MapProperties(isMyLocationEnabled = miUbicacionVisible),
        uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false, mapToolbarEnabled = false),
        onMapLoaded = { cargado = true },
    ) {
        if (opcion == null) {
            estado.red?.rutas?.forEach { r ->
                Polyline(points = r.puntos.map { it.g() }, color = Color(r.color).copy(alpha = 0.45f), width = 8f)
            }
        }

        opcion?.pasos?.forEach { p ->
            when (p) {
                is Paso.Caminar -> Polyline(
                    points = listOf(p.desde.g(), p.hasta.g()),
                    color = AzulCaminata,
                    width = 12f,
                    pattern = listOf(Dot(), Gap(14f)),
                )
                is Paso.Bus -> {
                    val color = Color(p.ruta.color)
                    Polyline(points = p.ruta.tramo(p.sube.s, p.baja.s).map { it.g() }, color = Color.White, width = 22f, jointType = JointType.ROUND)
                    Polyline(points = p.ruta.tramo(p.sube.s, p.baja.s).map { it.g() }, color = color, width = 14f, jointType = JointType.ROUND)
                    p.paradasIntermedias.forEach {
                        Circle(center = it.estacion.pos.g(), radius = 14.0, fillColor = Color.White, strokeColor = color, strokeWidth = 4f)
                    }
                    listOf(p.sube, p.baja).forEach { parada ->
                        key(p.ruta.id, parada.estacion.id, parada.indice) {
                            val pos = parada.estacion.pos.g()
                            Marker(
                                state = remember(pos) { MarkerState(position = pos) },
                                title = parada.estacion.nombre,
                                snippet = p.ruta.id,
                                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW),
                            )
                        }
                    }
                }
            }
        }

        opcion?.puntoTarjeta?.let { t ->
            Circle(center = t.pos.g(), radius = 30.0, fillColor = ColorEncuentro.copy(alpha = 0.3f), strokeColor = ColorEncuentro, strokeWidth = 5f)
        }

        // Sin GPS (punto de partida de prueba) se marca el origen con un pin.
        if (origen != null && estado.origen?.esGps != true) {
            Marker(
                state = remember(origen) { MarkerState(position = origen.g()) },
                title = estado.origen?.nombre,
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
            )
        }
        if (origen != null && estado.origen?.esGps == true && !miUbicacionVisible) {
            Marker(state = remember(origen) { MarkerState(position = origen.g()) })
        }
        destino?.let { d ->
            Marker(
                state = remember(d.pos) { MarkerState(position = d.pos.g()) },
                title = d.nombre,
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE),
            )
        }
    }
}
