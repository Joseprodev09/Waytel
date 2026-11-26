package co.baq360.waytel.ui

import androidx.compose.foundation.background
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
