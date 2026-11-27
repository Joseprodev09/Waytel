package co.baq360.waytel.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R
import co.baq360.waytel.data.AccionJson
import co.baq360.waytel.data.AvisoJson
import co.baq360.waytel.data.Escenario
import co.baq360.waytel.data.EstadoAccion
import co.baq360.waytel.data.Fuente
import co.baq360.waytel.data.Sentido
import co.baq360.waytel.data.Simulador
import java.text.NumberFormat
import java.time.LocalDate

/* Áurea Pulso · modo Gestión: simulador ida/retorno, tablero de acciones y contingencias. */

private fun n(v: Int): String = NumberFormat.getIntegerInstance().format(v)

/* ---------------------------------- Simulador ---------------------------------- */

/** Parámetros del simulador (los guarda la pantalla de gestión). */
data class ParametrosSimulador(
    val escenario: Escenario = Escenario.EVENTO_MAYOR,
    val sentido: Sentido = Sentido.IDA,
    val porcentaje: Int = 65,
    val rotaciones: Int = 2,
)

fun LazyListScope.tabSimulador(
    p: ParametrosSimulador,
    alCambiar: (ParametrosSimulador) -> Unit,
    alEnviar: (List<AccionJson>) -> Unit,
) {
    val r = Simulador.simular(p.escenario, p.sentido, p.porcentaje, p.rotaciones)
    val otro = Simulador.simular(p.escenario, if (p.sentido == Sentido.IDA) Sentido.RETORNO else Sentido.IDA, p.porcentaje, p.rotaciones)

    item {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.sim_titulo), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.sim_escenario), style = MaterialTheme.typography.labelMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Escenario.entries.forEach { e ->
                        FilterChip(selected = p.escenario == e, onClick = { alCambiar(p.copy(escenario = e)) }, label = { Text(nombreEscenario(e)) })
                    }
                }
                Text(stringResource(R.string.sim_sentido), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = p.sentido == Sentido.IDA, onClick = { alCambiar(p.copy(sentido = Sentido.IDA)) }, label = { Text(stringResource(R.string.sim_ida)) })
                    FilterChip(selected = p.sentido == Sentido.RETORNO, onClick = { alCambiar(p.copy(sentido = Sentido.RETORNO)) }, label = { Text(stringResource(R.string.sim_retorno)) })
                }
                Text(stringResource(R.string.sim_colectivo, p.porcentaje), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = p.porcentaje.toFloat(),
                    onValueChange = { alCambiar(p.copy(porcentaje = (it / 5).toInt() * 5)) },
                    valueRange = 30f..90f,
                    steps = 11,
                )
                Text(stringResource(R.string.sim_rotaciones), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..4).forEach { k ->
                        FilterChip(selected = p.rotaciones == k, onClick = { alCambiar(p.copy(rotaciones = k)) }, label = { Text("$k") })
                    }
                }
            }
        }
    }

    // Las 4 tarjetas de resultado.
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Resultado(stringResource(R.string.sim_demanda), n(r.demanda), stringResource(R.string.sim_demanda_nota, n(r.escenario.asistentes)), ColorRumbo, Modifier.weight(1f))
            Resultado(stringResource(R.string.sim_oferta), n(r.ofertaLibre), stringResource(R.string.sim_oferta_nota, n(r.reservaResidente)), ColorEncuentro, Modifier.weight(1f))
        }
    }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Resultado(
                stringResource(R.string.sim_deficit), n(r.deficit),
                if (r.deficit == 0) stringResource(R.string.sim_sin_deficit) else stringResource(R.string.sim_deficit_nota),
                if (r.deficit == 0) VerdeOk else ColorContingencia, Modifier.weight(1f),
            )
            Resultado(
                stringResource(R.string.sim_refuerzo), stringResource(R.string.sim_viajes, n(r.viajes)),
                stringResource(R.string.sim_unidades, n(r.unidades), Simulador.PLAZAS_POR_VIAJE),
                Dorado, Modifier.weight(1f),
            )
        }
    }
    item {
        Text(
            stringResource(
                R.string.sim_comparacion,
                stringResource(if (otro.sentido == Sentido.IDA) R.string.sim_ida else R.string.sim_retorno),
                n(otro.deficit),
                n(otro.viajes),
            ),
            style = MaterialTheme.typography.bodySmall,
        )
    }
    item {
        Text(stringResource(R.string.sim_formula), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    item {
        Button(
            onClick = { alEnviar(Simulador.accionesSugeridas(r)) },
            enabled = r.deficit > 0,
            colors = ButtonDefaults.buttonColors(containerColor = ColorPulso, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.sim_enviar)) }
    }
}

