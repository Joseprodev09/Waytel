package co.baq360.waytel.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AssistChip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import co.baq360.waytel.data.Destino
import co.baq360.waytel.data.Opcion
import co.baq360.waytel.data.Red
import co.baq360.waytel.data.Geo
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
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
    alInvertir: () -> Unit,
    alElegirDestinoDirecto: (Destino) -> Unit,
    alAbrirExplorar: (Capa) -> Unit,
    modifier: Modifier = Modifier,
) {
    var acercaDe by remember { mutableStateOf(false) }
    var guia by remember { mutableStateOf(false) }
    val lang = idioma()
    val opcion = estado.opciones.getOrNull(estado.seleccion)

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.weight(0.46f).fillMaxWidth()) {
            MapaViaje(
                estado = estado,
                opcion = opcion,
                modifier = Modifier.fillMaxSize(),
            )
            LeyendaCorredores(
                estado.red?.corredores.orEmpty(),
                Modifier.align(Alignment.BottomEnd).padding(8.dp),
                contingencias = estado.corredoresEnContingencia,
            )
            // Barra superior sobre el mapa: logo, nombre y "Acerca de".
            Row(
                Modifier.statusBarsPadding().padding(12.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(16.dp), shadowElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
                    Marca(Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
                Spacer(Modifier.weight(1f))
                BotonIdioma()
                Spacer(Modifier.width(8.dp))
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
                // Avisos operativos publicados por Áurea Pulso: evento activo y contingencias por corredor.
                val operativos = estado.avisosAdmin.filter { it.id.startsWith("CONT-") || it.id == "EVENTO-ACTIVO" }
                operativos.forEach { a ->
                    item(key = a.id) {
                        val esCont = a.id.startsWith("CONT-")
                        Card(
                            colors = CardDefaults.cardColors(containerColor = (if (esCont) ColorContingencia else ColorEvento).copy(alpha = 0.12f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    (if (esCont) "⚠ " else "★ ") + (a.titulo.enIdioma(lang) ?: ""),
                                    fontWeight = FontWeight.Bold,
                                    color = if (esCont) ColorContingencia else ColorEvento,
                                )
                                Text(a.texto.enIdioma(lang) ?: "", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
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
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (estado.destino != null && estado.origen != null) {
                            OutlinedButton(onClick = alInvertir, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.como_volver))
                            }
                        }
                        OutlinedButton(onClick = { guia = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp), tint = Dorado)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.guia_pass))
                        }
                    }
                }

                // Inicio: accesos rápidos y por qué moverse en transporte público.
                if (estado.destino == null && estado.red != null) {
                    item { InicioRapido(estado, alElegirDestinoDirecto, alElegirDestino, alAbrirExplorar) }
                    item { PorQueTransmetro() }
                }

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
                        // Lo que ganas yendo en bus en la opción elegida, y los puntos Encuentro en el camino.
                        estado.opciones.getOrNull(estado.seleccion)?.let { o ->
                            if (!o.soloCaminando) item(key = "beneficio") { BeneficioViaje(o, estado.red) }
                        }
                    }
                }
            }
        }
    }

    if (guia) GuiaAureaPass { guia = false }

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

