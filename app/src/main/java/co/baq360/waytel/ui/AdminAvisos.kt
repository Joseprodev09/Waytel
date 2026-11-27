package co.baq360.waytel.ui

import android.content.Context
import co.baq360.waytel.data.AjusteElemento
import co.baq360.waytel.data.AvisoJson
import co.baq360.waytel.data.EscenarioEvento
import co.baq360.waytel.data.Intervencion
import co.baq360.waytel.data.ReporteCiudadano
import co.baq360.waytel.data.Simulador
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.security.MessageDigest

/**
 * Acceso de administrador de DEMOSTRACIÓN. La app no pide login al entrar: solo el botón
 * "Admin" de la pestaña Avisos lo pide.
 *
 * Usuario: admin · Clave: aurea2034 (se guarda solo su huella SHA-256, no la clave).
 * En la versión real esto lo resuelve el servidor de Áurea Pulso con usuarios y permisos.
 */
object AccesoAdmin {
    private const val USUARIO = "admin"
    private const val HUELLA_CLAVE = "b37aa5613158e575d0aa2dc35f7af45c30f23451e8941ffba53bee9fc9006ba2"

    fun valido(usuario: String, clave: String): Boolean =
        usuario.trim().equals(USUARIO, ignoreCase = true) && sha256(clave) == HUELLA_CLAVE

    private fun sha256(texto: String): String =
        MessageDigest.getInstance("SHA-256").digest(texto.toByteArray()).joinToString("") { "%02x".format(it) }
}

/**
 * Base de datos local de la demostración, compartida por el portal ciudadano y BAQ Pulso:
 * avisos, escenarios, intervenciones, ajustes territoriales, reportes ciudadanos y modo evento.
 * En la versión real estaría en un servidor con usuarios y permisos.
 */
class AlmacenAvisos(contexto: Context) {
    private val preferencias = contexto.getSharedPreferences("avisos_admin", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun <T> leerLista(clave: String, formato: KSerializer<List<T>>): List<T> = runCatching {
        json.decodeFromString(formato, preferencias.getString(clave, null) ?: "[]")
    }.getOrDefault(emptyList())

    private fun <T> guardarLista(clave: String, formato: KSerializer<List<T>>, lista: List<T>) {
        preferencias.edit().putString(clave, json.encodeToString(formato, lista)).apply()
    }

    fun leer(): List<AvisoJson> = leerLista(CLAVE, FORMATO)
    fun guardar(avisos: List<AvisoJson>) = guardarLista(CLAVE, FORMATO, avisos)

    fun leerEscenarios(): List<EscenarioEvento> = leerLista("escenarios", ListSerializer(EscenarioEvento.serializer()))
    fun guardarEscenarios(l: List<EscenarioEvento>) = guardarLista("escenarios", ListSerializer(EscenarioEvento.serializer()), l)

    fun leerIntervenciones(): List<Intervencion> = leerLista("intervenciones", ListSerializer(Intervencion.serializer()))
    fun guardarIntervenciones(l: List<Intervencion>) = guardarLista("intervenciones", ListSerializer(Intervencion.serializer()), l)

    fun leerAjustes(): List<AjusteElemento> = leerLista("ajustes", ListSerializer(AjusteElemento.serializer()))
    fun guardarAjustes(l: List<AjusteElemento>) = guardarLista("ajustes", ListSerializer(AjusteElemento.serializer()), l)

    fun leerReportes(): List<ReporteCiudadano> = leerLista("reportes", ListSerializer(ReporteCiudadano.serializer()))
    fun guardarReportes(l: List<ReporteCiudadano>) = guardarLista("reportes", ListSerializer(ReporteCiudadano.serializer()), l)

    var eventoActivo: Boolean
        get() = preferencias.getBoolean(CLAVE_EVENTO, false)
        set(valor) = preferencias.edit().putBoolean(CLAVE_EVENTO, valor).apply()

    /** Umbral (%) a partir del cual un servicio pasa a amarillo. */
    var umbral: Int
        get() = preferencias.getInt("umbral", Simulador.UMBRAL_POR_DEFECTO)
        set(valor) = preferencias.edit().putInt("umbral", valor).apply()

    var escenarioId: String?
        get() = preferencias.getString("escenario_id", null)
        set(valor) = preferencias.edit().putString("escenario_id", valor).apply()

    private companion object {
        const val CLAVE = "lista"
        const val CLAVE_EVENTO = "evento_activo"

        /** Formato JSON de la lista de avisos (se indica explícito para que Kotlin no tenga que adivinarlo). */
        val FORMATO = ListSerializer(AvisoJson.serializer())
    }
}
