package co.baq360.waytel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R
import co.baq360.waytel.data.AjusteElemento
import co.baq360.waytel.data.AvisoJson
import co.baq360.waytel.data.Categoria
import co.baq360.waytel.data.ESTADO_FUERA
import co.baq360.waytel.data.EscenarioEvento
import co.baq360.waytel.data.EstadoIntervencion
import co.baq360.waytel.data.Fuente
import co.baq360.waytel.data.Gestion
import co.baq360.waytel.data.Geo
import co.baq360.waytel.data.Intervencion
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Red
import co.baq360.waytel.data.ResultadoServicio
import co.baq360.waytel.data.Semaforo
import co.baq360.waytel.data.Servicios
import co.baq360.waytel.data.Simulador
import co.baq360.waytel.data.Territorio
import co.baq360.waytel.data.TipoDestino
import java.text.NumberFormat
import java.time.LocalDate

/* BAQ Pulso · los 4 módulos: Panel general, Simulador urbano, Gestión de soluciones y Gestión territorial. */

private fun n(v: Double, decimales: Int = 0): String =
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = decimales; minimumFractionDigits = 0 }.format(v)

/* ---------------------------------- Semáforo ---------------------------------- */

/** Colores de disponibilidad (distintos de los colores de los corredores; siempre con texto). */
val SemVerde = Color(0xFF2E7D32)
val SemAmarillo = Color(0xFFF9A825)
val SemRojo = Color(0xFFC62828)
val SemGris = Color(0xFF8A8F98)

fun colorSemaforo(s: Semaforo): Color = when (s) {
    Semaforo.VERDE -> SemVerde
    Semaforo.AMARILLO -> SemAmarillo
    Semaforo.ROJO -> SemRojo
    Semaforo.GRIS -> SemGris
}

@Composable
fun textoSemaforo(s: Semaforo): String = stringResource(
    when (s) {
        Semaforo.VERDE -> R.string.sem_verde
        Semaforo.AMARILLO -> R.string.sem_amarillo
        Semaforo.ROJO -> R.string.sem_rojo
        Semaforo.GRIS -> R.string.sem_gris
    },
)

