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
import co.baq360.waytel.data.Destino
import co.baq360.waytel.data.Fuente
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.TipoDestino

enum class Capa { HIDRATACION, TARJETAS, ENCUENTRO, HOTELES, LUGARES, COMERCIOS, CORREDORES }

/** Azul agua para los puntos de hidratación. */
val ColorAgua = Color(0xFF0288D1)

/** Un elemento de la lista y del mapa de "Explorar". */
private data class Elemento(
    val clave: String,
    val titulo: String,
    val subtitulo: String,
    val pos: LatLon,
    val fuente: Fuente,
    /** Si se puede pedir "Cómo llegar". */
    val destino: Destino?,
)

/**
 * Áurea Ciudad · Explorar: puntos Encuentro (hidratación, sanitarios, descanso, asistencia),
 * hoteles, lugares, comercios y corredores de orientación, en el mapa y en lista.
 */
@Composable
fun PantallaExplorar(estado: EstadoUi, alIr: (Destino) -> Unit, modifier: Modifier = Modifier) {
    val red = estado.red
    var capa by rememberSaveable { mutableStateOf(Capa.HIDRATACION) }
    // Elemento tocado en la lista: el mapa se acerca a él.
    var foco by remember { mutableStateOf<LatLon?>(null) }
    val lang = idioma()

    val nombresServicio = mapOf(
        "info" to stringResource(R.string.servicio_info),
        "agua" to stringResource(R.string.servicio_agua),
        "sanitarios" to stringResource(R.string.servicio_sanitarios),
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

    val elementos: List<Elemento> = when {
        red == null -> emptyList()
        capa == Capa.HIDRATACION -> red.encuentro.filter { "agua" in it.servicios }.map { p ->
            Elemento(
                p.codigo, p.nombre,
                "${p.horario}\n" + p.servicios.joinToString(" · ") { nombresServicio[it] ?: it },
                p.pos, p.fuente, Destino(p.nombre, p.pos, TipoDestino.ENCUENTRO, null, p.fuente),
            )
        }
        // Tarjetas: taquillas reales de las estaciones + quioscos de tarjeta precargada (simulados).
        capa == Capa.TARJETAS ->
            red.encuentro.filter { "tarjeta" in it.servicios }.map { p ->
                Elemento(
                    p.codigo, p.nombre,
                    "${p.horario}\n" + p.servicios.filter { it != "info" }.joinToString(" · ") { nombresServicio[it] ?: it },
                    p.pos, p.fuente, Destino(p.nombre, p.pos, TipoDestino.ENCUENTRO, null, p.fuente),
                )
            } + red.estaciones.filter { it.tarjeta != null }.distinctBy { it.id }.map { e ->
                Elemento(
                    "est-${e.id}", "${taquillaTexto} · ${e.nombre}", nombresServicio["tarjeta"] ?: "",
                    e.pos, e.fuente, Destino(e.nombre, e.pos, TipoDestino.LUGAR, null, e.fuente),
                )
            }
        capa == Capa.ENCUENTRO -> red.encuentro.filter { !it.nombre.startsWith("Hidratación") && !it.nombre.startsWith("Tarjeta precargada") }.map { p ->
            Elemento(
                p.codigo, "${p.codigo} · ${p.nombre}",
                "${p.nivel.replaceFirstChar { it.uppercase() }} · ${p.horario}\n" + p.servicios.joinToString(" · ") { nombresServicio[it] ?: it },
                p.pos, p.fuente, Destino(p.nombre, p.pos, TipoDestino.ENCUENTRO, null, p.fuente),
            )
        }
        capa == Capa.HOTELES -> red.destinos.filter { it.tipo == TipoDestino.HOTEL }.map {
            Elemento(it.nombre, it.nombre, it.detalle ?: hotelTexto, it.pos, it.fuente, it)
        }
        capa == Capa.LUGARES -> red.destinos.filter { it.tipo == TipoDestino.LUGAR }.map {
            val tipo = nombresTipoLugar[it.detalle] ?: lugarTexto
            val desc = it.descripcion.enIdioma(lang)
            Elemento(it.nombre, it.nombre, if (desc != null) "$tipo · $desc" else tipo, it.pos, it.fuente, it)
        }
        capa == Capa.COMERCIOS -> red.comercios.map { c ->
            Elemento(c.nombre, c.nombre, c.descripcion.enIdioma(lang) ?: c.categoria, c.pos, c.fuente, Destino(c.nombre, c.pos, TipoDestino.COMERCIO, c.categoria, c.fuente))
        }
        else -> emptyList()
    }

    val colorCapa = when (capa) {
        Capa.HIDRATACION -> ColorAgua
        Capa.TARJETAS -> Dorado
        Capa.ENCUENTRO -> ColorEncuentro
        Capa.HOTELES -> ColorRumbo
        Capa.LUGARES -> Color(0xFFE8700F)
        Capa.COMERCIOS -> ColorPulso
        Capa.CORREDORES -> AzulOscuro
    }
    val anclas = red?.corredores.orEmpty().flatMap { it.anclas }

    Column(modifier.fillMaxSize()) {
        Box(Modifier.weight(0.45f).fillMaxWidth()) {
            MapaOsm(
                claveEncuadre = foco ?: capa,
                puntosEncuadre = foco?.let { listOf(it) } ?: if (capa == Capa.CORREDORES) anclas else elementos.map { it.pos },
                modifier = Modifier.fillMaxSize(),
            ) {
                // Zonas de los corredores: suaves siempre, más marcadas en la capa "Corredores".
                red?.corredores?.forEach { c ->
                    c.anclas.forEach { a -> circulo(a, if (capa == Capa.CORREDORES) 700.0 else 600.0, Color(c.color), if (capa == Capa.CORREDORES) 0.25f else 0.10f) }
                }
                elementos.forEach { e ->
                    // Las taquillas reales se ven con borde azul oscuro; los puntos simulados con borde blanco.
                    punto(e.pos, colorCapa, 16f, e.titulo, borde = if (e.fuente == Fuente.REAL) AzulOscuro else Color.White)
                }
            }
            Surface(
                Modifier.statusBarsPadding().padding(12.dp),
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 4.dp,
                color = AzulOscuro,
            ) { Marca(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), claro = true) }
            LeyendaCorredores(red?.corredores.orEmpty(), Modifier.align(Alignment.BottomEnd).padding(8.dp))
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
                        Capa.entries.forEach { c ->
                            FilterChip(
                                selected = capa == c,
                                onClick = {
                                    capa = c
                                    foco = null
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            when (c) {
                                                Capa.HIDRATACION -> R.string.capa_hidratacion
                                                Capa.TARJETAS -> R.string.capa_tarjetas
                                                Capa.ENCUENTRO -> R.string.capa_encuentro
                                                Capa.HOTELES -> R.string.capa_hoteles
                                                Capa.LUGARES -> R.string.capa_lugares
                                                Capa.COMERCIOS -> R.string.capa_comercios
                                                Capa.CORREDORES -> R.string.capa_corredores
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
                } else {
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
