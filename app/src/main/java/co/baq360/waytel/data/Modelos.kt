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
    /** "hotel" en las paradas frente a hoteles; "tarjeta" en los puntos de venta. */
    val tipo: String? = null,
    val hoteles: List<String> = emptyList(),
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
data class ArchivoRutas(val rutas: List<RutaJson>)

@Serializable
data class RutaJson(
    val id: String,
    val nombre: String,
    val destino: String,
    val color: String,
    val corredor: String? = null,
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
data class LugarJson(val nombre: String, val lat: Double, val lon: Double, val tipo: String)

/* ---------- Modelo que usa la app ---------- */

data class LatLon(val lat: Double, val lon: Double)

data class Estacion(
    val id: String,
    val nombre: String,
    val pos: LatLon,
    val esParadaHotel: Boolean,
    val tarjeta: TarjetaJson?,
)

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

enum class TipoDestino { HOTEL, LUGAR }

data class Destino(
    val nombre: String,
    val pos: LatLon,
    val tipo: TipoDestino,
    /** Dirección del hotel o tipo de lugar, para mostrar debajo del nombre. */
    val detalle: String?,
)

/** Todo lo que la app necesita para buscar rutas. */
class Red(
    val rutas: List<Ruta>,
    val estaciones: List<Estacion>,
    val destinos: List<Destino>,
) {
    val puntosTarjeta: List<Estacion> = estaciones.filter { it.tarjeta != null }
}