@Composable
fun PuntoEstado(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun nombreServicio(clave: String): String = stringResource(
    when (clave) {
        "transporte_ida" -> R.string.serv_transporte_ida
        "transporte_retorno" -> R.string.serv_transporte_retorno
        "alojamiento" -> R.string.serv_alojamiento
        "agua" -> R.string.serv_agua
        "residuos" -> R.string.serv_residuos
        else -> R.string.serv_otro
    },
)

/** "42.250 plazas" en el idioma de la app. */
@Composable
private fun cantidad(v: Double?, r: ResultadoServicio): String =
    if (v == null) stringResource(R.string.sin_dato) else "${n(v, r.servicio.decimales)} ${r.servicio.unidad.enIdioma(idioma()) ?: ""}"

@Composable
private fun Seccion(titulo: String, nota: String? = null) {
    Column {
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        if (nota != null) Text(nota, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/* ---------------------------------- 1. Panel general ---------------------------------- */

fun LazyListScope.tabPanel(estado: EstadoUi, alSeleccionar: (String) -> Unit, alIr: (PestanaGestion) -> Unit) {
    val e = estado.escenario ?: return
    val resultados = Simulador.evaluarTodo(e, estado.umbral)
    val conDeficit = resultados.filter { (it.deficit ?: 0.0) > 0 }
    val interv = estado.intervenciones.filter { it.escenarioId == e.id }
    val pendientes = interv.count { it.estado != EstadoIntervencion.VERIFICADA }
    val red = estado.red
    val fuera = red?.let { r ->
        r.encuentro.count { it.estado == ESTADO_FUERA } + r.destinos.count { it.estado == ESTADO_FUERA } +
            r.comercios.count { it.estado == ESTADO_FUERA } + r.senales.count { it.estado == ESTADO_FUERA }
    } ?: 0
    val contingencias = estado.corredoresEnContingencia.size
    val reportes = estado.reportes.count { it.estado == "pendiente" }
    val suspendidas = red?.rutasSuspendidas?.size ?: 0

    item { EscenarioChips(estado, alSeleccionar) }
    item {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(e.nombre, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.panel_evento, e.fechaInicio, e.dias, n(e.asistentes.toDouble())), style = MaterialTheme.typography.bodyMedium)
                FuenteChip(Fuente.de(e.fuente))
            }
        }
    }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Indicador(stringResource(R.string.panel_deficit), conDeficit.size.toString(), if (conDeficit.isEmpty()) SemVerde else SemRojo, Modifier.weight(1f)) { alIr(PestanaGestion.SOLUCIONES) }
            Indicador(stringResource(R.string.panel_pendientes), pendientes.toString(), if (pendientes == 0) SemVerde else SemAmarillo, Modifier.weight(1f)) { alIr(PestanaGestion.SOLUCIONES) }
            Indicador(stringResource(R.string.panel_incidencias), (fuera + contingencias + reportes + suspendidas).toString(), if (fuera + contingencias + reportes + suspendidas == 0) SemVerde else SemRojo, Modifier.weight(1f)) { alIr(PestanaGestion.TERRITORIO) }
        }
    }
    item { Seccion(stringResource(R.string.panel_servicios), stringResource(R.string.panel_servicios_nota, estado.umbral)) }
    items(resultados, key = { "panel-${it.servicio.clave}" }) { r -> FilaServicio(r) }
    item {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.panel_incidencias), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.panel_inc_contingencias, contingencias), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.panel_inc_fuera, fuera), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.panel_inc_rutas, suspendidas), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.panel_inc_reportes, reportes), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    item {
        Text(stringResource(R.string.flujo_pulso), style = MaterialTheme.typography.labelLarge, color = ColorPulso, fontWeight = FontWeight.Bold)
    }
    item { Text(stringResource(R.string.datos_hipoteticos), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun Indicador(titulo: String, valor: String, color: Color, modifier: Modifier, alTocar: () -> Unit) {
    Card(onClick = alTocar, modifier = modifier, colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))) {
        Column(Modifier.padding(12.dp)) {
            Text(valor, style = MaterialTheme.typography.headlineSmall, color = color)
            Text(titulo, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Demanda frente a capacidad libre, con barra sencilla y semáforo. */
@Composable
private fun FilaServicio(r: ResultadoServicio) {
    val color = colorSemaforo(r.semaforo)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nombreServicio(r.servicio.clave), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                PuntoEstado(color, textoSemaforo(r.semaforo))
            }
            LinearProgressIndicator(
                progress = { r.libre?.let { if (it <= 0) 1f else (r.demanda / it).toFloat().coerceIn(0f, 1f) } ?: 0f },
                modifier = Modifier.fillMaxWidth(),
                color = color,
            )
            Text(stringResource(R.string.serv_demanda_libre, cantidad(r.demanda, r), cantidad(r.libre, r)), style = MaterialTheme.typography.bodySmall)
            if ((r.deficit ?: 0.0) > 0) {
                Text(stringResource(R.string.serv_deficit, cantidad(r.deficit, r)), style = MaterialTheme.typography.bodySmall, color = SemRojo, fontWeight = FontWeight.Bold)
            }
            if (r.viajes != null && r.viajes > 0) {
                Text(stringResource(R.string.serv_viajes, r.viajes, r.unidades ?: 0), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun EscenarioChips(estado: EstadoUi, alSeleccionar: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        estado.escenarios.forEach { e ->
            FilterChip(selected = estado.escenario?.id == e.id, onClick = { alSeleccionar(e.id) }, label = { Text(e.nombre) })
        }
    }
}

/* ---------------------------------- 2. Simulador urbano ---------------------------------- */

fun LazyListScope.tabSimulador(
    estado: EstadoUi,
    alSeleccionar: (String) -> Unit,
    alGuardar: (EscenarioEvento) -> Unit,
    alDuplicar: (String) -> Unit,
    alBorrar: (String) -> Unit,
    alUmbral: (Int) -> Unit,
    alCrearIntervencion: (ResultadoServicio) -> Unit,
    comparar: String?,
    alComparar: (String?) -> Unit,
) {
    val e = estado.escenario ?: return
    item { EscenarioChips(estado, alSeleccionar) }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { alDuplicar("${e.nombre} (2)") }) { Text(stringResource(R.string.sim_nuevo)) }
            if (estado.escenarios.size > 1) OutlinedButton(onClick = { alBorrar(e.id) }) { Text(stringResource(R.string.sim_borrar)) }
        }
    }
    item(key = "form-${e.id}") { FormularioEscenario(e, alGuardar) }
    item { Seccion(stringResource(R.string.sim_resultados), stringResource(R.string.sim_resultados_nota)) }
    val resultados = Simulador.evaluarTodo(e, estado.umbral)
    items(resultados, key = { "sim-${it.servicio.clave}" }) { r ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilaServicio(r)
            if ((r.deficit ?: 0.0) > 0) {
                TextButton(onClick = { alCrearIntervencion(r) }) { Text(stringResource(R.string.sim_crear_intervencion)) }
            }
        }
    }
    item {
        Text(
            stringResource(R.string.sim_distinciones, n(e.huespedes.toDouble()), e.visitantesAcumulados?.let { n(it.toDouble()) } ?: stringResource(R.string.sin_dato)),
            style = MaterialTheme.typography.bodySmall,
        )
    }
    item { Text(stringResource(R.string.sim_formula), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    // Umbral del semáforo (configurable).
    item {
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.sim_umbral, estado.umbral), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { alUmbral(estado.umbral - 5) }) { Text("−5") }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(onClick = { alUmbral(estado.umbral + 5) }) { Text("+5") }
            }
        }
    }
    // Comparar escenarios.
    if (estado.escenarios.size > 1) {
        item { Seccion(stringResource(R.string.sim_comparar)) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                estado.escenarios.filter { it.id != e.id }.forEach { o ->
                    FilterChip(selected = comparar == o.id, onClick = { alComparar(if (comparar == o.id) null else o.id) }, label = { Text(o.nombre) })
                }
            }
        }
        estado.escenarios.firstOrNull { it.id == comparar && it.id != e.id }?.let { o ->
            val otros = Simulador.evaluarTodo(o, estado.umbral).associateBy { it.servicio.clave }
            items(resultados, key = { "cmp-${it.servicio.clave}" }) { r ->
                val r2 = otros[r.servicio.clave]
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text(nombreServicio(r.servicio.clave), modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text(cantidad(r.deficit, r), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = colorSemaforo(r.semaforo))
                    Text(r2?.let { cantidad(it.deficit, it) } ?: "—", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = r2?.let { colorSemaforo(it.semaforo) } ?: SemGris)
                }
            }
            item { Text(stringResource(R.string.sim_comparar_nota, e.nombre, o.nombre), style = MaterialTheme.typography.labelSmall) }
        }
    }
}

