package co.baq360.waytel.ui

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Church
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.baq360.waytel.R
import co.baq360.waytel.data.Corredor
import co.baq360.waytel.data.Fuente

/** Texto en el idioma del teléfono (es o en), con español como respaldo. */
fun Map<String, String>.enIdioma(idioma: String): String? = this[idioma] ?: this["es"] ?: values.firstOrNull()

/** Idioma actual del teléfono: "es" o "en". */
@Composable
fun idioma(): String = LocalConfiguration.current.locales[0].language

/** Marca BAQ ÁUREA · Áurea Ciudad con el eslogan. */
@Composable
fun Marca(modifier: Modifier = Modifier, claro: Boolean = false) {
    Column(modifier) {
        Text(
            stringResource(R.string.marca),
            color = Dorado,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "${stringResource(R.string.portal)} · ${stringResource(R.string.eslogan)}",
            style = MaterialTheme.typography.labelSmall,
            color = if (claro) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Etiqueta con la fuente del dato. Así nunca se confunde lo real con lo estimado,
 * lo simulado o lo que falta verificar.
 */
@Composable
fun FuenteChip(fuente: Fuente, modifier: Modifier = Modifier) {
    val (texto, color) = when (fuente) {
        Fuente.REAL -> stringResource(R.string.fuente_real) to VerdeOk
        Fuente.ESTIMADO -> stringResource(R.string.fuente_estimado) to ColorRumbo
        Fuente.SIMULADO -> stringResource(R.string.fuente_simulado) to ColorPulso
        Fuente.PENDIENTE -> stringResource(R.string.fuente_pendiente) to Color(0xFFB26A00)
    }
    Text(
        texto,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Código del corredor B01–B05 con su color, como en la señalización. */
@Composable
fun CodigoCorredor(c: Corredor, conNombre: Boolean = false) {
    val texto = if (conNombre) "${c.codigo} · ${c.nombre.enIdioma(idioma()) ?: ""}" else c.codigo
    Text(
        texto,
        color = Color(c.colorTexto),
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.background(Color(c.color), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * Leyenda fija de los corredores de orientación B01–B05, para poner sobre el mapa.
 * Al tocarla se pliega (solo los códigos) o se despliega (código y nombre).
 */
@Composable
fun LeyendaCorredores(corredores: List<Corredor>, modifier: Modifier = Modifier, contingencias: Set<String> = emptySet()) {
    if (corredores.isEmpty()) return
    var abierta by rememberSaveable { mutableStateOf(true) }
    val lang = idioma()
    Surface(
        modifier = modifier.clickable { abierta = !abierta },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (abierta) {
                Text(
                    stringResource(R.string.corredores_titulo),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            corredores.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CodigoCorredor(c)
                    if (abierta) {
                        Spacer(Modifier.width(6.dp))
                        Text(c.nombre.enIdioma(lang) ?: "", style = MaterialTheme.typography.labelSmall)
                    }
                    // Corredor con contingencia activa.
                    if (c.codigo in contingencias) {
                        Text(" ⚠", style = MaterialTheme.typography.labelSmall, color = ColorContingencia, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** Nombre del tipo de sitio turístico en el idioma del teléfono. */
@Composable
fun nombreTipoLugar(tipo: String?): String = stringResource(
    when (tipo) {
        "malecon" -> R.string.tipo_malecon
        "museo" -> R.string.tipo_museo
        "monumento" -> R.string.tipo_monumento
        "plaza" -> R.string.tipo_plaza
        "parque" -> R.string.tipo_parque
        "iglesia" -> R.string.tipo_iglesia
        "teatro" -> R.string.tipo_teatro
        "estadio" -> R.string.tipo_estadio
        "zoo" -> R.string.tipo_zoo
        "historico" -> R.string.tipo_historico
        "naturaleza" -> R.string.tipo_naturaleza
        "mirador" -> R.string.tipo_mirador
        "barrio" -> R.string.tipo_barrio
        "eventos" -> R.string.tipo_eventos
        "comercio" -> R.string.tipo_comercio
        else -> R.string.tipo_lugar
    },
)

/** Ícono del tipo de sitio turístico. */
fun iconoTipoLugar(tipo: String?): ImageVector = when (tipo) {
    "malecon" -> Icons.Filled.Water
    "museo" -> Icons.Filled.Museum
    "monumento" -> Icons.Filled.AccountBalance
    "plaza" -> Icons.Filled.LocationCity
    "parque" -> Icons.Filled.Park
    "iglesia" -> Icons.Filled.Church
    "teatro" -> Icons.Filled.TheaterComedy
    "estadio" -> Icons.Filled.SportsSoccer
    "zoo" -> Icons.Filled.Pets
    "historico" -> Icons.Filled.HistoryEdu
    "naturaleza" -> Icons.Filled.Forest
    "mirador" -> Icons.Filled.Landscape
    "barrio" -> Icons.Filled.Celebration
    "eventos" -> Icons.Filled.Event
    "comercio" -> Icons.Filled.ShoppingBag
    else -> Icons.Filled.Place
}
