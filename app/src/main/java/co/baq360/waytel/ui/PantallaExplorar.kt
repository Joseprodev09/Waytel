package co.baq360.waytel.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R
import co.baq360.waytel.data.Circuito
import co.baq360.waytel.data.Destino
import co.baq360.waytel.data.ESTADO_FUERA
import co.baq360.waytel.data.Geo
import co.baq360.waytel.data.Fuente
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.PuntoEncuentro
import co.baq360.waytel.data.Red
import co.baq360.waytel.data.rutasPorParada
import co.baq360.waytel.data.TipoDestino

/** Filtros de Explorar, por necesidad del visitante o del residente. */
enum class Capa { AGUA, BANOS, SOMBRA, INFO, PARADAS, TARJETAS, COMERCIO, TURISMO, CIRCUITOS, HOTELES, SENALES, CORREDORES, EVENTO }

/** Nombre con el que empiezan los puntos Encuentro ubicados en paradas intermedias de las rutas. */
const val PREFIJO_PARADA_AUREA = "Parada Áurea"

/** Azul agua para los puntos de hidratación. */
val ColorAgua = AzulRio

/** Un elemento de la lista y del mapa de "Explorar". */
private data class Elemento(
    val clave: String,
    val titulo: String,
    val subtitulo: String,
    val pos: LatLon,
    val fuente: Fuente,
    /** Si se puede pedir "Cómo llegar". */
    val destino: Destino?,
    /** Ficha Encuentro: nivel, estado y accesibilidad (null si no es un punto Encuentro). */
    val encuentro: PuntoEncuentro? = null,
    /** disponible, alta_demanda, contingencia o fuera_servicio */
    val estado: String = encuentro?.estado ?: "disponible",
    val actualizado: String? = encuentro?.actualizado,
    /** Ficha de alojamiento (disponibilidad reportada y conexiones). */
    val hotel: Destino? = null,
)

/**
 * Áurea Ciudad · Explorar: filtros por necesidad (agua, baños, sombra y descanso, información
 * bilingüe, tarjetas, comercio local), turismo, circuitos Rumbo Explora, hoteles, corredores y,
 * si hay un evento activo, los puntos de articulación y lanzaderas.
 */