/** Campo numérico: guarda en cuanto el número es válido, así los resultados se actualizan solos. */
@Composable
private fun CampoNumero(etiqueta: String, valor: Double?, modifier: Modifier = Modifier, permitirVacio: Boolean = false, alCambiar: (Double?) -> Unit) {
    var texto by remember(etiqueta) { mutableStateOf(valor?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "") }
    val numero = texto.replace(',', '.').toDoubleOrNull()
    val error = (numero == null && !(permitirVacio && texto.isBlank())) || (numero != null && numero < 0)
    OutlinedTextField(
        value = texto,
        onValueChange = {
            texto = it
            val v = it.replace(',', '.').toDoubleOrNull()
            if (v != null && v >= 0) alCambiar(v) else if (permitirVacio && it.isBlank()) alCambiar(null)
        },
        label = { Text(etiqueta) },
        singleLine = true,
        isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun FormularioEscenario(e: EscenarioEvento, alGuardar: (EscenarioEvento) -> Unit) {
    var nombre by remember(e.id) { mutableStateOf(e.nombre) }
    var fecha by remember(e.id) { mutableStateOf(e.fechaInicio) }
    val fechaValida = runCatching { LocalDate.parse(fecha) }.isSuccess
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.sim_parametros), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(nombre, { nombre = it; if (it.isNotBlank()) alGuardar(e.copy(nombre = it.trim())) }, label = { Text(stringResource(R.string.sim_nombre)) }, singleLine = true, isError = nombre.isBlank(), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    fecha,
                    { fecha = it; if (runCatching { LocalDate.parse(it) }.isSuccess) alGuardar(e.copy(fechaInicio = it)) },
                    label = { Text(stringResource(R.string.sim_fecha)) }, singleLine = true, isError = !fechaValida, modifier = Modifier.weight(1.4f),
                )
                CampoNumero(stringResource(R.string.sim_dias), e.dias.toDouble(), Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(dias = v.toInt().coerceAtLeast(1))) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoNumero(stringResource(R.string.sim_asistentes), e.asistentes.toDouble(), Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(asistentes = v.toInt())) } }
                CampoNumero(stringResource(R.string.sim_acumulados), e.visitantesAcumulados?.toDouble(), Modifier.weight(1f), permitirVacio = true) { alGuardar(e.copy(visitantesAcumulados = it?.toInt())) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoNumero(stringResource(R.string.sim_pct_colectivo), e.porcentajeColectivo.toDouble(), Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(porcentajeColectivo = v.toInt().coerceIn(0, 100))) } }
                CampoNumero(stringResource(R.string.sim_por_viaje), e.pasajerosPorViaje.toDouble(), Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(pasajerosPorViaje = v.toInt().coerceAtLeast(1))) } }
                CampoNumero(stringResource(R.string.sim_rotaciones), e.rotaciones.toDouble(), Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(rotaciones = v.toInt().coerceAtLeast(1))) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoNumero(stringResource(R.string.sim_huespedes), e.huespedes.toDouble(), Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(huespedes = v.toInt())) } }
                CampoNumero(stringResource(R.string.sim_por_habitacion), e.personasPorHabitacion, Modifier.weight(1f)) { it?.let { v -> if (v > 0) alGuardar(e.copy(personasPorHabitacion = v)) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoNumero(stringResource(R.string.sim_litros), e.litrosPorPersona, Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(litrosPorPersona = v)) } }
                CampoNumero(stringResource(R.string.sim_kg), e.kgResiduosPorPersona, Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(kgResiduosPorPersona = v)) } }
            }
            HorizontalDivider()
            Text(stringResource(R.string.sim_capacidades), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.sim_capacidades_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Servicios.TODOS.forEach { s ->
                val c = e.capacidades[s.clave] ?: co.baq360.waytel.data.Capacidad()
                Text(nombreServicio(s.clave), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CampoNumero(stringResource(R.string.sim_operativa), c.operativa, Modifier.weight(1f), permitirVacio = true) { alGuardar(e.copy(capacidades = e.capacidades + (s.clave to c.copy(operativa = it)))) }
                    CampoNumero(stringResource(R.string.sim_reserva), c.reserva, Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(capacidades = e.capacidades + (s.clave to c.copy(reserva = v)))) } }
                    CampoNumero(stringResource(R.string.sim_compromisos), c.compromisos, Modifier.weight(1f)) { it?.let { v -> alGuardar(e.copy(capacidades = e.capacidades + (s.clave to c.copy(compromisos = v)))) } }
                }
            }
        }
    }
}

/* ---------------------------------- 3. Gestión de soluciones ---------------------------------- */

