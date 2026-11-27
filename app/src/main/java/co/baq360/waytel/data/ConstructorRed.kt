package co.baq360.waytel.data

import kotlinx.serialization.json.Json

/** Textos JSON de assets/data/, uno por archivo. */
data class TextosDatos(
    val estaciones: String,
    val rutas: String,
    val hoteles: String,
    val lugares: String,
    val corredores: String,
    val encuentro: String,
    val comercios: String,
    val avisos: String,
    val articulacion: String = """{"puntos":[]}""",
    val circuitos: String = """{"circuitos":[]}""",
    val senales: String = """{"senales":[]}""",
)

/**
 * Convierte los datos de assets/data/ en una [Red] lista para usar.
 * No depende de Android, por eso también se usa en las pruebas.
 */
object ConstructorRed {
    private val json = Json { ignoreUnknownKeys = true }

    fun construir(t: TextosDatos): Red = construir(
        json.decodeFromString<ArchivoEstaciones>(t.estaciones).estaciones,
        json.decodeFromString<ArchivoRutas>(t.rutas).rutas,
        json.decodeFromString<ArchivoHoteles>(t.hoteles).hoteles,
        json.decodeFromString<ArchivoLugares>(t.lugares).lugares,
        json.decodeFromString<ArchivoCorredores>(t.corredores).corredores,
        json.decodeFromString<ArchivoEncuentro>(t.encuentro).puntos,
        json.decodeFromString<ArchivoComercios>(t.comercios).comercios,
        json.decodeFromString<ArchivoAvisos>(t.avisos).avisos,
        json.decodeFromString<ArchivoArticulacion>(t.articulacion).puntos,
        json.decodeFromString<ArchivoCircuitos>(t.circuitos).circuitos,
        json.decodeFromString<ArchivoSenales>(t.senales).senales,
    )

    fun construir(
        estacionesJson: List<EstacionJson>,
        rutasJson: List<RutaJson>,
        hotelesJson: List<HotelJson>,
        lugaresJson: List<LugarJson>,
        corredoresJson: List<CorredorJson>,
        encuentroJson: List<PuntoEncuentroJson>,
        comerciosJson: List<ComercioJson>,
        avisosJson: List<AvisoJson>,
        articulacionJson: List<ArticulacionJson> = emptyList(),
        circuitosJson: List<CircuitoJson> = emptyList(),
        senalesJson: List<SenalJson> = emptyList(),
    ): Red {
        val estaciones = estacionesJson.map {
            Estacion(
                id = it.id,
                nombre = it.nombre,
                pos = LatLon(it.lat, it.lon),
                esParadaHotel = it.tipo == "hotel",
                esAproximada = it.tipo == "aprox" || Fuente.de(it.fuente) == Fuente.PENDIENTE,
                fuente = Fuente.de(it.fuente),
                tarjeta = it.tarjeta,
            )
        }
        val porId = estaciones.associateBy { it.id }
        val rutas = rutasJson.map { crearRuta(it, porId) }

        val hoteles = hotelesJson.map { Destino(it.nombre, LatLon(it.lat, it.lon), TipoDestino.HOTEL, it.direccion) }
        val lugares = lugaresJson
            .filter { it.tipo != "arroyo" } // los arroyos son un peligro, no un destino
            .map { Destino(it.nombre, LatLon(it.lat, it.lon), TipoDestino.LUGAR, it.tipo, descripcion = it.descripcion) }
        val destinos = (hoteles.distinctBy { it.nombre } + lugares).sortedBy { it.nombre }

        val corredores = corredoresJson.map { c ->
            Corredor(c.codigo, colorArgb(c.color), colorArgb(c.texto), c.nombre, c.descripcion, c.anclas.map { LatLon(it[0], it[1]) })
        }
        val encuentro = encuentroJson.map {
            PuntoEncuentro(
                it.codigo, it.nombre, LatLon(it.lat, it.lon), it.nivel, it.servicios, it.horario, Fuente.de(it.fuente),
                it.accesibilidad, it.estado,
            )
        }
        val comercios = comerciosJson.map { Comercio(it.nombre, LatLon(it.lat, it.lon), it.categoria, it.descripcion, Fuente.de(it.fuente), it.circuito, it.horario) }
        val avisos = avisosJson.map { aviso(it) }

        val articulacion = articulacionJson.map {
            Articulacion(it.codigo, it.nombre, LatLon(it.lat, it.lon), it.corredor, it.tipo, it.descripcion, Fuente.de(it.fuente))
        }
        val porNombre = destinos.associateBy { it.nombre }
        val circuitos = circuitosJson.map { c ->
            Circuito(
                c.id, c.corredor, c.nombre, c.descripcion,
                c.sitios.mapNotNull { porNombre[it] },
                c.transporte, c.aforo, c.horario, Fuente.de(c.fuente),
            )
        }

        val senales = senalesJson.map { Senal(it.codigo, it.corredor, it.nombre, LatLon(it.lat, it.lon), it.tipo, Fuente.de(it.fuente)) }

        return Red(rutas, estaciones, destinos, corredores, encuentro, comercios, avisos, articulacion, circuitos, senales)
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

    fun aviso(a: AvisoJson, delAdmin: Boolean = false) =
        Aviso(a.id, a.tipo, Fuente.de(a.fuente), a.titulo, a.texto, a.fecha, delAdmin)

    /** "#1565C0" → 0xFF1565C0 */
    fun colorArgb(hex: String): Long = 0xFF000000L or hex.removePrefix("#").toLong(16)
}