@Composable
private fun Resultado(titulo: String, valor: String, nota: String, color: Color, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
            Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(nota, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun nombreEscenario(e: Escenario): String = stringResource(
    when (e) {
        Escenario.COTIDIANO -> R.string.esc_cotidiano
        Escenario.CARNAVAL_CONCIERTO -> R.string.esc_concierto
        Escenario.PARTIDO -> R.string.esc_partido
        Escenario.EVENTO_MAYOR -> R.string.esc_mayor
    },
)

/* ------------------------------- Tablero de acciones ------------------------------- */

fun LazyListScope.tabAcciones(acciones: List<AccionJson>, alAvanzar: (String) -> Unit, alBorrar: () -> Unit) {
    if (acciones.isEmpty()) {
        item { Text(stringResource(R.string.acc_vacio), style = MaterialTheme.typography.bodyMedium) }
        return
    }
    item { Text(stringResource(R.string.acc_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    acciones.groupBy { it.sentido }.forEach { (sentido, grupo) ->
        val brecha = grupo.sumOf { it.plazas }
        val restante = Simulador.brechaRestante(brecha, grupo)
        item(key = "brecha-$sentido") {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ColorPulso.copy(alpha = 0.10f))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        stringResource(R.string.acc_brecha, stringResource(if (sentido == "ida") R.string.sim_ida else R.string.sim_retorno)),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(stringResource(R.string.acc_brecha_valor, n(restante), n(brecha)), style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(
                        progress = { if (brecha == 0) 1f else 1f - restante / brecha.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (restante == 0) VerdeOk else ColorPulso,
                    )
                }
            }
        }
        items(grupo, key = { it.id }) { a -> TarjetaAccion(a) { alAvanzar(a.id) } }
    }
    item {
        OutlinedButton(onClick = alBorrar, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.acc_borrar)) }
    }
}

@Composable
private fun TarjetaAccion(a: AccionJson, alAvanzar: () -> Unit) {
    val colorEstado = when (a.estado) {
        EstadoAccion.PENDIENTE -> Color(0xFF757575)
        EstadoAccion.APROBADA -> ColorRumbo
        EstadoAccion.RECURSO_CONFIRMADO -> Dorado
        EstadoAccion.VERIFICADA -> VerdeOk
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nombreAccion(a.tipo), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(a.corredor, fontWeight = FontWeight.Bold, color = ColorPulso)
            }
            Text(stringResource(R.string.acc_responsable, a.responsable), style = MaterialTheme.typography.bodySmall)
            if (a.plazas > 0) {
                Text(
                    if (a.buses > 0) stringResource(R.string.acc_plazas_buses, n(a.plazas), a.buses) else stringResource(R.string.acc_plazas, n(a.plazas)),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("● " + nombreEstado(a.estado), color = colorEstado, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.weight(1f))
                if (a.estado != EstadoAccion.VERIFICADA) {
                    OutlinedButton(onClick = alAvanzar) { Text("→ " + nombreEstado(a.estado.siguiente())) }
                }
            }
        }
    }
}

@Composable
private fun nombreAccion(tipo: String): String = stringResource(
    when (tipo) {
        "lanzaderas" -> R.string.accion_lanzaderas
        "park_ride" -> R.string.accion_park_ride
        "refuerzo" -> R.string.accion_refuerzo
        else -> R.string.accion_encuentro
    },
)

@Composable
private fun nombreEstado(e: EstadoAccion): String = stringResource(
    when (e) {
        EstadoAccion.PENDIENTE -> R.string.estado_pendiente
        EstadoAccion.APROBADA -> R.string.estado_aprobada
        EstadoAccion.RECURSO_CONFIRMADO -> R.string.estado_recurso
        EstadoAccion.VERIFICADA -> R.string.estado_verificada
    },
)

/* ----------------------------- Evento y contingencias ----------------------------- */

/** Tipos de contingencia por corredor. */
private val TIPOS_CONTINGENCIA = listOf("arroyo", "cierre")

/** Ruta alterna (simulada) de cada corredor, en español e inglés. */
private val RUTA_ALTERNA = mapOf(
    "B01" to mapOf(
        "es" to "Ruta alterna: troncal R1 hasta el Portal de Soledad y conexión al aeropuerto por la Calle 30.",
        "en" to "Alternate route: R1 trunk line to Portal de Soledad, then to the airport along Calle 30.",
    ),
    "B02" to mapOf(
        "es" to "Ruta alterna: B1 hasta la estación Joaquín Barrios Polo y lanzadera por la Circunvalar al Estadio.",
        "en" to "Alternate route: B1 to Joaquín Barrios Polo station and shuttle along the Circunvalar to the stadium.",
    ),
    "B03" to mapOf(
        "es" to "Ruta alterna: troncales R1 y B1 por la Olaya Herrera; al Malecón por la Vía 40 con la ruta GM.",
        "en" to "Alternate route: R1 and B1 trunk lines on Olaya Herrera; to the riverfront along Vía 40 on route GM.",
    ),
    "B04" to mapOf(
        "es" to "Ruta alterna: ruta VM por la Vía 40. El tren de Puerto Mocho se suspende mientras dure la contingencia.",
        "en" to "Alternate route: VM route along Vía 40. The Puerto Mocho train is suspended during the contingency.",
    ),
    "B05" to mapOf(
        "es" to "Ruta alterna: Park & Ride Circunvalar – Cordialidad y conexión a la troncal Murillo.",
        "en" to "Alternate route: Circunvalar – Cordialidad Park & Ride and connection to the Murillo trunk line.",
    ),
)

private fun avisoContingencia(corredor: String, nombre: Map<String, String>, tipo: String): AvisoJson {
    val es = if (tipo == "arroyo") "arroyo / lluvia fuerte" else "cierre vial"
    val en = if (tipo == "arroyo") "flash flood / heavy rain" else "road closure"
    val alterna = RUTA_ALTERNA[corredor].orEmpty()
    return AvisoJson(
        id = "CONT-$corredor-$tipo",
        tipo = if (tipo == "arroyo") "clima" else "restriccion",
        fuente = "simulado",
        titulo = mapOf("es" to "Contingencia $corredor · ${nombre["es"] ?: ""}: $es", "en" to "Contingency $corredor · ${nombre["en"] ?: nombre["es"] ?: ""}: $en"),
        texto = mapOf(
            "es" to "Evita las vías del corredor $corredor. ${alterna["es"] ?: ""}",
            "en" to "Avoid corridor $corredor streets. ${alterna["en"] ?: ""}",
        ),
        fecha = LocalDate.now().toString(),
    )
}

private fun avisoEvento(): AvisoJson = AvisoJson(
    id = "EVENTO-ACTIVO",
    tipo = "evento",
    fuente = "simulado",
    titulo = mapOf("es" to "Evento activo: lanzaderas y puntos de articulación", "en" to "Event in progress: shuttles and connection points"),
    texto = mapOf(
        "es" to "Hay lanzaderas desde Joe Arroyo, Plaza de la Paz, Gran Malecón y el Park & Ride de la Circunvalar. Míralas en Explorar › Evento.",
        "en" to "Shuttles run from Joe Arroyo, Plaza de la Paz, Gran Malecón and the Circunvalar Park & Ride. See them in Explore › Event.",
    ),
    fecha = LocalDate.now().toString(),
)

fun LazyListScope.tabContingencias(
    estado: EstadoUi,
    alEvento: (Boolean, AvisoJson?) -> Unit,
    alContingencia: (corredor: String, tipo: String, aviso: AvisoJson) -> Unit,
) {
    val activos = estado.avisosAdmin.map { it.id }.toSet()
    item {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = ColorEvento.copy(alpha = 0.10f))) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.evento_titulo), fontWeight = FontWeight.Bold, color = ColorEvento)
                    Text(stringResource(R.string.evento_texto), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.width(8.dp))
                Switch(checked = estado.eventoActivo, onCheckedChange = { alEvento(it, if (it) avisoEvento() else null) })
            }
        }
    }
    item {
        Text(stringResource(R.string.cont_titulo), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    item {
        Text(stringResource(R.string.cont_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    items(estado.red?.corredores.orEmpty(), key = { it.codigo }) { c ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CodigoCorredor(c)
                    Spacer(Modifier.width(8.dp))
                    Text(c.nombre.enIdioma(idioma()) ?: c.codigo, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (c.codigo in estado.corredoresEnContingencia) Text("⚠", color = ColorContingencia, fontWeight = FontWeight.Bold)
                }
                TIPOS_CONTINGENCIA.forEach { tipo ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(if (tipo == "arroyo") R.string.cont_arroyo else R.string.cont_cierre),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = "CONT-${c.codigo}-$tipo" in activos,
                            onCheckedChange = { alContingencia(c.codigo, tipo, avisoContingencia(c.codigo, c.nombre, tipo)) },
                        )
                    }
                }
                Text(RUTA_ALTERNA[c.codigo]?.enIdioma(idioma()) ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    item { FuenteChip(Fuente.SIMULADO) }
}