fun LazyListScope.tabSoluciones(
    estado: EstadoUi,
    alSeleccionar: (String) -> Unit,
    alNueva: (ResultadoServicio?) -> Unit,
    alEditar: (Intervencion) -> Unit,
    alAvanzar: (String) -> Unit,
    alComunicar: (Intervencion) -> Unit,
    alBorrar: (String) -> Unit,
) {
    val e = estado.escenario ?: return
    item { EscenarioChips(estado, alSeleccionar) }
    item { Seccion(stringResource(R.string.sol_proyeccion), stringResource(R.string.sol_proyeccion_nota)) }
    items(Servicios.TODOS, key = { "proy-${it.clave}" }) { s ->
        val p = Gestion.proyectar(e, s, estado.intervenciones, estado.umbral)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(nombreServicio(s.clave), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if ((p.actual.deficit ?: 0.0) > 0) TextButton(onClick = { alNueva(p.actual) }) { Text(stringResource(R.string.sol_nueva_corta)) }
                }
                FilaProyeccion(stringResource(R.string.sol_actual), p.actual)
                FilaProyeccion(stringResource(R.string.sol_proyectado), p.proyectado)
                FilaProyeccion(stringResource(R.string.sol_verificado), p.verificado)
            }
        }
    }
    item {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Seccion(stringResource(R.string.sol_intervenciones))
            Spacer(Modifier.weight(1f))
            Button(onClick = { alNueva(null) }, colors = ButtonDefaults.buttonColors(containerColor = ColorPulso)) { Text(stringResource(R.string.sol_nueva)) }
        }
    }
    val lista = estado.intervenciones.filter { it.escenarioId == e.id }
    if (lista.isEmpty()) item { Text(stringResource(R.string.sol_vacio), style = MaterialTheme.typography.bodyMedium) }
    items(lista, key = { it.id }) { i -> TarjetaIntervencion(i, { alEditar(i) }, { alAvanzar(i.id) }, { alComunicar(i) }, { alBorrar(i.id) }) }
}

@Composable
private fun FilaProyeccion(etiqueta: String, r: ResultadoServicio) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(etiqueta, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(
            if ((r.deficit ?: 0.0) > 0) stringResource(R.string.serv_deficit, cantidad(r.deficit, r)) else textoSemaforo(r.semaforo),
            style = MaterialTheme.typography.bodySmall,
            color = colorSemaforo(r.semaforo),
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun nombreEstadoInt(e: EstadoIntervencion): String = stringResource(
    when (e) {
        EstadoIntervencion.PENDIENTE -> R.string.int_pendiente
        EstadoIntervencion.EN_EVALUACION -> R.string.int_evaluacion
        EstadoIntervencion.APROBADA -> R.string.int_aprobada
        EstadoIntervencion.RECURSOS_CONFIRMADOS -> R.string.int_recursos
        EstadoIntervencion.VERIFICADA -> R.string.int_verificada
    },
)

@Composable
private fun TarjetaIntervencion(i: Intervencion, alEditar: () -> Unit, alAvanzar: () -> Unit, alComunicar: () -> Unit, alBorrar: () -> Unit) {
    val s = Servicios.de(i.servicio)
    val color = when (i.estado) {
        EstadoIntervencion.VERIFICADA -> SemVerde
        EstadoIntervencion.PENDIENTE -> SemGris
        else -> SemAmarillo
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nombreServicio(i.servicio), style = MaterialTheme.typography.labelMedium, color = ColorPulso, modifier = Modifier.weight(1f))
                PuntoEstado(color, nombreEstadoInt(i.estado))
            }
            Text(i.solucion, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.int_problema, i.problema), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.int_detalle, i.ubicacion, i.responsable, i.fechaLimite), style = MaterialTheme.typography.bodySmall)
            Text(
                stringResource(R.string.int_capacidad, n(i.capacidadAdicional, s?.decimales ?: 0), s?.unidad?.enIdioma(idioma()) ?: ""),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(stringResource(R.string.int_recursos_txt, i.recursos), style = MaterialTheme.typography.bodySmall)
            i.costo?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.int_costo, it), style = MaterialTheme.typography.bodySmall) }
            Text(
                if (i.evidencia.isBlank()) stringResource(R.string.int_sin_evidencia) else stringResource(R.string.int_evidencia, i.evidencia),
                style = MaterialTheme.typography.bodySmall,
                color = if (i.evidencia.isBlank()) SemGris else SemVerde,
            )
            if (i.estado == EstadoIntervencion.RECURSOS_CONFIRMADOS && i.evidencia.isBlank()) {
                Text(stringResource(R.string.int_falta_evidencia), style = MaterialTheme.typography.labelSmall, color = SemRojo)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (i.estado != EstadoIntervencion.VERIFICADA) {
                    Button(onClick = alAvanzar, enabled = Gestion.puedeAvanzar(i), colors = ButtonDefaults.buttonColors(containerColor = ColorPulso)) {
                        Text("→ " + nombreEstadoInt(i.estado.siguiente()))
                    }
                }
                OutlinedButton(onClick = alEditar) { Text(stringResource(R.string.editar)) }
                OutlinedButton(onClick = alComunicar, enabled = !i.comunicada) {
                    Text(stringResource(if (i.comunicada) R.string.int_comunicada else R.string.int_comunicar))
                }
                TextButton(onClick = alBorrar) { Text(stringResource(R.string.admin_borrar)) }
            }
        }
    }
}

