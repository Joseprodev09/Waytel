package co.baq360.waytel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R

/** Pantalla principal: mapa arriba y, abajo, origen, destino y las opciones para llegar. */
@Composable
fun PantallaPlan(
    estado: EstadoUi,
    permisoUbicacion: Boolean,
    alElegirDestino: () -> Unit,
    alCambiarOrigen: () -> Unit,
    alPedirPermiso: () -> Unit,
    alSeleccionar: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var acercaDe by remember { mutableStateOf(false) }
    val opcion = estado.opciones.getOrNull(estado.seleccion)

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.weight(0.46f).fillMaxWidth()) {
            MapaViaje(
                estado = estado,
                opcion = opcion,
                miUbicacionVisible = permisoUbicacion && estado.origen?.esGps == true,
                relleno = PaddingValues(top = 72.dp),
                modifier = Modifier.fillMaxSize(),
            )
            // Barra superior sobre el mapa: logo, nombre y "Acerca de".
            Row(
                Modifier.statusBarsPadding().padding(12.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(14.dp), shadowElevation = 4.dp, color = AzulOscuro) {
                    Marca(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), claro = true)
                }
                Spacer(Modifier.weight(1f))
                FilledIconButton(
                    onClick = { acercaDe = true },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface),
                ) { Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.acerca)) }
            }
        }

        Surface(
            Modifier.weight(0.54f).fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            shadowElevation = 10.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { FilaOrigen(estado, alCambiarOrigen) }
                if (!permisoUbicacion && estado.origen == null) {
                    item {
                        Aviso(stringResource(R.string.sin_permiso)) {
                            Button(onClick = alPedirPermiso) { Text(stringResource(R.string.permitir)) }
                        }
                    }
                }
                if (estado.fueraDeLaCiudad) {
                    item {
                        Aviso(stringResource(R.string.fuera_ciudad)) {
                            TextButton(onClick = alCambiarOrigen) { Text(stringResource(R.string.cambiar)) }
                        }
                    }
                }
                item { BotonDestino(estado, alElegirDestino) }

                when {
                    estado.errorDatos -> item { Text(stringResource(R.string.error_datos), color = MaterialTheme.colorScheme.error) }
                    estado.red == null -> item { Cargando(stringResource(R.string.cargando)) }
                    estado.destino != null && estado.origen != null -> {
                        item {
                            Column {
                                Text(stringResource(R.string.como_llegar), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.estimado), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (estado.opciones.isEmpty()) {
                            item { SinRuta(estado) }
                        }
                        itemsIndexed(estado.opciones) { i, o ->
                            TarjetaOpcion(
                                opcion = o,
                                destino = estado.destino,
                                corredor = estado.red.corredorDe(estado.destino.pos),
                                esMejor = i == 0,
                                seleccionada = i == estado.seleccion,
                                alTocar = { alSeleccionar(i) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (acercaDe) {
        AlertDialog(
            onDismissRequest = { acercaDe = false },
            title = { Text(stringResource(R.string.acerca)) },
            text = { Text(stringResource(R.string.acerca_texto)) },
            confirmButton = { TextButton(onClick = { acercaDe = false }) { Text(stringResource(R.string.cerrar)) } },
        )
    }
}

@Composable
private fun FilaOrigen(estado: EstadoUi, alCambiar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(50)).background(AzulCaminata),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.desde), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val texto = when {
                estado.buscandoGps -> stringResource(R.string.buscando_ubicacion)
                estado.origen == null -> "—"
                estado.origen.esGps -> stringResource(R.string.tu_ubicacion)
                else -> estado.origen.nombre ?: "—"
            }
            Text(texto, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = alCambiar) { Text(stringResource(R.string.cambiar)) }
    }
}

@Composable
private fun BotonDestino(estado: EstadoUi, alTocar: () -> Unit) {
    Card(
        onClick = alTocar,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Dorado)
            Spacer(Modifier.width(12.dp))
            Column {
                val d = estado.destino
                if (d == null) {
                    Text(stringResource(R.string.a_donde), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.elegir_destino), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(stringResource(R.string.a_donde), style = MaterialTheme.typography.labelMedium)
                    Text(d.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Cuando ninguna ruta de Transmetro llega caminando (aeropuerto, Puerto Colombia) no se
 * inventa una: se indica la parada más cercana y el corredor de orientación a seguir.
 */
@Composable
private fun SinRuta(estado: EstadoUi) {
    val red = estado.red ?: return
    val origen = estado.origen?.pos ?: return
    val destino = estado.destino ?: return
    val plan = co.baq360.waytel.data.Planificador(red)
    val lang = idioma()
    val km = { m: Double -> String.format(java.util.Locale.getDefault(), "%.1f", m / 1000.0) }
    val desdeOrigen = plan.paradaMasCercana(origen)
    val texto = if (desdeOrigen != null && desdeOrigen.second > co.baq360.waytel.data.Planificador.CAMINATA_AMPLIADA / co.baq360.waytel.data.Planificador.FACTOR_CAMINATA) {
        val c = red.corredorDe(desdeOrigen.first.pos)
        stringResource(R.string.sin_ruta_origen, desdeOrigen.first.nombre, km(desdeOrigen.second), c?.let { "${it.codigo} · ${it.nombre.enIdioma(lang)}" } ?: "")
    } else {
        val cerca = plan.paradaMasCercana(destino.pos)
        val c = red.corredorDe(destino.pos)
        stringResource(
            R.string.sin_ruta_destino,
            destino.nombre,
            cerca?.let { km(it.second) } ?: "—",
            cerca?.first?.nombre ?: "—",
            c?.let { "${it.codigo} · ${it.nombre.enIdioma(lang)}" } ?: "",
        )
    }
    Aviso(texto) {}
}

@Composable
private fun Aviso(texto: String, accion: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Dorado.copy(alpha = 0.16f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(texto, style = MaterialTheme.typography.bodyMedium)
            accion()
        }
    }
}

@Composable
private fun Cargando(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(texto)
    }
}
