package co.baq360.waytel.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import java.util.Locale

/**
 * Idioma elegido dentro de la app (español o inglés). Si no se ha elegido, se usa el del teléfono.
 * Funciona en todas las versiones de Android: la actividad envuelve su contexto con el idioma guardado.
 */
object Idioma {
    private const val PREFS = "ajustes"
    private const val CLAVE = "idioma"

    fun guardado(c: Context): String? = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(CLAVE, null)

    /** Contexto con el idioma guardado (se llama desde attachBaseContext de la actividad). */
    fun envolver(base: Context): Context {
        val idioma = guardado(base) ?: return base
        val conf = Configuration(base.resources.configuration)
        conf.setLocale(Locale.forLanguageTag(idioma))
        return base.createConfigurationContext(conf)
    }

    /** Guarda el idioma y vuelve a crear la pantalla para aplicarlo. */
    fun cambiar(c: Context, idioma: String) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(CLAVE, idioma).apply()
        c.actividad()?.recreate()
    }

    private tailrec fun Context.actividad(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.actividad()
        else -> null
    }
}
