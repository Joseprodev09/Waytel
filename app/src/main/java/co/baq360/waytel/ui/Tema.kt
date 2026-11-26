package co.baq360.waytel.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colores de la identidad BAQ360: azul marino y naranja. */
val Navy = Color(0xFF0E2238)
val Naranja = Color(0xFFE8700F)
val VerdeOk = Color(0xFF2E7D4F)
val AzulCaminata = Color(0xFF3B5BDB)

private val Claro = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    secondary = Naranja,
    onSecondary = Color.White,
    tertiary = VerdeOk,
    background = Color(0xFFF4F3EF),
    surface = Color.White,
    surfaceVariant = Color(0xFFECEBE5),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFF9CC3F5),
    onPrimary = Navy,
    secondary = Naranja,
    onSecondary = Color.White,
    tertiary = Color(0xFF7FD3A2),
    background = Color(0xFF0C1015),
    surface = Color(0xFF141A21),
    surfaceVariant = Color(0xFF1A2129),
)

@Composable
fun TemaWaytel(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro, content = content)
}