/** Formulario de intervención con validación (crear o editar). */
@Composable
fun DialogoIntervencion(inicial: Intervencion, alGuardar: (Intervencion) -> Unit, alCerrar: () -> Unit) {
    var servicio by remember { mutableStateOf(inicial.servicio) }
    var problema by remember { mutableStateOf(inicial.problema) }
    var solucion by remember { mutableStateOf(inicial.solucion) }
    var ubicacion by remember { mutableStateOf(inicial.ubicacion) }
    var responsable by remember { mutableStateOf(inicial.responsable) }
    var capacidad by remember { mutableStateOf(if (inicial.capacidadAdicional > 0) n(inicial.capacidadAdicional, 1).replace(".", "").replace(",", ".") else "") }
    var recursos by remember { mutableStateOf(inicial.recursos) }
    var fecha by remember { mutableStateOf(inicial.fechaLimite) }
    var costo by remember { mutableStateOf(inicial.costo.orEmpty()) }
    var evidencia by remember { mutableStateOf(inicial.evidencia) }
    var intentado by remember { mutableStateOf(false) }
    val cap = capacidad.replace(',', '.').toDoubleOrNull()
    val fechaOk = runCatching { LocalDate.parse(fecha) }.isSuccess
    val valido = problema.isNotBlank() && solucion.isNotBlank() && ubicacion.isNotBlank() && responsable.isNotBlank() &&
        cap != null && cap >= 0 && recursos.isNotBlank() && fechaOk
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(stringResource(if (inicial.id.isBlank()) R.string.sol_nueva else R.string.editar)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Servicios.TODOS.forEach { s -> FilterChip(selected = servicio == s.clave, onClick = { servicio = s.clave }, label = { Text(nombreServicio(s.clave)) }) }
                }
                Campo(problema, { problema = it }, R.string.int_f_problema, intentado)
                Campo(solucion, { solucion = it }, R.string.int_f_solucion, intentado)
                Campo(ubicacion, { ubicacion = it }, R.string.int_f_ubicacion, intentado)
                Campo(responsable, { responsable = it }, R.string.int_f_responsable, intentado)
                OutlinedTextField(capacidad, { capacidad = it }, label = { Text(stringResource(R.string.int_f_capacidad, Servicios.de(servicio)?.unidad?.enIdioma(idioma()) ?: "")) }, singleLine = true, isError = intentado && (cap == null || cap < 0), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Campo(recursos, { recursos = it }, R.string.int_f_recursos, intentado)
                OutlinedTextField(fecha, { fecha = it }, label = { Text(stringResource(R.string.int_f_fecha)) }, singleLine = true, isError = intentado && !fechaOk)
                OutlinedTextField(costo, { costo = it }, label = { Text(stringResource(R.string.int_f_costo)) }, singleLine = true)
                OutlinedTextField(evidencia, { evidencia = it }, label = { Text(stringResource(R.string.int_f_evidencia)) }, minLines = 2)
                if (intentado && !valido) Text(stringResource(R.string.form_incompleto), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                intentado = true
                if (valido) {
                    alGuardar(
                        inicial.copy(
                            servicio = servicio, problema = problema.trim(), solucion = solucion.trim(), ubicacion = ubicacion.trim(),
                            responsable = responsable.trim(), capacidadAdicional = cap!!, recursos = recursos.trim(), fechaLimite = fecha,
                            costo = costo.trim().ifBlank { null }, evidencia = evidencia.trim(),
                        ),
                    )
                }
            }) { Text(stringResource(R.string.guardar)) }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text(stringResource(R.string.cerrar)) } },
    )
}

@Composable
private fun Campo(valor: String, alCambiar: (String) -> Unit, etiqueta: Int, intentado: Boolean) {
    OutlinedTextField(valor, alCambiar, label = { Text(stringResource(etiqueta)) }, isError = intentado && valor.isBlank(), modifier = Modifier.fillMaxWidth())
}

/** Intervención nueva con problema y solución sugeridos a partir de un déficit. */
fun intervencionDesde(escenarioId: String, r: ResultadoServicio?): Intervencion {
    val clave = r?.servicio?.clave ?: "transporte_ida"
    val (problema, solucion) = Gestion.sugerencia(clave)
    return Intervencion(
        id = "", escenarioId = escenarioId, servicio = clave, problema = problema, solucion = solucion,
        ubicacion = "", responsable = "", capacidadAdicional = r?.deficit ?: 0.0, recursos = "",
        fechaLimite = LocalDate.now().plusMonths(1).toString(),
    )
}

/** Aviso público para comunicar una intervención a la ciudadanía. */
fun avisoDeIntervencion(i: Intervencion): AvisoJson = AvisoJson(
    id = "INT-${i.id}",
    tipo = if (i.servicio.startsWith("transporte")) "servicio" else "evento",
    fuente = "simulado",
    titulo = mapOf("es" to i.solucion, "en" to i.solucion),
    texto = mapOf(
        "es" to "${i.ubicacion}. Responsable: ${i.responsable}. Fecha prevista: ${i.fechaLimite}.",
        "en" to "${i.ubicacion}. Lead: ${i.responsable}. Planned date: ${i.fechaLimite}.",
    ),
    fecha = LocalDate.now().toString(),
)

/* ---------------------------------- 4. Gestión territorial ---------------------------------- */

/** Secciones del módulo territorial. */
enum class SeccionTerritorio(val titulo: Int) {
    ENCUENTRO(R.string.ter_encuentro),
    PASS(R.string.ter_pass),
    ALOJAMIENTO(R.string.ter_alojamiento),
    TURISMO(R.string.ter_turismo),
    COMERCIO(R.string.ter_comercio),
    SENAL(R.string.ter_senal),
    RUTAS(R.string.ter_rutas),
    AVISOS(R.string.ter_avisos),
}

