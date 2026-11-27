package co.baq360.waytel.data

import kotlinx.serialization.Serializable

/*
 * Formato de los archivos JSON de assets/data/. Son los mismos datos de la web
 * BAQ360 (carpeta data/), copiados tal cual. Los campos que la app no usa se ignoran.
 */

@Serializable
data class ArchivoEstaciones(val estaciones: List<EstacionJson>)

@Serializable
data class EstacionJson(
    val id: String,
    val nombre: String,
    val lat: Double,
    val lon: Double,
    /** "estacion", "hotel" (paradero frente a un hotel) o "aprox" (paradero aproximado). */
    val tipo: String? = null,
    /** real, estimado, simulado o pendiente (de verificación). */
    val fuente: String = "real",
    val tarjeta: TarjetaJson? = null,
)

@Serializable
data class TarjetaJson(
    /** "existente" o "propuesto". */
    val estado: String = "",
    /** "taquilla", "pac" (Punto de Atención al Cliente) o "quiosco". */
    val tipo: String = "",
    val motivo: Map<String, String> = emptyMap(),
)

@Serializable
data class ArchivoCorredores(val corredores: List<CorredorJson>)

@Serializable
data class CorredorJson(
    val codigo: String,
    val color: String,
    val texto: String,
    val nombre: Map<String, String>,
    val descripcion: Map<String, String>,
    /** Puntos de referencia del corredor: sirven para saber qué señal seguir cerca de un lugar. */
    val anclas: List<List<Double>>,
)

@Serializable
data class ArchivoEncuentro(val puntos: List<PuntoEncuentroJson>)

@Serializable
data class PuntoEncuentroJson(
    val codigo: String,
    val nombre: String,
    val lat: Double,
    val lon: Double,
    /** basic, plus o smart */
    val nivel: String,
    /** info, agua, sanitarios, descanso, asistencia, tarjeta, residuos */
    val servicios: List<String>,
    val horario: String,
    val fuente: String = "simulado",
    /** rampa, bano_accesible, senal_tactil */
    val accesibilidad: List<String> = emptyList(),
    /** disponible, alta_demanda o contingencia */
    val estado: String = "disponible",
)

@Serializable
data class ArchivoArticulacion(val puntos: List<ArticulacionJson>)

/** Punto de articulación o lanzadera de evento (solo visible con un evento activo). */
@Serializable
data class ArticulacionJson(
    val codigo: String,
    val nombre: String,
    val lat: Double,
    val lon: Double,
    val corredor: String,
    /** lanzadera, retorno o park_ride */
    val tipo: String,
    val descripcion: Map<String, String>,
    val fuente: String = "simulado",
)

@Serializable
data class ArchivoCircuitos(val circuitos: List<CircuitoJson>)

/** Circuito Rumbo Explora: varios sitios turísticos que se recorren juntos. */
@Serializable
data class CircuitoJson(
    val id: String,
    val corredor: String,
    val nombre: Map<String, String>,
    val descripcion: Map<String, String>,
    /** Nombres de lugares de lugares.json, en el orden del recorrido. */
    val sitios: List<String>,
    val transporte: Map<String, String>,
    val aforo: Map<String, String>,
    val horario: Map<String, String>,
    val fuente: String = "simulado",
)

@Serializable
data class ArchivoSenales(val senales: List<SenalJson>)

/** Señal de orientación de un corredor (propuesta). */
@Serializable
data class SenalJson(
    val codigo: String,
    val corredor: String,
    val nombre: String,
    val lat: Double,
    val lon: Double,
    val tipo: String = "orientacion",
    val fuente: String = "simulado",
)

@Serializable
data class ArchivoComercios(val comercios: List<ComercioJson>)

@Serializable
data class ComercioJson(
    val nombre: String,
    val lat: Double,
    val lon: Double,
    val categoria: String,
    val descripcion: Map<String, String>,
    val fuente: String = "simulado",
    /** Circuito Rumbo Explora al que está vinculado (id de circuitos.json). */
    val circuito: String? = null,
    val horario: String? = null,
)

@Serializable
data class ArchivoAvisos(val avisos: List<AvisoJson>)

@Serializable
data class AvisoJson(
    val id: String,
    /** servicio, clima, restriccion o evento */
    val tipo: String,
    val fuente: String,
    val titulo: Map<String, String>,
    val texto: Map<String, String>,
    val fecha: String,
)

@Serializable
data class ArchivoRutas(val rutas: List<RutaJson>)

