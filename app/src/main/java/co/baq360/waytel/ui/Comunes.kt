package co.baq360.waytel.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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

/** Marca: logo ¡Ey, BAQ! con "Áurea Ciudad · La Puerta de Oro hacia el mundo". */
@Composable
fun Marca(modifier: Modifier = Modifier, claro: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(
            painterResource(R.drawable.logo_ey_baq),
            contentDescription = stringResource(R.string.logo_descripcion),
            modifier = Modifier.height(40.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                stringResource(R.string.portal),
                color = if (claro) Color.White else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.eslogan),
                style = MaterialTheme.typography.labelSmall,
                color = if (claro) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Cambia la app entre español e inglés, sin depender del idioma del teléfono. */
@Composable
fun BotonIdioma(modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val actual = idioma()
    val otro = if (actual == "es") "en" else "es"
    Surface(
        onClick = { Idioma.cambiar(contexto, otro) },
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = modifier,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Language, contentDescription = stringResource(R.string.cambiar_idioma), modifier = Modifier.size(18.dp), tint = ColorRumbo)
            Spacer(Modifier.width(4.dp))
            Text(
                if (actual == "es") "ES · en" else "EN · es",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
            )
        }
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
    Row(
        Modifier.background(Color(c.color), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Pictograma universal del corredor, para quien no lee español.
        Icon(iconoCorredor(c.codigo), contentDescription = null, tint = Color(c.colorTexto), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text(texto, color = Color(c.colorTexto), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
    }
}

/** B01 aeropuerto, B02 estadio, B03 ciudad, B04 costa, B05 región. */
fun iconoCorredor(codigo: String): ImageVector = when (codigo) {
    "B01" -> Icons.Filled.Flight
    "B02" -> Icons.Filled.SportsSoccer
    "B03" -> Icons.Filled.LocationCity
    "B04" -> Icons.Filled.Waves
    else -> Icons.Filled.Map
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