/** Un elemento tal como se ve hoy en el portal ciudadano (con los ajustes ya aplicados). */
data class ElementoAdmin(
    val id: String,
    val categoria: Categoria,
    val nombre: String,
    val detalle: String?,
    val pos: LatLon?,
    val horario: String?,
    val servicios: List<String>?,
    val estado: String,
    val disponibilidad: String?,
    val actualizado: String?,
    val fuente: Fuente,
    val nuevo: Boolean,
    val tieneAjuste: Boolean,
) {
    /** Ajuste con los valores actuales, listo para editar. */
    fun comoAjuste(): AjusteElemento = AjusteElemento(
        id = id, categoria = categoria, nombre = nombre, lat = pos?.lat, lon = pos?.lon, horario = horario, servicios = servicios,
        estado = estado.takeIf { it != ESTADO_FUERA }, habilitado = estado != ESTADO_FUERA, disponibilidad = disponibilidad ?: "",
        detalle = detalle, nuevo = nuevo, actualizado = actualizado ?: "",
    )
}

fun elementosDe(red: Red, seccion: SeccionTerritorio, ajustes: List<AjusteElemento>): List<ElementoAdmin> {
    val ids = ajustes.associateBy { it.id }
    return when (seccion) {
        SeccionTerritorio.ENCUENTRO, SeccionTerritorio.PASS -> red.encuentro
            .filter { ("tarjeta" in it.servicios) == (seccion == SeccionTerritorio.PASS) }
            .map { ElementoAdmin(it.codigo, Categoria.ENCUENTRO, it.nombre, it.nivel, it.pos, it.horario, it.servicios, it.estado, null, it.actualizado, it.fuente, ids[it.codigo]?.nuevo == true, it.codigo in ids) }
        SeccionTerritorio.ALOJAMIENTO, SeccionTerritorio.TURISMO -> red.destinos
            .filter { (it.tipo == TipoDestino.HOTEL) == (seccion == SeccionTerritorio.ALOJAMIENTO) }
            .map {
                val id = ids.values.firstOrNull { a -> a.nuevo && a.nombre == it.nombre && a.lat == it.pos.lat }?.id ?: Territorio.idDe(it)
                ElementoAdmin(id, if (it.tipo == TipoDestino.HOTEL) Categoria.ALOJAMIENTO else Categoria.TURISMO, it.nombre, it.detalle, it.pos, it.horario, null, it.estado, it.disponibilidad, it.actualizado, it.fuente, ids[id]?.nuevo == true, id in ids)
            }
        SeccionTerritorio.COMERCIO -> red.comercios.map {
            val id = ids.values.firstOrNull { a -> a.nuevo && a.nombre == it.nombre && a.lat == it.pos.lat }?.id ?: Territorio.idDe(it)
            ElementoAdmin(id, Categoria.COMERCIO, it.nombre, it.categoria, it.pos, it.horario, null, it.estado, null, it.actualizado, it.fuente, ids[id]?.nuevo == true, id in ids)
        }
        SeccionTerritorio.SENAL -> red.senales.map {
            ElementoAdmin(it.codigo, Categoria.SENAL, it.nombre, it.corredor, it.pos, null, null, it.estado, null, it.actualizado, it.fuente, ids[it.codigo]?.nuevo == true, it.codigo in ids)
        }
        SeccionTerritorio.RUTAS -> (red.rutas + red.rutasSuspendidas).sortedBy { it.id }.map {
            val suspendida = red.rutasSuspendidas.any { s -> s.id == it.id }
            ElementoAdmin(it.id, Categoria.RUTA, it.nombre, null, null, null, null, if (suspendida) ESTADO_FUERA else "disponible", null, ids[it.id]?.actualizado, Fuente.REAL, false, it.id in ids)
        }
        SeccionTerritorio.AVISOS -> emptyList()
    }
}

fun LazyListScope.tabTerritorio(
    estado: EstadoUi,
    seccion: SeccionTerritorio,
    alSeccion: (SeccionTerritorio) -> Unit,
    alEditar: (AjusteElemento) -> Unit,
    alGuardar: (AjusteElemento) -> Unit,
    alRestaurar: (String) -> Unit,
) {
    item {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SeccionTerritorio.entries.forEach { s -> FilterChip(selected = seccion == s, onClick = { alSeccion(s) }, label = { Text(stringResource(s.titulo)) }) }
        }
    }
    if (seccion == SeccionTerritorio.AVISOS) return
    val red = estado.red ?: return
    item { Text(stringResource(R.string.ter_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    if (seccion != SeccionTerritorio.RUTAS) {
        item {
            Button(onClick = { alEditar(nuevoElemento(seccion)) }, colors = ButtonDefaults.buttonColors(containerColor = ColorPulso)) { Text(stringResource(R.string.ter_agregar)) }
        }
    }
    if (seccion == SeccionTerritorio.PASS) {
        item { Text(stringResource(R.string.ter_pass_taquillas, red.estaciones.filter { it.tarjeta != null }.distinctBy { it.id }.size), style = MaterialTheme.typography.bodySmall) }
    }
    items(elementosDe(red, seccion, estado.ajustes), key = { "ter-${it.id}" }) { el ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(el.nombre, fontWeight = FontWeight.Bold)
                        Text(
                            listOfNotNull<String>(el.detalle, el.horario?.takeIf { it.isNotBlank() }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Switch(
                        checked = el.estado != ESTADO_FUERA,
                        onCheckedChange = { activo -> alGuardar(el.comoAjuste().copy(habilitado = activo)) },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EstadoPublico(el.estado)
                    Spacer(Modifier.width(8.dp))
                    FuenteChip(el.fuente)
                }
                Text(
                    el.actualizado?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.actualizado, it) } ?: stringResource(R.string.actualizado_base),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    if (seccion != SeccionTerritorio.RUTAS) TextButton(onClick = { alEditar(el.comoAjuste()) }) { Text(stringResource(R.string.editar)) }
                    if (el.tieneAjuste) {
                        TextButton(onClick = { alRestaurar(el.id) }) { Text(stringResource(if (el.nuevo) R.string.admin_borrar else R.string.ter_restaurar)) }
                    }
                }
            }
        }
    }
}