@Serializable
data class RutaJson(
    val id: String,
    val nombre: String,
    val destino: String,
    val color: String,
    val corredor: String? = null,
    val fuente: String = "real",
    val estaciones: List<String>,
    val trazado: List<PuntoJson>,
    val opera: Map<String, String> = emptyMap(),
    val cuando: Map<String, String> = emptyMap(),
)

@Serializable
data class PuntoJson(val lat: Double, val lon: Double, val via: String? = null, val cruce: String? = null)

@Serializable
data class ArchivoHoteles(val hoteles: List<HotelJson>)

@Serializable
data class HotelJson(val nombre: String, val lat: Double, val lon: Double, val direccion: String? = null)

@Serializable
data class ArchivoLugares(val lugares: List<LugarJson>)

@Serializable
data class LugarJson(
    val nombre: String,
    val lat: Double,
    val lon: Double,
    /** malecon, museo, monumento, plaza, parque, iglesia, teatro, estadio, zoo, historico, naturaleza, mirador, barrio, eventos o comercio */
    val tipo: String,
    val descripcion: Map<String, String> = emptyMap(),
)

/* ---------- Modelo que usa la app ---------- */

data class LatLon(val lat: Double, val lon: Double)

/** Estado de un elemento deshabilitado por el administrador. */
const val ESTADO_FUERA = "fuera_servicio"

/** De dónde sale un dato: la app siempre lo muestra para no confundir lo real con lo simulado. */
enum class Fuente {
    REAL, ESTIMADO, SIMULADO, PENDIENTE;

    companion object {
        fun de(texto: String?): Fuente = when (texto?.lowercase()) {
            "estimado" -> ESTIMADO
            "simulado" -> SIMULADO
            "pendiente" -> PENDIENTE
            else -> REAL
        }
    }
}

data class Estacion(
    val id: String,
    val nombre: String,
    val pos: LatLon,
    val esParadaHotel: Boolean,
    /** Paradero ubicado de forma aproximada (sin dato oficial). */
    val esAproximada: Boolean,
    val fuente: Fuente,
    val tarjeta: TarjetaJson?,
)

/** Corredor de orientación B01–B05: indica qué señalización seguir, no es una ruta de bus. */
data class Corredor(
    val codigo: String,
    val color: Long,
    val colorTexto: Long,
    val nombre: Map<String, String>,
    val descripcion: Map<String, String>,
    val anclas: List<LatLon>,
)

data class PuntoEncuentro(
    val codigo: String,
    val nombre: String,
    val pos: LatLon,
    /** esencial, integral o inteligente */
    val nivel: String,
    val servicios: List<String>,
    val horario: String,
    val fuente: Fuente,
    val accesibilidad: List<String> = emptyList(),
    /** disponible, alta_demanda, contingencia o fuera_servicio */
    val estado: String = "disponible",
    /** Fecha de la última actualización (AAAA-MM-DD), null si viene de los datos iniciales. */
    val actualizado: String? = null,
)

/** Señal de orientación en la vía. */
data class Senal(
    val codigo: String,
    val corredor: String,
    val nombre: String,
    val pos: LatLon,
    val tipo: String,
    val fuente: Fuente,
    val estado: String = "disponible",
    val actualizado: String? = null,
)

data class Articulacion(
    val codigo: String,
    val nombre: String,
    val pos: LatLon,
    val corredor: String,
    val tipo: String,
    val descripcion: Map<String, String>,
    val fuente: Fuente,
)

data class Circuito(
    val id: String,
    val corredor: String,
    val nombre: Map<String, String>,
    val descripcion: Map<String, String>,
    val sitios: List<Destino>,
    val transporte: Map<String, String>,
    val aforo: Map<String, String>,
    val horario: Map<String, String>,
    val fuente: Fuente,
)

data class Comercio(
    val nombre: String,
    val pos: LatLon,
    val categoria: String,
    val descripcion: Map<String, String>,
    val fuente: Fuente,
    val circuito: String? = null,
    val horario: String? = null,
    val estado: String = "disponible",
    val actualizado: String? = null,
)

data class Aviso(
    val id: String,
    val tipo: String,
    val fuente: Fuente,
    val titulo: Map<String, String>,
    val texto: Map<String, String>,
    val fecha: String,
    /** true si lo publicó un administrador desde la app (se puede borrar). */
    val delAdmin: Boolean = false,
)

/** Lugar donde se compra o recarga la tarjeta del bus. */
data class PuntoTarjeta(val nombre: String, val pos: LatLon, val fuente: Fuente)

