package co.baq360.waytel.data

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Cálculos de distancia. Barranquilla ocupa pocos kilómetros, así que basta con
 * una proyección plana local en metros (el mismo método que usa la web).
 */
object Geo {
    private const val LAT0 = 10.95
    private val KX = 111_320.0 * cos(LAT0 * PI / 180.0)
    private const val KY = 110_574.0

    /** Centro aproximado de Barranquilla, para saber si el usuario está en la ciudad. */
    val CENTRO = LatLon(10.9685, -74.7813)

    fun x(p: LatLon) = (p.lon + 74.79) * KX
    fun y(p: LatLon) = (p.lat - LAT0) * KY

    /** Distancia en línea recta, en metros. */
    fun distancia(a: LatLon, b: LatLon): Double = hypot(x(a) - x(b), y(a) - y(b))
}
