package co.baq360.waytel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.LocalPhone
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import co.baq360.waytel.data.Reportes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R
import co.baq360.waytel.data.Aviso

/** Áurea Ciudad · Avisos y restricciones publicados desde Áurea Pulso. */
@Composable
fun PantallaAvisos(
    estado: EstadoUi,
    alAdmin: () -> Unit,
    alReportar: (categoria: String, descripcion: String, lugar: String) -> List<String>,
    modifier: Modifier = Modifier,
) {
    val lang = idioma()
    LazyColumn(
        modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Marca(Modifier.weight(1f))
                // Acceso de administrador: la app no pide login al entrar, solo aquí.
                OutlinedButton(onClick = alAdmin) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.admin_boton))
                }
            }
        }
        item {
            Text(stringResource(R.string.avisos_titulo), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        // Rutas suspendidas por BAQ Pulso (cambios de recorrido).
        items(estado.red?.rutasSuspendidas.orEmpty(), key = { "susp-${it.id}" }) { r ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SemRojo.copy(alpha = 0.10f))) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Block, contentDescription = null, tint = SemRojo)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ruta_suspendida, r.nombre), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
        items(estado.avisos, key = { it.id }) { a -> TarjetaAviso(a, lang) }
        item { TarjetaEmergencias() }
        item { FormularioReporte(alReportar) }
    }
}

/** Canales oficiales de emergencia. Los puntos Encuentro orientan y derivan: no son centros médicos ni policiales. */
@Composable
private fun TarjetaEmergencias() {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = SemRojo.copy(alpha = 0.08f))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocalPhone, contentDescription = null, tint = SemRojo)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.emergencias_titulo), style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.emergencias_123), fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.emergencias_encuentro), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Reporte ciudadano sin cuenta: queda pendiente de revisión antes de publicarse como información oficial. */
@Composable
private fun FormularioReporte(alReportar: (String, String, String) -> List<String>) {
    var categoria by rememberSaveable { mutableStateOf("senalizacion") }
    var lugar by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var errores by remember { mutableStateOf(emptyList<String>()) }
    var enviado by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.rep_titulo), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.rep_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Reportes.CATEGORIAS.forEach { c ->
                    FilterChip(selected = categoria == c, onClick = { categoria = c; enviado = false }, label = { Text(nombreCategoriaReporte(c)) })
                }
            }
            OutlinedTextField(
                lugar, { lugar = it; enviado = false },
                label = { Text(stringResource(R.string.rep_lugar)) }, singleLine = true,
                isError = "lugar" in errores, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                descripcion, { descripcion = it; enviado = false },
                label = { Text(stringResource(R.string.rep_descripcion)) }, minLines = 3,
                isError = "descripcion" in errores, modifier = Modifier.fillMaxWidth(),
                supportingText = { if ("descripcion" in errores) Text(stringResource(R.string.rep_error_descripcion, Reportes.MIN_DESCRIPCION)) },
            )
            if ("lugar" in errores) Text(stringResource(R.string.rep_error_lugar), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Button(onClick = {
                errores = alReportar(categoria, descripcion, lugar)
                if (errores.isEmpty()) {
                    enviado = true
                    lugar = ""
                    descripcion = ""
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rep_enviar)) }
            if (enviado) Text(stringResource(R.string.rep_enviado), color = SemVerde, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TarjetaAviso(a: Aviso, lang: String) {
    val (icono, color, etiqueta) = when (a.tipo) {
        "clima" -> Triple(Icons.Filled.Thunderstorm, ColorRumbo, stringResource(R.string.aviso_clima))
        "restriccion" -> Triple(Icons.Filled.Block, Color(0xFFC62828), stringResource(R.string.aviso_restriccion))
        "evento" -> Triple(Icons.Filled.Event, Dorado, stringResource(R.string.aviso_evento))
        else -> Triple(Icons.Filled.DirectionsBus, ColorEncuentro, stringResource(R.string.aviso_servicio))
    }
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            // Franja violeta: lo publica Áurea Pulso.
            Box(Modifier.width(5.dp).fillMaxHeight().background(ColorPulso))
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(etiqueta.uppercase(), style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    FuenteChip(a.fuente)
                }
                Text(a.titulo.enIdioma(lang) ?: "", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Text(a.texto.enIdioma(lang) ?: "", style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(if (a.delAdmin) R.string.avisos_publicado_admin else R.string.avisos_publicado, a.fecha),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
