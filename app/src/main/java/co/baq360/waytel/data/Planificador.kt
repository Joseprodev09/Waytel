package co.baq360.waytel.data

import kotlin.math.ceil
import kotlin.math.roundToInt

/** Un tramo del viaje. */
sealed class Paso {
    abstract val minutos: Int

    data class Caminar(
        val desde: LatLon,
        val hasta: LatLon,
        /** Nombre del punto de llegada (estación, hotel o lugar). */
        val haciaNombre: String,
        val metros: Int,
        override val minutos: Int,
    ) : Paso()

    data class Bus(
        val ruta: Ruta,
        val sube: Parada,
        val baja: Parada,
        override val minutos: Int,
        /** Espera estimada en la parada antes de que pase el bus. */
        val esperaMin: Int,
        /** Otras rutas que hacen exactamente el mismo tramo (por ejemplo R1 y B1 en la troncal). */
        val alternativas: List<Ruta> = emptyList(),
    ) : Paso() {
        val numParadas: Int get() = baja.indice - sube.indice
        val paradasIntermedias: List<Parada> get() = ruta.paradas.subList(sube.indice + 1, baja.indice)
    }
}

data class Opcion(
    val pasos: List<Paso>,
    /** Dónde comprar o recargar la tarjeta antes de subir (null si el viaje es solo a pie). */
    val puntoTarjeta: PuntoTarjeta?,
    /** Minutos a pie desde el origen hasta [puntoTarjeta]. */
    val minutosHastaTarjeta: Int,
    /** true si [puntoTarjeta] está en la misma parada donde subes. */
    val tarjetaEnLaParada: Boolean = false,
) {
    val totalMin: Int get() = pasos.sumOf { it.minutos + ((it as? Paso.Bus)?.esperaMin ?: 0) }
    val caminataMin: Int get() = pasos.filterIsInstance<Paso.Caminar>().sumOf { it.minutos }
    val buses: List<Paso.Bus> get() = pasos.filterIsInstance<Paso.Bus>()
    val transbordos: Int get() = (buses.size - 1).coerceAtLeast(0)
    val soloCaminando: Boolean get() = buses.isEmpty()
}

/**
 * Busca cómo llegar en bus desde un origen hasta un destino: rutas directas y
 * combinaciones con un transbordo, ordenadas por tiempo total.
 *
 * Todos los tiempos son estimados con valores fijos (ver constantes); no hay
 * información de buses en tiempo real.
 */
class Planificador(private val red: Red) {

    companion object {
        /** Las calles no van en línea recta: la distancia a pie se multiplica por este factor. */
        const val FACTOR_CAMINATA = 1.3
        const val METROS_POR_MINUTO_A_PIE = 75.0
        /** 22 km/h de velocidad comercial del bus. */
        const val METROS_POR_MINUTO_BUS = 22_000.0 / 60.0
        const val MINUTOS_POR_PARADA = 0.33
        const val ESPERA_MIN = 6
        const val ESPERA_TRANSBORDO_MIN = 5
        /** Distancia máxima a pie hasta una parada (ya multiplicada por el factor). */
        const val CAMINATA_MAXIMA = 1_300.0
        /** Si no aparece nada, se busca de nuevo permitiendo caminar más. */
        const val CAMINATA_AMPLIADA = 2_600.0
        /** Distancia máxima a pie entre dos paradas para hacer transbordo. */
        const val CAMINATA_TRANSBORDO = 400.0
        /** En la búsqueda ampliada se acepta caminar más entre dos rutas (p. ej. Pabellón de Cristal → Puerta de Oro). */
        const val CAMINATA_TRANSBORDO_AMPLIADA = 2_000.0
        /** Si el destino está a menos de esto, se ofrece ir caminando. */
        const val SOLO_CAMINAR_MAXIMO = 2_000.0
        const val MAX_OPCIONES = 4
    }

    /**
     * Parada de Transmetro más cercana a un punto y su distancia en línea recta (m).
     * Sirve para orientar cuando ninguna ruta llega caminando (aeropuerto, Puerto Colombia).
     */
    fun paradaMasCercana(pos: LatLon): Pair<Estacion, Double>? =
        red.rutas.flatMap { it.paradas }.map { it.estacion to Geo.distancia(pos, it.estacion.pos) }.minByOrNull { it.second }

