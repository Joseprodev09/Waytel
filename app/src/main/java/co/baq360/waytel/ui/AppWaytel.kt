package co.baq360.waytel.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.baq360.waytel.R
import co.baq360.waytel.data.LatLon
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

/** Raíz de la app: pide la ubicación y alterna entre el plan de viaje y la lista de destinos. */
@Composable
fun AppWaytel(vm: RutasViewModel) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var permiso by remember { mutableStateOf(tienePermiso(contexto)) }
    var eligiendoDestino by rememberSaveable { mutableStateOf(false) }
    var eligiendoOrigen by rememberSaveable { mutableStateOf(false) }
    var pestana by rememberSaveable { mutableStateOf(Pestana.RUMBO) }
    var pidiendoLogin by rememberSaveable { mutableStateOf(false) }
    var enAdmin by rememberSaveable { mutableStateOf(false) }
    var capaExplorar by rememberSaveable { mutableStateOf(Capa.AGUA) }

    fun obtenerUbicacion() {
        vm.setBuscandoGps(true)
        leerUbicacion(
            contexto,
            alObtener = { vm.ubicacionGps(it) },
            alFallar = {
                vm.setBuscandoGps(false)
                eligiendoOrigen = true // sin GPS, se elige un punto de partida de la lista
            },
        )
    }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        permiso = r.values.any { it }
        if (permiso) obtenerUbicacion()
    }

    LaunchedEffect(Unit) {
        if (estado.origen != null) return@LaunchedEffect
        if (permiso) obtenerUbicacion()
        else pedirPermiso.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    if (enAdmin && estado.adminActivo) {
        BackHandler { enAdmin = false }
        PantallaAdmin(
            estado = estado,
            alPublicar = vm::crearAviso,
            alBorrar = vm::borrarAviso,
            alEvento = vm::setEventoActivo,
            alContingencia = vm::alternarContingencia,
            alCargarAcciones = vm::cargarAcciones,
            alAvanzarAccion = vm::avanzarAccion,
            alBorrarAcciones = vm::borrarAcciones,
            alSalir = {
                vm.cerrarSesion()
                enAdmin = false
            },
            alVolver = { enAdmin = false },
        )
    } else if (eligiendoDestino) {
        BackHandler { eligiendoDestino = false }
        PantallaDestino(
            estado = estado,
            alElegir = {
                vm.elegirDestino(it)
                eligiendoDestino = false
            },
            alVolver = { eligiendoDestino = false },
        )
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NavigationBar {
                    Pestana.entries.forEach { p ->
                        NavigationBarItem(
                            selected = pestana == p,
                            onClick = { pestana = p },
                            icon = { Icon(p.icono, contentDescription = null) },
                            label = { Text(stringResource(p.titulo)) },
                        )
                    }
                }
            },
        ) { relleno ->
            val m = Modifier.padding(relleno)
            when (pestana) {
                Pestana.RUMBO -> PantallaPlan(
                    estado = estado,
                    permisoUbicacion = permiso,
                    alElegirDestino = { eligiendoDestino = true },
                    alCambiarOrigen = { eligiendoOrigen = true },
                    alPedirPermiso = {
                        pedirPermiso.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    },
                    alSeleccionar = vm::seleccionar,
                    alInvertir = { vm.invertir(contexto.getString(R.string.tu_ubicacion)) },
                    alElegirDestinoDirecto = vm::elegirDestino,
                    alAbrirExplorar = {
                        capaExplorar = it
                        pestana = Pestana.EXPLORAR
                    },
                    modifier = m,
                )
                Pestana.EXPLORAR -> PantallaExplorar(
                    estado = estado,
                    capaPedida = capaExplorar,
                    alCambiarCapa = { capaExplorar = it },
                    alIr = {
                        vm.elegirDestino(it)
                        pestana = Pestana.RUMBO
                    },
                    modifier = m,
                )
                Pestana.AVISOS -> PantallaAvisos(
                    estado = estado,
                    // Si ya inició sesión, entra directo al panel; si no, pide usuario y clave.
                    alAdmin = { if (estado.adminActivo) enAdmin = true else pidiendoLogin = true },
                    modifier = m,
                )
            }
        }
    }

    if (pidiendoLogin) {
        DialogoLoginAdmin(
            alEntrar = { usuario, clave ->
                val ok = vm.iniciarSesion(usuario, clave)
                if (ok) {
                    pidiendoLogin = false
                    enAdmin = true
                }
                ok
            },
            alCerrar = { pidiendoLogin = false },
        )
    }

    if (eligiendoOrigen) {
        DialogoOrigen(
            alUsarGps = {
                eligiendoOrigen = false
                if (permiso) obtenerUbicacion()
                else pedirPermiso.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            },
            alElegir = { nombre, pos ->
                eligiendoOrigen = false
                vm.origenPrueba(nombre, pos)
            },
            alCerrar = { eligiendoOrigen = false },
        )
    }
}

/** Pestañas de Áurea Ciudad: cómo llegar (Áurea Rumbo), explorar (Áurea Encuentro) y avisos (Áurea Pulso). */
enum class Pestana(val titulo: Int, val icono: ImageVector) {
    RUMBO(R.string.tab_rumbo, Icons.Filled.Directions),
    EXPLORAR(R.string.tab_explorar, Icons.Filled.Explore),
    AVISOS(R.string.tab_avisos, Icons.Filled.Campaign),
}

/** Lista para cambiar el punto de partida: la ubicación actual o un lugar conocido de la ciudad. */
@Composable
private fun DialogoOrigen(alUsarGps: () -> Unit, alElegir: (String, LatLon) -> Unit, alCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(stringResource(R.string.origen_titulo)) },
        text = {
            Column {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.usar_mi_ubicacion)) },
                    leadingContent = { Icon(Icons.Filled.MyLocation, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth().clickable(onClick = alUsarGps),
                )
                HorizontalDivider()
                ORIGENES_PRUEBA.forEach { (nombre, pos) ->
                    ListItem(
                        headlineContent = { Text(nombre) },
                        leadingContent = { Icon(Icons.Filled.Place, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().clickable { alElegir(nombre, pos) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text(stringResource(R.string.cerrar)) } },
    )
}

private fun tienePermiso(c: Context) =
    ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Pide una ubicación nueva; si el teléfono no la da, usa la última conocida. */
@SuppressLint("MissingPermission") // solo se llama después de comprobar el permiso
private fun leerUbicacion(c: Context, alObtener: (LatLon) -> Unit, alFallar: () -> Unit) {
    if (!tienePermiso(c)) return alFallar()
    val cliente = LocationServices.getFusedLocationProviderClient(c)
    cliente.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { loc ->
            if (loc != null) {
                alObtener(LatLon(loc.latitude, loc.longitude))
            } else {
                cliente.lastLocation
                    .addOnSuccessListener { ultima -> if (ultima != null) alObtener(LatLon(ultima.latitude, ultima.longitude)) else alFallar() }
                    .addOnFailureListener { alFallar() }
            }
        }
        .addOnFailureListener { alFallar() }
}
