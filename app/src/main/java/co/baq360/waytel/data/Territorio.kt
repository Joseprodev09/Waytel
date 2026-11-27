package co.baq360.waytel.data

import kotlinx.serialization.Serializable

/*
 * BAQ Pulso · Gestión territorial.
 *
 * Los datos de la app (assets/data) son la base. El administrador no los borra: guarda AJUSTES
 * (editar, habilitar o deshabilitar) y ELEMENTOS NUEVOS, que se aplican sobre la base cada vez
 * que se arma la red del portal ciudadano. Así un cambio autorizado se ve de inmediato en el mapa.
 */

/** Categorías de elementos que el administrador gestiona desde un solo lugar. */
@Serializable
enum class Categoria { ENCUENTRO, ALOJAMIENTO, TURISMO, COMERCIO, SENAL, RUTA }

/** Ajuste (o elemento nuevo) del administrador. Los campos null conservan el valor de la base. */
@Serializable
data class AjusteElemento(
    /** Código del punto Encuentro o señal, "H:<nombre>" hotel, "L:<nombre>" lugar, "C:<nombre>" comercio, id de ruta; "N-…" si es nuevo. */
    val id: String,
    val categoria: Categoria,
    val nombre: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val horario: String? = null,
    val servicios: List<String>? = null,
    /** disponible, alta_demanda, contingencia (los deshabilitados quedan fuera_servicio). */
    val estado: String? = null,
    val habilitado: Boolean = true,
    /** Alojamiento: con_cupos, pocos_cupos, sin_cupos o "" (sin reporte). */
    val disponibilidad: String? = null,
    /** Tipo de lugar, categoría de comercio o corredor de la señal (para elementos nuevos). */
    val detalle: String? = null,
    val nuevo: Boolean = false,
    /** AAAA-MM-DD */
    val actualizado: String,
)

object Territorio {
    fun idDe(d: Destino): String = (if (d.tipo == TipoDestino.HOTEL) "H:" else "L:") + d.nombre
    fun idDe(c: Comercio): String = "C:" + c.nombre

    private fun estadoDe(a: AjusteElemento, base: String): String = if (!a.habilitado) ESTADO_FUERA else a.estado ?: base.takeIf { it != ESTADO_FUERA } ?: "disponible"

