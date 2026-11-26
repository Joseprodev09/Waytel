package co.baq360.waytel.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R
import co.baq360.waytel.data.Corredor
import co.baq360.waytel.data.Destino
import co.baq360.waytel.data.Fuente
import co.baq360.waytel.data.Opcion
import co.baq360.waytel.data.Paso
import co.baq360.waytel.data.Ruta

/** Una opción para llegar: resumen siempre visible y, si está seleccionada, los pasos. */
@Composable
fun TarjetaOpcion(
    opcion: Opcion,
    destino: Destino,
    corredor: Corredor?,
    esMejor: Boolean,
    seleccionada: Boolean,
    alTocar: () -> Unit,
) {
    Card(
        onClick = alTocar,
        modifier = Modifier.fillMaxWidth(),
        border = if (seleccionada) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (seleccionada) 3.dp else 1.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.minutos, opcion.totalMin),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    if (opcion.soloCaminando) {
                        Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = AzulCaminata)
                    }
                    opcion.buses.forEach { CodigoRuta(it.ruta) }
                }
                if (esMejor) {
                    Text(
                        stringResource(R.string.mejor_opcion),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.background(VerdeOk, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            val resumen = buildList {
                when {
                    opcion.soloCaminando -> add(stringResource(R.string.ve_caminando))
                    opcion.transbordos == 0 -> add(stringResource(R.string.directo))
                    opcion.transbordos == 1 -> add(stringResource(R.string.un_transbordo))
                    else -> add(stringResource(R.string.n_transbordos, opcion.transbordos))
                }
                if (!opcion.soloCaminando) add(stringResource(R.string.a_pie_min, opcion.caminataMin))
            }.joinToString(" · ")
            Text(resumen, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            AnimatedVisibility(visible = seleccionada) {
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    corredor?.let { c ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CodigoCorredor(c)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.corredor_sigue, c.codigo, c.descripcion.enIdioma(idioma()) ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    opcion.puntoTarjeta?.let { AvisoTarjeta(opcion) }
                    HorizontalDivider()
                    opcion.pasos.forEach { PasoFila(it) }
                    Fila(Icons.Filled.Flag, Dorado) {
                        Text(stringResource(R.string.llegas, destino.nombre), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Código de la ruta con su color, como en la señalización BAQ360. */
@Composable
fun CodigoRuta(ruta: Ruta) {
    val fondo = Color(ruta.color)
    Text(
        ruta.id,
        color = if (fondo.luminance() > 0.5f) Color(0xFF17202A) else Color.White,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.background(fondo, RoundedCornerShape(4.dp)).padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

@Composable
private fun AvisoTarjeta(opcion: Opcion) {
    val punto = opcion.puntoTarjeta ?: return
    val texto = if (opcion.tarjetaEnLaParada) {
        stringResource(R.string.tarjeta_aqui, punto.nombre)
    } else {
        stringResource(R.string.tarjeta_cerca, punto.nombre, opcion.minutosHastaTarjeta)
    }
    Card(colors = CardDefaults.cardColors(containerColor = ColorEncuentro.copy(alpha = 0.10f))) {
        Row(Modifier.padding(12.dp)) {
            Icon(Icons.Filled.CreditCard, contentDescription = null, tint = ColorEncuentro)
            Spacer(Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.tarjeta_titulo), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Text(texto, style = MaterialTheme.typography.bodyMedium)
                if (punto.fuente == Fuente.SIMULADO) {
                    Text(stringResource(R.string.tarjeta_propuesta), style = MaterialTheme.typography.bodySmall, color = ColorPulso)
                }
                Text(stringResource(R.string.sin_efectivo), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FuenteChip(punto.fuente)
            }
        }
    }
}

@Composable
private fun PasoFila(paso: Paso) {
    when (paso) {
        is Paso.Caminar -> Fila(Icons.AutoMirrored.Filled.DirectionsWalk, AzulCaminata) {
            Text(stringResource(R.string.paso_caminar, paso.minutos, paso.metros, paso.haciaNombre))
        }
        is Paso.Bus -> PasoBus(paso)
    }
}

@Composable
private fun PasoBus(paso: Paso.Bus) {
    val lang = idioma()
    var verParadas by remember { mutableStateOf(false) }
    val o = stringResource(R.string.o)
    val nombreRuta = (listOf(paso.ruta) + paso.alternativas).joinToString(" $o ") { it.id }
    Fila(Icons.Filled.DirectionsBus, Color(paso.ruta.color)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CodigoRuta(paso.ruta)
            paso.alternativas.forEach { CodigoRuta(it) }
        }
        Text(stringResource(R.string.paso_subir, nombreRuta, paso.ruta.destino), fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.paso_subir_en, paso.sube.estacion.nombre, paso.esperaMin), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.paso_bajar, paso.baja.estacion.nombre, paso.numParadas, paso.minutos), style = MaterialTheme.typography.bodyMedium)
        if (paso.sube.estacion.esAproximada || paso.baja.estacion.esAproximada) {
            Text(stringResource(R.string.paradero_aprox), style = MaterialTheme.typography.bodySmall, color = Color(0xFFB26A00))
        }
        paso.ruta.cuando.enIdioma(lang)?.let {
            Text("${stringResource(R.string.horario)}: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (paso.paradasIntermedias.isNotEmpty()) {
            TextButton(onClick = { verParadas = !verParadas }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                Text(stringResource(if (verParadas) R.string.ocultar_paradas else R.string.ver_paradas))
            }
            AnimatedVisibility(verParadas) {
                Column {
                    paso.paradasIntermedias.forEach {
                        Text("•  ${it.estacion.nombre}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** Fila con un icono en un círculo de color a la izquierda y el contenido a la derecha. */
@Composable
private fun Fila(icono: androidx.compose.ui.graphics.vector.ImageVector, color: Color, contenido: @Composable () -> Unit) {
    Row {
        Box(
            Modifier.size(30.dp).background(color.copy(alpha = 0.15f), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) { Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { contenido() }
    }
}
