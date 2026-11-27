package co.baq360.waytel.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/* Identidad visual BAQ ÁUREA. */
val Dorado = Color(0xFFD4AF37)
val AzulOscuro = Color(0xFF0B1F33)
val ColorRumbo = Color(0xFF1565C0)
val ColorEncuentro = Color(0xFF008F83)
val ColorPulso = Color(0xFF6339A6)

/** Puntos de articulación y lanzaderas de un evento activo. */
val ColorEvento = Color(0xFFD81B60)

/** Corredor con contingencia (arroyo, cierre). */
val ColorContingencia = Color(0xFFD32F2F)

/** Tramos a pie en el mapa y en los pasos. */
val AzulCaminata = ColorRumbo
val VerdeOk = Color(0xFF2E7D4F)

private val Claro = lightColorScheme(
    primary = AzulOscuro,
    onPrimary = Color.White,
    secondary = Dorado,
    onSecondary = AzulOscuro,
    tertiary = ColorEncuentro,
    background = Color(0xFFF6F5F1),
    surface = Color.White,
    surfaceVariant = Color(0xFFEEECE6),
)

private val Oscuro = darkColorScheme(
    primary = Dorado,
    onPrimary = AzulOscuro,
    secondary = Dorado,
    onSecondary = AzulOscuro,
    tertiary = Color(0xFF4FC3B8),
    background = Color(0xFF07131F),
    surface = AzulOscuro,
    surfaceVariant = Color(0xFF142B42),
)

@Composable
fun TemaWaytel(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = content)
}