@Composable
fun PantallaExplorar(
    estado: EstadoUi,
    capaPedida: Capa,
    alCambiarCapa: (Capa) -> Unit,
    alIr: (Destino) -> Unit,
    modifier: Modifier = Modifier,
) {
    val red = estado.red
    // Elemento tocado en la lista: el mapa se acerca a él.
    var foco by remember { mutableStateOf<LatLon?>(null) }
    var circuitoFoco by rememberSaveable { mutableStateOf<String?>(null) }
    val lang = idioma()
    // Si el administrador apaga el evento, se vuelve a un filtro disponible.
    val capa = if (capaPedida == Capa.EVENTO && !estado.eventoActivo) Capa.AGUA else capaPedida
    val capas = Capa.entries.filter { it != Capa.EVENTO || estado.eventoActivo }

    val nombresServicio = mapOf(
        "info" to stringResource(R.string.servicio_info),
        "agua" to stringResource(R.string.servicio_agua),
        "sanitarios" to stringResource(R.string.servicio_sanitarios),
        "sombra" to stringResource(R.string.servicio_sombra),
        "descanso" to stringResource(R.string.servicio_descanso),
        "asistencia" to stringResource(R.string.servicio_asistencia),
        "tarjeta" to stringResource(R.string.servicio_tarjeta),
        "precargada" to stringResource(R.string.servicio_precargada),
        "residuos" to stringResource(R.string.servicio_residuos),
    )
    val nombresTipoLugar = listOf(
        "malecon", "museo", "monumento", "plaza", "parque", "iglesia", "teatro", "estadio",
        "zoo", "historico", "naturaleza", "mirador", "barrio", "eventos", "comercio",
    ).associateWith { nombreTipoLugar(it) }
    val lugarTexto = stringResource(R.string.tipo_lugar)
    val hotelTexto = stringResource(R.string.hotel)
    val taquillaTexto = stringResource(R.string.taquilla)
    val rutasTexto = stringResource(R.string.rutas_que_pasan)
    val circuitoTexto = stringResource(R.string.circuito)
    val senalTexto = stringResource(R.string.senal_descripcion)
    val aproxTexto = stringResource(R.string.ubicacion_aproximada)
    val nombresArticulacion = mapOf(
        "lanzadera" to stringResource(R.string.articulacion_lanzadera),
        "retorno" to stringResource(R.string.articulacion_retorno),
        "park_ride" to stringResource(R.string.articulacion_park_ride),
    )

    fun encuentro(filtro: (PuntoEncuentro) -> Boolean): List<Elemento> = red?.encuentro.orEmpty().filter(filtro).map { p ->
        Elemento(
            p.codigo, p.nombre,
            "${p.horario}\n" + p.servicios.joinToString(" · ") { nombresServicio[it] ?: it },
            p.pos, p.fuente, Destino(p.nombre, p.pos, TipoDestino.ENCUENTRO, null, p.fuente), p,
        )
    }

    val elementos: List<Elemento> = when {
        red == null -> emptyList()
        capa == Capa.AGUA -> encuentro { "agua" in it.servicios }
        capa == Capa.BANOS -> encuentro { "sanitarios" in it.servicios }
        capa == Capa.SOMBRA -> encuentro { "sombra" in it.servicios || "descanso" in it.servicios }
        capa == Capa.INFO -> encuentro { "info" in it.servicios }
        // Tarjetas: taquillas reales de las estaciones + quioscos de tarjeta precargada (simulados).
        capa == Capa.TARJETAS -> encuentro { "tarjeta" in it.servicios } +
            red.estaciones.filter { it.tarjeta != null }.distinctBy { it.id }.map { e ->
                Elemento(
                    "est-${e.id}", "$taquillaTexto · ${e.nombre}", nombresServicio["tarjeta"] ?: "",
                    e.pos, e.fuente, Destino(e.nombre, e.pos, TipoDestino.LUGAR, null, e.fuente),
                )
            }
        // Paradas de todas las rutas, con las rutas que pasan por cada una.
        capa == Capa.PARADAS -> {
            val porParada = red.rutasPorParada()
            red.estaciones.filter { it.id in porParada }.distinctBy { it.id }.map { e ->
                val rutas = porParada[e.id].orEmpty().joinToString(" · ") { it.id }
                Elemento(
                    "par-${e.id}", e.nombre,
                    "$rutasTexto: $rutas" + if (e.esAproximada) " · $aproxTexto" else "",
                    e.pos, e.fuente, Destino(e.nombre, e.pos, TipoDestino.LUGAR, null, e.fuente),
                )
            }
        }
        // Comercios, restaurantes y artesanos, con el circuito turístico al que pertenecen.
        capa == Capa.COMERCIO -> red.comercios.map { c ->
            val circuito = red.circuitos.firstOrNull { it.id == c.circuito }?.nombre?.enIdioma(lang)
            val sub = listOfNotNull(
                c.descripcion.enIdioma(lang) ?: c.categoria,
                c.horario?.let { "🕗 $it" },
                circuito?.let { "$circuitoTexto: $it" },
            ).joinToString("\n")
            Elemento(c.nombre, c.nombre, sub, c.pos, c.fuente, Destino(c.nombre, c.pos, TipoDestino.COMERCIO, c.categoria, c.fuente), estado = c.estado, actualizado = c.actualizado)
        }
        capa == Capa.SENALES -> red.senales.map { x ->
            Elemento(x.codigo, x.nombre, senalTexto, x.pos, x.fuente, null, estado = x.estado, actualizado = x.actualizado)
        }
        capa == Capa.TURISMO -> red.destinos.filter { it.tipo == TipoDestino.LUGAR }.map {
            val tipo = nombresTipoLugar[it.detalle] ?: lugarTexto
            val desc = it.descripcion.enIdioma(lang)
            Elemento(it.nombre, it.nombre, if (desc != null) "$tipo · $desc" else tipo, it.pos, it.fuente, it, estado = it.estado, actualizado = it.actualizado)
        }
        capa == Capa.HOTELES -> red.destinos.filter { it.tipo == TipoDestino.HOTEL }.map {
            Elemento(it.nombre, it.nombre, it.detalle ?: hotelTexto, it.pos, it.fuente, it, estado = it.estado, actualizado = it.actualizado, hotel = it)
        }
        capa == Capa.EVENTO -> red.articulacion.map { a ->
            Elemento(
                a.codigo, a.nombre, "${nombresArticulacion[a.tipo] ?: a.tipo} · ${a.descripcion.enIdioma(lang) ?: ""}",
                a.pos, a.fuente, Destino(a.nombre, a.pos, TipoDestino.ENCUENTRO, null, a.fuente),
            )
        }
        else -> emptyList()
    }

    val colorCapa = when (capa) {
        Capa.AGUA -> ColorAgua
        Capa.PARADAS -> ColorRumbo
        Capa.BANOS, Capa.SOMBRA, Capa.INFO -> ColorEncuentro
        Capa.TARJETAS -> Dorado
        Capa.COMERCIO -> ColorPulso
        Capa.TURISMO, Capa.CIRCUITOS -> Color(0xFFE8700F)
        Capa.HOTELES -> ColorRumbo
        Capa.SENALES -> AzulMarino
        Capa.CORREDORES -> AzulOscuro
        Capa.EVENTO -> ColorEvento
    }
    val anclas = red?.corredores.orEmpty().flatMap { it.anclas }
    val circuitos = red?.circuitos.orEmpty()
    val circuitosMapa = circuitos.filter { circuitoFoco == null || it.id == circuitoFoco }
    val encuadre: List<LatLon> = foco?.let { listOf(it) } ?: when (capa) {
        Capa.CORREDORES -> anclas
        Capa.CIRCUITOS -> circuitosMapa.flatMap { c -> c.sitios.map { it.pos } }
        else -> elementos.map { it.pos }
    }

    Column(modifier.fillMaxSize()) {
        Box(Modifier.weight(0.45f).fillMaxWidth()) {
            MapaOsm(
                claveEncuadre = foco ?: (capa to circuitoFoco),
                puntosEncuadre = encuadre,
                modifier = Modifier.fillMaxSize(),
            ) {
                // Zonas de los corredores: suaves siempre, más marcadas en la capa "Corredores".
                red?.corredores?.forEach { c ->
                    val color = if (c.codigo in estado.corredoresEnContingencia) ColorContingencia else Color(c.color)
                    c.anclas.forEach { a -> circulo(a, if (capa == Capa.CORREDORES) 700.0 else 600.0, color, if (capa == Capa.CORREDORES) 0.25f else 0.10f) }
                }
                // Paradas: el recorrido de cada ruta, para ver dónde para el bus.
                if (capa == Capa.PARADAS) red?.rutas?.forEach { r -> linea(r.puntos, Color(r.color).copy(alpha = 0.6f), 4f) }
                // Circuitos Rumbo Explora: los sitios unidos en el orden del recorrido.
                if (capa == Capa.CIRCUITOS) {
                    circuitosMapa.forEach { c ->
                        val color = red?.corredor(c.corredor)?.let { Color(it.color) } ?: colorCapa
                        linea(c.sitios.map { it.pos }, color, 4f, punteada = true)
                        c.sitios.forEach { punto(it.pos, color, 14f, it.nombre) }
                    }
                }
                elementos.forEach { e ->
                    // Las taquillas reales se ven con borde azul oscuro; los puntos simulados con borde blanco.
                    punto(
                        e.pos,
                        when {
                            e.estado == ESTADO_FUERA -> SemGris
                            e.encuentro?.nombre?.startsWith(PREFIJO_PARADA_AUREA) == true -> ColorEncuentro
                            else -> colorCapa
                        },
                        if (capa == Capa.PARADAS) 11f else 16f, e.titulo,
                        borde = if (e.fuente == Fuente.REAL) AzulOscuro else Color.White,
                        cuadrado = capa == Capa.EVENTO,
                    )
                }
            }
            Surface(
                Modifier.statusBarsPadding().padding(12.dp),
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
            ) { Marca(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
            BotonIdioma(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp))
            LeyendaCorredores(
                red?.corredores.orEmpty(),
                Modifier.align(Alignment.BottomEnd).padding(8.dp),
                contingencias = estado.corredoresEnContingencia,
            )
        }

        Surface(
            Modifier.weight(0.55f).fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            shadowElevation = 10.dp,
        ) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text(stringResource(R.string.explorar_titulo), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        capas.forEach { c ->
                            FilterChip(
                                selected = capa == c,
                                onClick = {
                                    alCambiarCapa(c)
                                    foco = null
                                    circuitoFoco = null
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            when (c) {
                                                Capa.AGUA -> R.string.capa_agua
                                                Capa.BANOS -> R.string.capa_banos
                                                Capa.SOMBRA -> R.string.capa_sombra
                                                Capa.INFO -> R.string.capa_info
                                                Capa.PARADAS -> R.string.capa_paradas
                                                Capa.TARJETAS -> R.string.capa_tarjetas
                                                Capa.COMERCIO -> R.string.capa_comercios
                                                Capa.TURISMO -> R.string.capa_lugares
                                                Capa.CIRCUITOS -> R.string.capa_circuitos
                                                Capa.HOTELES -> R.string.capa_hoteles
                                                Capa.SENALES -> R.string.capa_senales
                                                Capa.CORREDORES -> R.string.capa_corredores
                                                Capa.EVENTO -> R.string.capa_evento
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                if (capa == Capa.CORREDORES) {
                    item {
                        Text(stringResource(R.string.corredor_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(red?.corredores.orEmpty(), key = { it.codigo }) { c ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                CodigoCorredor(c)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(c.nombre.enIdioma(lang) ?: c.codigo, fontWeight = FontWeight.Bold)
                                    Text(c.descripcion.enIdioma(lang) ?: "", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                } else if (capa == Capa.CIRCUITOS) {
                    item {
                        Text(stringResource(R.string.circuitos_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(circuitos, key = { it.id }) { c ->
                        TarjetaCircuito(
                            c, red, lang,
                            seleccionado = circuitoFoco == c.id,
                            alTocar = {
                                circuitoFoco = if (circuitoFoco == c.id) null else c.id
                                foco = null
                            },
                            alIr = { c.sitios.firstOrNull()?.let(alIr) },
                        )
                    }
                } else {
                    if (capa == Capa.EVENTO) {
                        item {
                            Text(stringResource(R.string.evento_nota), style = MaterialTheme.typography.bodySmall, color = ColorEvento)
                        }
                    }
                    items(elementos, key = { "${capa.name}-${it.clave}" }) { e ->
                        Card(
                            onClick = { foco = e.pos },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(e.titulo, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    red?.corredorDe(e.pos)?.let { CodigoCorredor(it) }
                                }
                                Text(e.subtitulo, style = MaterialTheme.typography.bodySmall)
                                if (e.encuentro != null) {
                                    FichaEncuentro(e.encuentro)
                                } else {
                                    EstadoPublico(e.estado)
                                }
                                e.hotel?.let { h -> red?.let { FichaAlojamiento(h, it) } }
                                if (e.encuentro == null) TextoActualizado(e.actualizado)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FuenteChip(e.fuente)
                                    Spacer(Modifier.weight(1f))
                                    e.destino?.let { d ->
                                        TextButton(onClick = { alIr(d) }) { Text(stringResource(R.string.ir_aqui)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Ficha del punto Encuentro: nivel (Esencial, Integral, Inteligente), estado y accesibilidad. */
@Composable
private fun FichaEncuentro(p: PuntoEncuentro) {
    val nivel = stringResource(
        when (p.nivel) {
            "inteligente" -> R.string.nivel_inteligente
            "integral" -> R.string.nivel_integral
            else -> R.string.nivel_esencial
        },
    )
    val nombresAcc = mapOf(
        "rampa" to stringResource(R.string.acc_rampa),
        "bano_accesible" to stringResource(R.string.acc_bano),
        "senal_tactil" to stringResource(R.string.acc_tactil),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Etiqueta(nivel, ColorEncuentro)
        EstadoPublico(p.estado)
    }
    val si = stringResource(R.string.si)
    val no = stringResource(R.string.no)
    Text(
        stringResource(R.string.ficha_sanitarios, if ("sanitarios" in p.servicios) si else no) + " · " +
            stringResource(R.string.ficha_atencion, if ("info" in p.servicios || "asistencia" in p.servicios) si else no),
        style = MaterialTheme.typography.labelSmall,
    )
    if (p.accesibilidad.isNotEmpty()) {
        Text(
            "♿ " + p.accesibilidad.joinToString(" · ") { nombresAcc[it] ?: it },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    TextoActualizado(p.actualizado)
}

/** Última actualización: la fecha del ajuste del administrador o "datos iniciales". */
@Composable
private fun TextoActualizado(fecha: String?) {
    Text(
        fecha?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.actualizado, it) } ?: stringResource(R.string.actualizado_base),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Alojamiento: disponibilidad REPORTADA (nunca inventada) y la parada de transporte más cercana. */
@Composable
private fun FichaAlojamiento(h: Destino, red: Red) {
    val porParada = remember(red) { red.rutasPorParada() }
    val cerca = remember(h, red) {
        red.estaciones.filter { it.id in porParada }.minByOrNull { Geo.distancia(it.pos, h.pos) }
    }
    PuntoEstado(colorDisponibilidad(h.disponibilidad), stringResource(R.string.disponibilidad_reportada, nombreDisponibilidad(h.disponibilidad)))
    cerca?.let { e ->
        Text(
            stringResource(R.string.parada_cercana, e.nombre, Geo.distancia(e.pos, h.pos).toInt(), porParada[e.id].orEmpty().joinToString(" · ") { it.id }),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun Etiqueta(texto: String, color: Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        Text(
            texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** Tarjeta de un circuito Rumbo Explora: sitios, transporte, aforo y horario recomendado. */
@Composable
private fun TarjetaCircuito(c: Circuito, red: Red?, lang: String, seleccionado: Boolean, alTocar: () -> Unit, alIr: () -> Unit) {
    Card(
        onClick = alTocar,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionado) Dorado.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.nombre.enIdioma(lang) ?: c.id, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                red?.corredor(c.corredor)?.let { CodigoCorredor(it) }
            }
            Text(c.descripcion.enIdioma(lang) ?: "", style = MaterialTheme.typography.bodySmall)
            Text(c.sitios.joinToString(" → ") { it.nombre }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("🚌 " + (c.transporte.enIdioma(lang) ?: ""), style = MaterialTheme.typography.bodySmall)
            Text("👥 " + (c.aforo.enIdioma(lang) ?: ""), style = MaterialTheme.typography.bodySmall)
            Text("🕗 " + (c.horario.enIdioma(lang) ?: ""), style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FuenteChip(c.fuente)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = alIr) { Text(stringResource(R.string.circuito_empezar)) }
            }
        }
    }
}
