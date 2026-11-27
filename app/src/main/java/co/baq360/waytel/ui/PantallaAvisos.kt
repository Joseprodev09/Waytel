package co.baq360.waytel.ui

import androidx.compose.foundation.background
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
fun PantallaAvisos(estado: EstadoUi, alAdmin: () -> Unit, modifier: Modifier = Modifier) {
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
        items(estado.avisos, key = { it.id }) { a -> TarjetaAviso(a, lang) }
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
