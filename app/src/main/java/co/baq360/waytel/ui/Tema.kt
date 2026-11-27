package co.baq360.waytel.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.baq360.waytel.R

/*
 * Identidad visual ¡Ey, BAQ! (logo de BAQ ÁUREA): amarillo, azul y rojo de Colombia,
 * verde de la palma, azul del río y contornos azul marino.
 * Cada color tiene una función fija en toda la app:
 *   azul = moverse (Rumbo) · amarillo = tarjeta / Áurea Pass · verde = Encuentro (agua, sombra)
 *   rojo = avisos y contingencias · azul marino = textos y contornos.
 */
val AzulBaq = Color(0xFF0A5BD7)
val AmarilloBaq = Color(0xFFFFC81E)
val RojoBaq = Color(0xFFE3141F)
val VerdePalma = Color(0xFF3E9B1F)
val AzulRio = Color(0xFF1E9BE8)
val AzulMarino = Color(0xFF0B1E4B)

/* Nombres por función (se usan en toda la app). */
val Dorado = Color(0xFFF2B200)
val AzulOscuro = AzulMarino
val ColorRumbo = AzulBaq
val ColorEncuentro = VerdePalma

/** Modo Gestión: sobrio, para diferenciarlo del modo Ciudadano. */
val ColorPulso = Color(0xFF34466B)

/** Puntos de articulación y lanzaderas de un evento activo. */
val ColorEvento = Color(0xFFD81B60)

/** Corredor con contingencia (arroyo, cierre). */
val ColorContingencia = RojoBaq

/** Tramos a pie en el mapa y en los pasos. */
val AzulCaminata = ColorRumbo
val VerdeOk = Color(0xFF2E7D4F)

private val Claro = lightColorScheme(
    primary = AzulBaq,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = AzulMarino,
    secondary = Dorado,
    onSecondary = AzulMarino,
    secondaryContainer = Color(0xFFFFF1C2),
    onSecondaryContainer = AzulMarino,
    tertiary = VerdePalma,
    error = RojoBaq,
    background = Color(0xFFFFFBF2),
    onBackground = AzulMarino,
    surface = Color.White,
    onSurface = AzulMarino,
    surfaceVariant = Color(0xFFF0F4FB),
    onSurfaceVariant = Color(0xFF45506B),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = AzulMarino,
    secondary = Dorado,
    onSecondary = AzulOscuro,
    tertiary = Color(0xFF8BD66B),
    error = Color(0xFFFF6B6B),
    background = Color(0xFF07122E),
    surface = AzulMarino,
    surfaceVariant = Color(0xFF16295C),
)

/** Letra del logo (Baloo 2, licencia OFL) para títulos; el texto corrido usa la letra del sistema. */
val LetraBaq = FontFamily(
    Font(R.font.baloo2_bold, FontWeight.Bold),
    Font(R.font.baloo2_extrabold, FontWeight.ExtraBold),
)

private val Tipos = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontFamily = LetraBaq, fontWeight = FontWeight.ExtraBold),
        headlineLarge = t.headlineLarge.copy(fontFamily = LetraBaq, fontWeight = FontWeight.ExtraBold),
        headlineMedium = t.headlineMedium.copy(fontFamily = LetraBaq, fontWeight = FontWeight.ExtraBold),
        headlineSmall = t.headlineSmall.copy(fontFamily = LetraBaq, fontWeight = FontWeight.ExtraBold),
        titleLarge = t.titleLarge.copy(fontFamily = LetraBaq, fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontFamily = LetraBaq, fontWeight = FontWeight.Bold),
    )
}

/** Esquinas redondeadas, como las letras del logo. */
private val Formas = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun TemaWaytel(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro,
        typography = Tipos,
        shapes = Formas,
        content = content,
    )
}
