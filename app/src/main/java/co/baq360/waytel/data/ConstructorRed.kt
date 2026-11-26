package co.baq360.waytel.data

import kotlinx.serialization.json.Json

/**
 * Convierte los textos JSON de assets/data/ en una [Red] lista para buscar rutas.
 * No depende de Android, por eso también se usa en las pruebas.
 */
object ConstructorRed {
    private val json = Json { ignoreUnknownKeys = true }

    /** Lugares de la lista de estaciones que también se ofrecen como destino turístico. */
    private val ESTACIONES_TURISTICAS = listOf("pdc", "pdo", "vdc", "adu", "mdc", "vam", "tpm", "eco", "pco", "bv")

    fun construir(estacionesJson: String, rutasJson: String, hotelesJson: String, lugaresJson: String): Red =
        construir(
            json.decodeFromString<ArchivoEstaciones>(estacionesJson).estaciones,
            json.decodeFromString<ArchivoRutas>(rutasJson).rutas,
            json.decodeFromString<ArchivoHoteles>(hotelesJson).hoteles,
            json.decodeFromString<ArchivoLugares>(lugaresJson).lugares,
        )

    fun construir(
        estacionesJson: List<EstacionJson>,
        rutasJson: List<RutaJson>,
        hotelesJson: List<HotelJson>,
        lugaresJson: List<LugarJson>,
    ): Red {
        val estaciones = estacionesJson.map {
            Estacion(it.id, it.nombre, LatLon(it.lat, it.lon), it.tipo == "hotel", it.tarjeta)
        }
        val porId = estaciones.associateBy { it.id }
        val rutas = rutasJson.map { crearRuta(it, porId) }

        val hoteles = hotelesJson.map {
            Destino(it.nombre, LatLon(it.lat, it.lon), TipoDestino.HOTEL, it.direccion)
        }
        val lugares = lugaresJson
            .filter { it.tipo != "arroyo" } // los arroyos se marcan como peligro, no como destino
            .map { Destino(it.nombre, LatLon(it.lat, it.lon), TipoDestino.LUGAR, it.tipo) }
        val extra = ESTACIONES_TURISTICAS.mapNotNull { porId[it] }
            .filter { e -> lugares.none { Geo.distancia(it.pos, e.pos) < 400 } }
            .map { Destino(it.nombre, it.pos, TipoDestino.LUGAR, "lugar") }

        val destinos = (hoteles.distinctBy { it.nombre } + lugares + extra).sortedBy { it.nombre }
        return Red(rutas, estaciones, destinos)
    }

    private fun crearRuta(r: RutaJson, porId: Map<String, Estacion>): Ruta {
        val puntos = r.trazado.map { LatLon(it.lat, it.lon) }
        val acumulado = DoubleArray(puntos.size)
        for (i in 1 until puntos.size) acumulado[i] = acumulado[i - 1] + Geo.distancia(puntos[i - 1], puntos[i])
        val total = acumulado.last()

        // Cada parada se ubica sobre el trazado. La búsqueda solo avanza (nunca retrocede)
        // para que en los circuitos, que pasan dos veces por la misma calle, las paradas
        // queden en orden.
        var anterior = 0.0
        val paradas = r.estaciones.mapIndexed { i, id ->
            val e = porId[id] ?: error("La estación \"$id\" de la ruta ${r.id} no existe")
            var s = proyectar(e.pos, puntos, acumulado, anterior)
            if (i == 0) s = 0.0
            if (i == r.estaciones.lastIndex) s = total
            anterior = s
            Parada(e, s, i)
        }
        return Ruta(r.id, r.nombre, r.destino, colorArgb(r.color), puntos, acumulado, paradas, r.opera, r.cuando)
    }

    private fun proyectar(p: LatLon, puntos: List<LatLon>, acumulado: DoubleArray, desde: Double): Double {
        val px = Geo.x(p)
        val py = Geo.y(p)
        var mejorD = Double.MAX_VALUE
        var mejorS = desde
        for (i in 1 until puntos.size) {
            if (acumulado[i] < desde) continue
            val ax = Geo.x(puntos[i - 1]); val ay = Geo.y(puntos[i - 1])
            val dx = Geo.x(puntos[i]) - ax; val dy = Geo.y(puntos[i]) - ay
            val l2 = dx * dx + dy * dy
            val t = if (l2 > 0) (((px - ax) * dx + (py - ay) * dy) / l2).coerceIn(0.0, 1.0) else 0.0
            val d = Math.hypot(ax + t * dx - px, ay + t * dy - py)
            val s = acumulado[i - 1] + t * (acumulado[i] - acumulado[i - 1])
            if (d < mejorD && s >= desde) {
                mejorD = d
                mejorS = s
            }
        }
        return mejorS
    }

    /** "#1565C0" → 0xFF1565C0 */
    fun colorArgb(hex: String): Long = 0xFF000000L or hex.removePrefix("#").toLong(16)
}