    fun buscar(origen: LatLon, destino: Destino): List<Opcion> {
        val opciones = buscarCon(origen, destino, CAMINATA_MAXIMA, CAMINATA_TRANSBORDO)
            .ifEmpty { buscarCon(origen, destino, CAMINATA_AMPLIADA, CAMINATA_TRANSBORDO_AMPLIADA) }
            .ifEmpty { buscarDosTransbordos(origen, destino) }
            .toMutableList()

        val aPie = caminata(origen, destino.pos)
        if (aPie <= SOLO_CAMINAR_MAXIMO) {
            opciones += Opcion(listOf(pasoCaminar(origen, destino.pos, destino.nombre)), null, 0)
        }
        // Si dos opciones tardan casi lo mismo, primero la que tiene menos transbordos.
        val ordenadas = opciones.sortedWith(compareBy<Opcion> { it.totalMin + it.transbordos * 4 }.thenBy { it.caminataMin })
        return unirAlternativas(ordenadas).take(MAX_OPCIONES)
    }

    /**
     * Si dos opciones suben y bajan en las mismas paradas (solo cambia la ruta, como R1 y B1
     * en la troncal), se muestran como una sola: "R1 o B1".
     */
    private fun unirAlternativas(opciones: List<Opcion>): List<Opcion> {
        val firma = { o: Opcion -> o.buses.joinToString("|") { "${it.sube.estacion.id}>${it.baja.estacion.id}:${it.minutos}" } }
        val res = mutableListOf<Opcion>()
        val porFirma = HashMap<String, Int>()
        for (o in opciones) {
            val f = firma(o)
            val i = porFirma[f]
            if (f.isEmpty() || i == null) {
                porFirma[f] = res.size
                res += o
                continue
            }
            val base = res[i]
            var nBus = 0
            val pasos = base.pasos.map { p ->
                if (p !is Paso.Bus) return@map p
                val otra = o.buses[nBus++].ruta
                if (otra.id == p.ruta.id || p.alternativas.any { it.id == otra.id }) p else p.copy(alternativas = p.alternativas + otra)
            }
            res[i] = base.copy(pasos = pasos)
        }
        return res
    }

    private fun buscarCon(origen: LatLon, destino: Destino, maxCaminata: Double, maxTransbordo: Double): List<Opcion> {
        // Paradas a las que puedo llegar caminando, y paradas cerca del destino.
        val subir = red.rutas.associateWith { r -> r.paradas.filter { caminata(origen, it.estacion.pos) <= maxCaminata } }
        val bajar = red.rutas.associateWith { r -> r.paradas.filter { caminata(it.estacion.pos, destino.pos) <= maxCaminata } }

        // Mejor opción por combinación de rutas (para no repetir la misma ruta con otra parada).
        val mejores = LinkedHashMap<String, Opcion>() // conserva el orden de las rutas: resultados estables
        fun guardar(clave: String, o: Opcion) {
            val actual = mejores[clave]
            if (actual == null || o.totalMin < actual.totalMin) mejores[clave] = o
        }

        // 1) Directo: subo y bajo en la misma ruta.
        for (r in red.rutas) for (a in subir.getValue(r)) for (b in bajar.getValue(r)) {
            if (b.indice <= a.indice) continue
            val pasos = listOf(
                pasoCaminar(origen, a.estacion.pos, a.estacion.nombre),
                pasoBus(r, a, b, ESPERA_MIN),
                pasoCaminar(b.estacion.pos, destino.pos, destino.nombre),
            )
            guardar(r.id, conTarjeta(origen, pasos))
        }

        // 2) Un transbordo: ruta A hasta una parada k, camino (o no) hasta la parada m de la ruta B.
        for (ra in red.rutas) for (a in subir.getValue(ra)) {
            for (k in ra.paradas) {
                if (k.indice <= a.indice) continue
                for (rb in red.rutas) {
                    if (rb === ra) continue
                    val destinosB = bajar.getValue(rb)
                    if (destinosB.isEmpty()) continue
                    for (m in rb.paradas) {
                        val enlace = caminata(k.estacion.pos, m.estacion.pos)
                        if (enlace > maxTransbordo) continue
                        for (b in destinosB) {
                            if (b.indice <= m.indice) continue
                            val pasos = buildList {
                                add(pasoCaminar(origen, a.estacion.pos, a.estacion.nombre))
                                add(pasoBus(ra, a, k, ESPERA_MIN))
                                if (k.estacion.id != m.estacion.id) add(pasoCaminar(k.estacion.pos, m.estacion.pos, m.estacion.nombre))
                                add(pasoBus(rb, m, b, ESPERA_TRANSBORDO_MIN))
                                add(pasoCaminar(b.estacion.pos, destino.pos, destino.nombre))
                            }
                            guardar("${ra.id}>${rb.id}", conTarjeta(origen, pasos))
                        }
                    }
                }
            }
        }

        // Una combinación con transbordo no sirve si una de sus rutas ya llega sola en menos tiempo.
        val directas = mejores.filterKeys { '>' !in it }
        return mejores.filter { (clave, o) ->
            if ('>' !in clave) return@filter true
            val (ra, rb) = clave.split('>')
            val mejorDirecta = listOfNotNull(directas[ra], directas[rb]).minOfOrNull { it.totalMin }
            mejorDirecta == null || o.totalMin < mejorDirecta
        }.values.toList()
    }