private fun nuevoElemento(s: SeccionTerritorio): AjusteElemento {
    val centro = Geo.CENTRO
    return when (s) {
        SeccionTerritorio.PASS -> AjusteElemento("", Categoria.ENCUENTRO, "", centro.lat, centro.lon, "8:00–18:00", listOf("tarjeta", "precargada", "info"), "disponible", detalle = "esencial", nuevo = true, actualizado = "")
        SeccionTerritorio.ENCUENTRO -> AjusteElemento("", Categoria.ENCUENTRO, "", centro.lat, centro.lon, "8:00–18:00", listOf("agua", "sombra", "descanso"), "disponible", detalle = "esencial", nuevo = true, actualizado = "")
        SeccionTerritorio.ALOJAMIENTO -> AjusteElemento("", Categoria.ALOJAMIENTO, "", centro.lat, centro.lon, nuevo = true, detalle = "", actualizado = "")
        SeccionTerritorio.TURISMO -> AjusteElemento("", Categoria.TURISMO, "", centro.lat, centro.lon, nuevo = true, detalle = "plaza", actualizado = "")
        SeccionTerritorio.COMERCIO -> AjusteElemento("", Categoria.COMERCIO, "", centro.lat, centro.lon, "9:00–18:00", nuevo = true, detalle = "restaurante", actualizado = "")
        else -> AjusteElemento("", Categoria.SENAL, "", centro.lat, centro.lon, nuevo = true, detalle = "B03", actualizado = "")
    }
}

/** Estado tal como lo ve el ciudadano. */
@Composable
fun EstadoPublico(estado: String) {
    val (texto, color) = when (estado) {
        "alta_demanda" -> stringResource(R.string.estado_alta_demanda) to SemAmarillo
        "contingencia" -> stringResource(R.string.estado_contingencia) to SemRojo
        ESTADO_FUERA -> stringResource(R.string.estado_fuera) to SemGris
        else -> stringResource(R.string.estado_disponible) to SemVerde
    }
    PuntoEstado(color, texto)
}

private val SERVICIOS_PUNTO = listOf("info", "agua", "sanitarios", "sombra", "descanso", "asistencia", "tarjeta", "precargada", "residuos")
private val ESTADOS = listOf("disponible", "alta_demanda", "contingencia")
private val DISPONIBILIDADES = listOf("", "con_cupos", "pocos_cupos", "sin_cupos")