    /** Aplica los ajustes y los elementos nuevos del administrador a la red base. */
    fun aplicar(red: Red, ajustes: List<AjusteElemento>): Red {
        if (ajustes.isEmpty()) return red
        val porId = ajustes.associateBy { it.id }

        val encuentro = red.encuentro.map { p ->
            val a = porId[p.codigo] ?: return@map p
            p.copy(
                nombre = a.nombre ?: p.nombre,
                pos = if (a.lat != null && a.lon != null) LatLon(a.lat, a.lon) else p.pos,
                horario = a.horario ?: p.horario,
                servicios = a.servicios ?: p.servicios,
                estado = estadoDe(a, p.estado),
                actualizado = a.actualizado,
            )
        } + ajustes.filter { it.nuevo && it.categoria == Categoria.ENCUENTRO && it.lat != null && it.lon != null }.map { a ->
            PuntoEncuentro(
                a.id, a.nombre ?: a.id, LatLon(a.lat!!, a.lon!!), a.detalle ?: "esencial", a.servicios.orEmpty(),
                a.horario ?: "", Fuente.PENDIENTE, emptyList(), estadoDe(a, "disponible"), a.actualizado,
            )
        }

        val destinos = red.destinos.map { d ->
            val a = porId[idDe(d)] ?: return@map d
            d.copy(
                nombre = a.nombre ?: d.nombre,
                pos = if (a.lat != null && a.lon != null) LatLon(a.lat, a.lon) else d.pos,
                estado = estadoDe(a, d.estado),
                disponibilidad = a.disponibilidad?.ifBlank { null } ?: d.disponibilidad.takeIf { a.disponibilidad == null },
                horario = a.horario ?: d.horario,
                actualizado = a.actualizado,
            )
        } + ajustes.filter { it.nuevo && (it.categoria == Categoria.ALOJAMIENTO || it.categoria == Categoria.TURISMO) && it.lat != null && it.lon != null }.map { a ->
            val hotel = a.categoria == Categoria.ALOJAMIENTO
            Destino(
                a.nombre ?: a.id, LatLon(a.lat!!, a.lon!!), if (hotel) TipoDestino.HOTEL else TipoDestino.LUGAR,
                a.detalle, Fuente.PENDIENTE, estado = estadoDe(a, "disponible"),
                disponibilidad = a.disponibilidad?.ifBlank { null }, horario = a.horario, actualizado = a.actualizado,
            )
        }

        val comercios = red.comercios.map { c ->
            val a = porId[idDe(c)] ?: return@map c
            c.copy(
                nombre = a.nombre ?: c.nombre,
                pos = if (a.lat != null && a.lon != null) LatLon(a.lat, a.lon) else c.pos,
                horario = a.horario ?: c.horario,
                estado = estadoDe(a, c.estado),
                actualizado = a.actualizado,
            )
        } + ajustes.filter { it.nuevo && it.categoria == Categoria.COMERCIO && it.lat != null && it.lon != null }.map { a ->
            Comercio(
                a.nombre ?: a.id, LatLon(a.lat!!, a.lon!!), a.detalle ?: "comercio", emptyMap(), Fuente.PENDIENTE,
                horario = a.horario, estado = estadoDe(a, "disponible"), actualizado = a.actualizado,
            )
        }

        val senales = red.senales.map { s ->
            val a = porId[s.codigo] ?: return@map s
            s.copy(
                nombre = a.nombre ?: s.nombre,
                pos = if (a.lat != null && a.lon != null) LatLon(a.lat, a.lon) else s.pos,
                estado = estadoDe(a, s.estado),
                actualizado = a.actualizado,
            )
        } + ajustes.filter { it.nuevo && it.categoria == Categoria.SENAL && it.lat != null && it.lon != null }.map { a ->
            Senal(a.id, a.detalle ?: "", a.nombre ?: a.id, LatLon(a.lat!!, a.lon!!), "orientacion", Fuente.PENDIENTE, estadoDe(a, "disponible"), a.actualizado)
        }

        // Rutas suspendidas: no se usan para planear viajes y se informan en la vista pública.
        val suspendidas = ajustes.filter { it.categoria == Categoria.RUTA && !it.habilitado }.map { it.id }.toSet()
        val todas = red.rutas + red.rutasSuspendidas
        return red.copia(
            rutas = todas.filter { it.id !in suspendidas },
            destinos = destinos,
            encuentro = encuentro,
            comercios = comercios,
            senales = senales,
            rutasSuspendidas = todas.filter { it.id in suspendidas },
        )
    }
}

/* ------------------------------ Reportes ciudadanos ------------------------------ */

/** Problema reportado por un ciudadano. Se revisa antes de publicarse como información oficial. */
@Serializable
data class ReporteCiudadano(
    val id: String,
    /** senalizacion, accesibilidad, infraestructura o servicio */
    val categoria: String,
    val descripcion: String,
    val lugar: String,
    val lat: Double? = null,
    val lon: Double? = null,
    /** AAAA-MM-DD */
    val fecha: String,
    /** pendiente, publicado o descartado */
    val estado: String = "pendiente",
)

object Reportes {
    val CATEGORIAS = listOf("senalizacion", "accesibilidad", "infraestructura", "servicio")
    const val MIN_DESCRIPCION = 10

    /** Devuelve la lista de errores de validación (vacía si el reporte es válido). */
    fun validar(categoria: String, descripcion: String, lugar: String): List<String> = buildList {
        if (categoria !in CATEGORIAS) add("categoria")
        if (descripcion.trim().length < MIN_DESCRIPCION) add("descripcion")
        if (lugar.isBlank()) add("lugar")
    }
}