    /**
     * Último recurso, para destinos lejanos (p. ej. del aeropuerto a Puerto Colombia):
     * tres buses con dos transbordos. Solo se usa si no hay nada más simple.
     */
    private fun buscarDosTransbordos(origen: LatLon, destino: Destino): List<Opcion> {
        val subir = red.rutas.associateWith { r -> r.paradas.filter { caminata(origen, it.estacion.pos) <= CAMINATA_AMPLIADA } }
        val bajar = red.rutas.associateWith { r -> r.paradas.filter { caminata(it.estacion.pos, destino.pos) <= CAMINATA_AMPLIADA } }
        // Enlaces de transbordo: desde cada parada, paradas de otras rutas a las que se puede caminar.
        val enlaces = HashMap<Pair<Ruta, Int>, List<Pair<Ruta, Parada>>>()
        for (r in red.rutas) for (p in r.paradas) {
            enlaces[r to p.indice] = red.rutas.filter { it !== r }.flatMap { o ->
                o.paradas.filter { caminata(p.estacion.pos, it.estacion.pos) <= CAMINATA_TRANSBORDO_AMPLIADA }.map { o to it }
            }
        }
        fun tramoCaminata(desde: Parada, hasta: Parada) =
            if (desde.estacion.id == hasta.estacion.id) emptyList() else listOf(pasoCaminar(desde.estacion.pos, hasta.estacion.pos, hasta.estacion.nombre))

        var mejor: Opcion? = null
        for (ra in red.rutas) for (a in subir.getValue(ra)) for (k in ra.paradas.drop(a.indice + 1)) {
            for ((rb, m) in enlaces.getValue(ra to k.indice)) for (n in rb.paradas.drop(m.indice + 1)) {
                for ((rc, q) in enlaces.getValue(rb to n.indice)) {
                    if (rc === ra) continue
                    for (b in bajar.getValue(rc)) {
                        if (b.indice <= q.indice) continue
                        val pasos = buildList {
                            add(pasoCaminar(origen, a.estacion.pos, a.estacion.nombre))
                            add(pasoBus(ra, a, k, ESPERA_MIN))
                            addAll(tramoCaminata(k, m))
                            add(pasoBus(rb, m, n, ESPERA_TRANSBORDO_MIN))
                            addAll(tramoCaminata(n, q))
                            add(pasoBus(rc, q, b, ESPERA_TRANSBORDO_MIN))
                            add(pasoCaminar(b.estacion.pos, destino.pos, destino.nombre))
                        }
                        val o = conTarjeta(origen, pasos)
                        if (mejor == null || o.totalMin < mejor.totalMin) mejor = o
                    }
                }
            }
        }
        return listOfNotNull(mejor)
    }

    /**
     * Agrega el punto de tarjeta: la taquilla de la estación donde subes o, si no tiene,
     * el punto de venta más cercano a tu origen.
     */
    private fun conTarjeta(origen: LatLon, todos: List<Paso>): Opcion {
        // Tramos a pie de pocos metros (la parada está en la puerta) no se muestran.
        val pasos = todos.filterNot { it is Paso.Caminar && it.metros < 40 }
        val primeraParada = (pasos.first { it is Paso.Bus } as Paso.Bus).sube.estacion
        if (primeraParada.tarjeta != null) {
            val p = PuntoTarjeta(primeraParada.nombre, primeraParada.pos, primeraParada.fuente)
            return Opcion(pasos, p, minutos(caminata(origen, p.pos)), tarjetaEnLaParada = true)
        }
        val cercano = red.puntosTarjeta.minByOrNull { caminata(origen, it.pos) }
        return Opcion(pasos, cercano, cercano?.let { minutos(caminata(origen, it.pos)) } ?: 0)
    }

    private fun pasoCaminar(desde: LatLon, hasta: LatLon, nombre: String): Paso.Caminar {
        val m = caminata(desde, hasta)
        return Paso.Caminar(desde, hasta, nombre, m.roundToInt(), minutos(m))
    }

    private fun pasoBus(r: Ruta, a: Parada, b: Parada, espera: Int): Paso.Bus {
        val min = (b.s - a.s) / METROS_POR_MINUTO_BUS + (b.indice - a.indice) * MINUTOS_POR_PARADA
        return Paso.Bus(r, a, b, ceil(min).toInt().coerceAtLeast(1), espera)
    }

    private fun caminata(a: LatLon, b: LatLon) = Geo.distancia(a, b) * FACTOR_CAMINATA

    private fun minutos(metros: Double) = ceil(metros / METROS_POR_MINUTO_A_PIE).toInt()
}
