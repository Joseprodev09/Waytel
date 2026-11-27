package co.baq360.waytel.ui

import android.content.Context
import co.baq360.waytel.data.AvisoJson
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

/** Avisos publicados por el administrador, guardados en este teléfono. */
class AlmacenAvisos(contexto: Context) {
    private val preferencias = contexto.getSharedPreferences("avisos_admin", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun leer(): List<AvisoJson> = runCatching {
        json.decodeFromString<List<AvisoJson>>(preferencias.getString(CLAVE, null) ?: "[]")
    }.getOrDefault(emptyList())

    fun guardar(avisos: List<AvisoJson>) {
        preferencias.edit().putString(CLAVE, json.encodeToString(avisos)).apply()
    }

    private companion object {
        const val CLAVE = "lista"
    }
}