/** Guía rápida Áurea Pass: cómo moverse con la tarjeta, sin pagos dentro de la app. */
@Composable
private fun GuiaAureaPass(alCerrar: () -> Unit) {
    val pasos = listOf(R.string.guia_pass_1, R.string.guia_pass_2, R.string.guia_pass_3, R.string.guia_pass_4, R.string.guia_pass_5)
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(stringResource(R.string.guia_pass_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pasos.forEachIndexed { i, p ->
                    Row {
                        Text("${i + 1}.", fontWeight = FontWeight.Bold, color = Dorado, modifier = Modifier.width(22.dp))
                        Text(stringResource(p), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(stringResource(R.string.guia_pass_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text(stringResource(R.string.cerrar)) } },
    )
}

/** Destinos frecuentes de visitantes para elegir con un toque (si existen en los datos). */
private val DESTINOS_RAPIDOS = listOf(
    "Estadio Metropolitano" to Icons.Filled.SportsSoccer,
    "Gran Malecón del Río" to Icons.Filled.Waves,
    "Museo del Caribe · Parque Cultural del Caribe" to Icons.Filled.Museum,
    "Ventana al Mundo" to Icons.Filled.Landscape,
)

/** Inicio: destinos con un toque, "Mi hotel" y atajos a agua, tarjeta y paradas. */
@Composable
private fun InicioRapido(
    estado: EstadoUi,
    alElegir: (Destino) -> Unit,
    alBuscar: () -> Unit,
    alAbrirExplorar: (Capa) -> Unit,
) {
    val red = estado.red ?: return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.inicio_rapido), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = alBuscar,
                label = { Text(stringResource(R.string.mi_hotel)) },
                leadingIcon = { Icon(Icons.Filled.Hotel, contentDescription = null, tint = ColorRumbo) },
            )
            DESTINOS_RAPIDOS.forEach { (nombre, icono) ->
                red.destinos.firstOrNull { it.nombre == nombre }?.let { d ->
                    AssistChip(
                        onClick = { alElegir(d) },
                        label = { Text(d.nombre.substringBefore(" · ")) },
                        leadingIcon = { Icon(icono, contentDescription = null, tint = ColorRumbo) },
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Atajo(stringResource(R.string.atajo_agua), Icons.Filled.WaterDrop, ColorAgua, Modifier.weight(1f)) { alAbrirExplorar(Capa.AGUA) }
            Atajo(stringResource(R.string.atajo_tarjeta), Icons.Filled.CreditCard, Dorado, Modifier.weight(1f)) { alAbrirExplorar(Capa.TARJETAS) }
            Atajo(stringResource(R.string.atajo_paradas), Icons.Filled.DirectionsBus, ColorEncuentro, Modifier.weight(1f)) { alAbrirExplorar(Capa.PARADAS) }
        }
    }
}

@Composable
private fun Atajo(texto: String, icono: ImageVector, color: Color, modifier: Modifier, alTocar: () -> Unit) {
    Card(
        onClick = alTocar,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.14f)),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(4.dp))
            Text(texto, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

/** Por qué moverse en Transmetro en vez de carro particular. */
@Composable
private fun PorQueTransmetro() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.por_que_titulo), style = MaterialTheme.typography.titleMedium)
            listOf(
                Icons.Filled.DirectionsBus to R.string.por_que_carril,
                Icons.Filled.LocalParking to R.string.por_que_parqueo,
                Icons.Filled.Park to R.string.por_que_paradas,
                Icons.Filled.CreditCard to R.string.por_que_tarjeta,
            ).forEach { (icono, texto) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icono, contentDescription = null, tint = ColorRumbo, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(texto), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Ventajas de ir en bus y puntos Encuentro (Paradas Áurea) a lo largo del viaje. */
@Composable
private fun BeneficioViaje(o: Opcion, red: Red?) {
    val enCamino = remember(o, red) {
        val paradas = o.buses.flatMap { listOf(it.sube) + it.paradasIntermedias + listOf(it.baja) }.map { it.estacion.pos }
        red?.encuentro.orEmpty()
            .filter { p -> paradas.any { Geo.distancia(it, p.pos) < 200.0 } }
            .distinctBy { it.codigo }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ColorEncuentro.copy(alpha = 0.12f)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DirectionsBus, contentDescription = null, tint = ColorEncuentro)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.beneficio_carro), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(R.string.beneficio_texto), style = MaterialTheme.typography.bodySmall)
            if (enCamino.isNotEmpty()) {
                Text(stringResource(R.string.beneficio_en_camino), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                enCamino.take(4).forEach { p ->
                    Text("• ${p.nombre}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
