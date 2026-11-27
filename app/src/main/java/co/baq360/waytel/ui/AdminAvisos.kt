package co.baq360.waytel.ui

import android.content.Context
import co.baq360.waytel.data.AccionJson
import co.baq360.waytel.data.AvisoJson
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

/** Datos de gestión guardados en este teléfono: avisos del administrador, acciones del tablero y modo evento. */
class AlmacenAvisos(contexto: Context) {
    private val preferencias = contexto.getSharedPreferences("avisos_admin", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun leer(): List<AvisoJson> = runCatching {
        json.decodeFromString(FORMATO, preferencias.getString(CLAVE, null) ?: "[]")
    }.getOrDefault(emptyList())

    fun guardar(avisos: List<AvisoJson>) {
        preferencias.edit().putString(CLAVE, json.encodeToString(FORMATO, avisos)).apply()
    }

    fun leerAcciones(): List<AccionJson> = runCatching {
        json.decodeFromString(FORMATO_ACCIONES, preferencias.getString(CLAVE_ACCIONES, null) ?: "[]")
    }.getOrDefault(emptyList())

    fun guardarAcciones(acciones: List<AccionJson>) {
        preferencias.edit().putString(CLAVE_ACCIONES, json.encodeToString(FORMATO_ACCIONES, acciones)).apply()
    }

    var eventoActivo: Boolean
        get() = preferencias.getBoolean(CLAVE_EVENTO, false)
        set(valor) = preferencias.edit().putBoolean(CLAVE_EVENTO, valor).apply()

    private companion object {
        const val CLAVE = "lista"
        const val CLAVE_ACCIONES = "acciones"
        const val CLAVE_EVENTO = "evento_activo"
        val FORMATO_ACCIONES = ListSerializer(AccionJson.serializer())

        /** Formato JSON de la lista de avisos (se indica explícito para que Kotlin no tenga que adivinarlo). */
        val FORMATO = ListSerializer(AvisoJson.serializer())
    }
}