/** Editar o crear un elemento del mapa, con validación. */
@Composable
fun DialogoElemento(inicial: AjusteElemento, alGuardar: (AjusteElemento) -> Unit, alCerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial.nombre.orEmpty()) }
    var lat by remember { mutableStateOf(inicial.lat?.toString().orEmpty()) }
    var lon by remember { mutableStateOf(inicial.lon?.toString().orEmpty()) }
    var horario by remember { mutableStateOf(inicial.horario.orEmpty()) }
    var servicios by remember { mutableStateOf(inicial.servicios.orEmpty()) }
    var estadoSel by remember { mutableStateOf(inicial.estado ?: "disponible") }
    var habilitado by remember { mutableStateOf(inicial.habilitado) }
    var disponibilidad by remember { mutableStateOf(inicial.disponibilidad.orEmpty()) }
    var detalle by remember { mutableStateOf(inicial.detalle.orEmpty()) }
    var intentado by remember { mutableStateOf(false) }
    val la = lat.replace(',', '.').toDoubleOrNull()
    val lo = lon.replace(',', '.').toDoubleOrNull()
    // Coordenadas dentro del área de Barranquilla.
    val posOk = la != null && lo != null && la in 10.85..11.10 && lo in -74.95..-74.70
    val esPunto = inicial.categoria == Categoria.ENCUENTRO
    val valido = nombre.isNotBlank() && posOk && (!esPunto || servicios.isNotEmpty())
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text(stringResource(if (inicial.nuevo && inicial.id.isBlank()) R.string.ter_agregar else R.string.editar)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text(stringResource(R.string.ter_f_nombre)) }, singleLine = true, isError = intentado && nombre.isBlank(), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(lat, { lat = it }, label = { Text("Lat") }, singleLine = true, isError = intentado && !posOk, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(lon, { lon = it }, label = { Text("Lon") }, singleLine = true, isError = intentado && !posOk, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text))
                }
                if (intentado && !posOk) Text(stringResource(R.string.ter_f_pos_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                if (inicial.categoria != Categoria.SENAL) {
                    OutlinedTextField(horario, { horario = it }, label = { Text(stringResource(R.string.ter_f_horario)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (inicial.nuevo && inicial.categoria != Categoria.ENCUENTRO) {
                    OutlinedTextField(detalle, { detalle = it }, label = { Text(stringResource(R.string.ter_f_detalle)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (esPunto) {
                    Text(stringResource(R.string.ter_f_servicios), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SERVICIOS_PUNTO.forEach { sv ->
                            FilterChip(selected = sv in servicios, onClick = { servicios = if (sv in servicios) servicios - sv else servicios + sv }, label = { Text(nombreServicioPunto(sv)) })
                        }
                    }
                    if (intentado && servicios.isEmpty()) Text(stringResource(R.string.ter_f_servicios_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (inicial.categoria != Categoria.SENAL) {
                    Text(stringResource(R.string.ter_f_estado), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ESTADOS.forEach { es -> FilterChip(selected = estadoSel == es, onClick = { estadoSel = es }, label = { Text(nombreEstadoPunto(es)) }) }
                    }
                }
                if (inicial.categoria == Categoria.ALOJAMIENTO) {
                    Text(stringResource(R.string.ter_f_disponibilidad), style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DISPONIBILIDADES.forEach { d -> FilterChip(selected = disponibilidad == d, onClick = { disponibilidad = d }, label = { Text(nombreDisponibilidad(d.ifBlank { null })) }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ter_f_habilitado), modifier = Modifier.weight(1f))
                    Switch(checked = habilitado, onCheckedChange = { habilitado = it })
                }
                if (intentado && !valido) Text(stringResource(R.string.form_incompleto), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                intentado = true
                if (valido) {
                    alGuardar(
                        inicial.copy(
                            nombre = nombre.trim(), lat = la, lon = lo, horario = horario.trim().ifBlank { null },
                            servicios = if (esPunto) servicios else inicial.servicios, estado = estadoSel, habilitado = habilitado,
                            disponibilidad = if (inicial.categoria == Categoria.ALOJAMIENTO) disponibilidad else inicial.disponibilidad,
                            detalle = detalle.trim().ifBlank { inicial.detalle },
                        ),
                    )
                }
            }) { Text(stringResource(R.string.guardar)) }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text(stringResource(R.string.cerrar)) } },
    )
}

@Composable
fun nombreServicioPunto(s: String): String = stringResource(
    when (s) {
        "info" -> R.string.servicio_info
        "agua" -> R.string.servicio_agua
        "sanitarios" -> R.string.servicio_sanitarios
        "sombra" -> R.string.servicio_sombra
        "descanso" -> R.string.servicio_descanso
        "asistencia" -> R.string.servicio_asistencia
        "tarjeta" -> R.string.servicio_tarjeta
        "precargada" -> R.string.servicio_precargada
        else -> R.string.servicio_residuos
    },
)

@Composable
fun nombreEstadoPunto(e: String): String = stringResource(
    when (e) {
        "alta_demanda" -> R.string.estado_alta_demanda
        "contingencia" -> R.string.estado_contingencia
        ESTADO_FUERA -> R.string.estado_fuera
        else -> R.string.estado_disponible
    },
)

@Composable
fun nombreDisponibilidad(d: String?): String = stringResource(
    when (d) {
        "con_cupos" -> R.string.disp_con_cupos
        "pocos_cupos" -> R.string.disp_pocos
        "sin_cupos" -> R.string.disp_sin
        else -> R.string.disp_sin_reporte
    },
)

fun colorDisponibilidad(d: String?): Color = when (d) {
    "con_cupos" -> SemVerde
    "pocos_cupos" -> SemAmarillo
    "sin_cupos" -> SemRojo
    else -> SemGris
}

/* ---------------------------- Reportes ciudadanos (revisión) ---------------------------- */

fun LazyListScope.seccionReportes(estado: EstadoUi, alRevisar: (String, AvisoJson?) -> Unit) {
    item { Seccion(stringResource(R.string.rep_revision), stringResource(R.string.rep_revision_nota)) }
    val pendientes = estado.reportes.filter { it.estado == "pendiente" }
    if (pendientes.isEmpty()) item { Text(stringResource(R.string.rep_sin_pendientes), style = MaterialTheme.typography.bodyMedium) }
    items(pendientes, key = { it.id }) { r ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("${nombreCategoriaReporte(r.categoria)} · ${r.fecha}", style = MaterialTheme.typography.labelMedium, color = ColorPulso)
                Text(r.lugar, fontWeight = FontWeight.Bold)
                Text(r.descripcion, style = MaterialTheme.typography.bodySmall)
                Row {
                    Button(onClick = {
                        alRevisar(
                            r.id,
                            AvisoJson(
                                id = "REP-${r.id}", tipo = if (r.categoria == "servicio") "servicio" else "restriccion", fuente = "real",
                                titulo = mapOf("es" to "${r.lugar}: reporte verificado", "en" to "${r.lugar}: verified report"),
                                texto = mapOf("es" to r.descripcion), fecha = LocalDate.now().toString(),
                            ),
                        )
                    }, colors = ButtonDefaults.buttonColors(containerColor = ColorPulso)) { Text(stringResource(R.string.rep_publicar)) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { alRevisar(r.id, null) }) { Text(stringResource(R.string.rep_descartar)) }
                }
            }
        }
    }
}

@Composable
fun nombreCategoriaReporte(c: String): String = stringResource(
    when (c) {
        "senalizacion" -> R.string.rep_cat_senal
        "accesibilidad" -> R.string.rep_cat_acceso
        "infraestructura" -> R.string.rep_cat_infra
        else -> R.string.rep_cat_servicio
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
