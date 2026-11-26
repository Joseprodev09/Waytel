package co.baq360.waytel

import co.baq360.waytel.data.ConstructorRed
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Paso
import co.baq360.waytel.data.Planificador
import co.baq360.waytel.data.Red
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pruebas del buscador de rutas con los datos reales de assets/data.
 * Se ejecutan con:  ./gradlew test
 */
class PlanificadorTest {
    private val red: Red by lazy {
        fun leer(n: String) = File("src/main/assets/data/$n.json").readText()
        ConstructorRed.construir(leer("estaciones"), leer("rutas"), leer("hoteles"), leer("lugares"))
    }
    private val planificador by lazy { Planificador(red) }
    private fun destino(nombre: String) = red.destinos.first { it.nombre == nombre }

    private val aeropuerto = LatLon(10.8866, -74.7766)

    @Test
    fun lasParadasDeCadaRutaQuedanEnOrden() {
        for (r in red.rutas) for (i in 1 until r.paradas.size) {
            assertTrue("${r.id}: ${r.paradas[i].estacion.nombre}", r.paradas[i].s > r.paradas[i - 1].s)
        }
    }

    @Test
    fun delAeropuertoAlEstadioSugiereB01AyLaTroncal() {
        val mejor = planificador.buscar(aeropuerto, destino("Estadio Metropolitano")).first()
        assertEquals(listOf("B01-A", "R1"), mejor.buses.map { it.ruta.id })
        // R1 y B1 hacen el mismo tramo: se muestran juntas.
        assertEquals(listOf("B1"), mejor.buses[1].alternativas.map { it.id })
    }

    @Test
    fun delAeropuertoSeCompraLaTarjetaEnElAeropuerto() {
        val o = planificador.buscar(aeropuerto, destino("Hotel El Prado")).first()
        assertEquals("aer", o.puntoTarjeta?.id)
    }

    @Test
    fun aPuertoColombiaHayRutaConTransbordoCaminando() {
        val elPrado = LatLon(10.99916, -74.80031)
        val o = planificador.buscar(elPrado, destino("Muelle de Puerto Colombia")).first()
        assertEquals(listOf("B03", "B04"), o.buses.map { it.ruta.id })
        assertTrue(o.pasos.any { it is Paso.Caminar && it.haciaNombre.contains("Puerta de Oro") })
    }

    @Test
    fun siElDestinoEstaCercaSeOfreceIrCaminando() {
        val cercaDelPrado = LatLon(10.9985, -74.8010)
        val opciones = planificador.buscar(cercaDelPrado, destino("Hotel El Prado"))
        assertTrue(opciones.any { it.soloCaminando })
    }
}