/** Una parada dentro de una ruta: [s] son los metros recorridos desde el inicio de la ruta. */
data class Parada(val estacion: Estacion, val s: Double, val indice: Int)

class Ruta(
    val id: String,
    val nombre: String,
    val destino: String,
    /** Color en formato ARGB, listo para Compose: Color(ruta.color). */
    val color: Long,
    val puntos: List<LatLon>,
    /** Distancia acumulada (m) hasta cada punto de [puntos]. */
    val acumulado: DoubleArray,
    val paradas: List<Parada>,
    val opera: Map<String, String>,
    val cuando: Map<String, String>,
) {
    val total: Double get() = acumulado.last()

    /** Puntos del trazado entre dos distancias, para dibujar solo el tramo en bus. */
    fun tramo(desde: Double, hasta: Double): List<LatLon> {
        val res = mutableListOf(posicionEn(desde))
        for (i in puntos.indices) if (acumulado[i] > desde && acumulado[i] < hasta) res += puntos[i]
        res += posicionEn(hasta)
        return res
    }

    fun posicionEn(s: Double): LatLon {
        var i = 1
        while (i < acumulado.size - 1 && acumulado[i] < s) i++
        val a = puntos[i - 1]
        val b = puntos[i]
        val largo = acumulado[i] - acumulado[i - 1]
        val t = if (largo > 0) ((s - acumulado[i - 1]) / largo).coerceIn(0.0, 1.0) else 0.0
        return LatLon(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
    }
}

enum class TipoDestino { HOTEL, LUGAR, ENCUENTRO, COMERCIO }

data class Destino(
    val nombre: String,
    val pos: LatLon,
    val tipo: TipoDestino,
    /** Dirección del hotel o tipo de lugar, para mostrar debajo del nombre. */
    val detalle: String?,
    val fuente: Fuente = Fuente.REAL,
    /** Descripción corta del sitio turístico (es/en). */
    val descripcion: Map<String, String> = emptyMap(),
    /** disponible o fuera_servicio (cerrado temporalmente). */
    val estado: String = "disponible",
    /** Alojamiento: disponibilidad REPORTADA por el establecimiento (con_cupos, pocos_cupos, sin_cupos); null = sin reporte. */
    val disponibilidad: String? = null,
    val horario: String? = null,
    val actualizado: String? = null,
)

/** Todo lo que la app muestra: rutas, paradas, destinos, corredores, puntos Encuentro, comercios y avisos. */
class Red(
    val rutas: List<Ruta>,
    val estaciones: List<Estacion>,
    val destinos: List<Destino>,
    val corredores: List<Corredor>,
    val encuentro: List<PuntoEncuentro>,
    val comercios: List<Comercio>,
    val avisos: List<Aviso>,
    val articulacion: List<Articulacion> = emptyList(),
    val circuitos: List<Circuito> = emptyList(),
    val senales: List<Senal> = emptyList(),
    /** Rutas suspendidas por el administrador (no se usan para planear viajes). */
    val rutasSuspendidas: List<Ruta> = emptyList(),
) {
    /** Taquillas reales de las estaciones y puntos Encuentro que venden la tarjeta (sin los que están fuera de servicio). */
    val puntosTarjeta: List<PuntoTarjeta> =
        estaciones.filter { it.tarjeta != null }.distinctBy { it.id }.map { PuntoTarjeta(it.nombre, it.pos, it.fuente) } +
            encuentro.filter { "tarjeta" in it.servicios && it.estado != ESTADO_FUERA }.map { PuntoTarjeta(it.nombre, it.pos, it.fuente) }

    /** Copia con otros datos (los ajustes del administrador). */
    fun copia(
        rutas: List<Ruta> = this.rutas,
        destinos: List<Destino> = this.destinos,
        encuentro: List<PuntoEncuentro> = this.encuentro,
        comercios: List<Comercio> = this.comercios,
        senales: List<Senal> = this.senales,
        rutasSuspendidas: List<Ruta> = this.rutasSuspendidas,
    ) = Red(rutas, estaciones, destinos, corredores, encuentro, comercios, avisos, articulacion, circuitos, senales, rutasSuspendidas)

    /** Corredor de orientación más cercano a un punto (el de la señalización que verá el visitante). */
    fun corredor(codigo: String): Corredor? = corredores.firstOrNull { it.codigo == codigo }

    fun corredorDe(pos: LatLon): Corredor? =
        corredores.minByOrNull { c -> c.anclas.minOf { Geo.distancia(it, pos) } }
}
