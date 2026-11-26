package co.baq360.waytel

import co.baq360.waytel.data.ConstructorRed
import co.baq360.waytel.data.Fuente
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Planificador
import co.baq360.waytel.data.Red
import co.baq360.waytel.data.TextosDatos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pruebas del buscador de rutas con los datos de assets/data.
 * Se ejecutan con:  ./gradlew test
 */
class PlanificadorTest {
    private val red: Red by lazy {
        fun leer(n: String) = File("src/main/assets/data/$n.json").readText()
        ConstructorRed.construir(
            TextosDatos(leer("estaciones"), leer("rutas"), leer("hoteles"), leer("lugares"), leer("corredores"), leer("encuentro"), leer("comercios"), leer("avisos")),
        )
    }
    private val planificador by lazy { Planificador(red) }
    private fun destino(nombre: String) = red.destinos.first { it.nombre == nombre }

    private val portal = LatLon(10.90742, -74.80030)
    private val joeArroyo = LatLon(10.99467, -74.80772)
    private val aeropuerto = LatLon(10.88660, -74.77660)

    @Test
    fun lasParadasDeCadaRutaQuedanEnOrden() {
        for (r in red.rutas) for (i in 1 until r.paradas.size) {
            assertTrue("${r.id}: ${r.paradas[i].estacion.nombre}", r.paradas[i].s > r.paradas[i - 1].s)
        }
    }

    @Test
    fun delPortalAlEstadioVaPorLaTroncalYCompraLaTarjetaAlli() {
        val mejor = planificador.buscar(portal, destino("Estadio Metropolitano")).first()
        assertEquals(listOf("R1"), mejor.buses.map { it.ruta.id })
        assertEquals(listOf("B1"), mejor.buses[0].alternativas.map { it.id }) // mismo tramo: "R1 o B1"
        assertTrue(mejor.tarjetaEnLaParada)
        assertEquals(Fuente.REAL, mejor.puntoTarjeta?.fuente)
    }

    @Test
    fun deJoeArroyoAlMaleconTomaLaRutaGM() {
        val mejor = planificador.buscar(joeArroyo, destino("Gran Malecón del Río")).first()
        assertEquals(listOf("GM"), mejor.buses.map { it.ruta.id })
    }

    @Test
    fun delAeropuertoNoSeInventaUnaRuta() {
        // Transmetro no llega al aeropuerto: no hay opciones y se orienta hacia la parada más cercana.
        assertTrue(planificador.buscar(aeropuerto, destino("Hotel El Prado")).isEmpty())
        val cercana = planificador.paradaMasCercana(aeropuerto)
        assertEquals("Portal de Soledad", cercana?.first?.nombre)
    }

    @Test
    fun cadaDestinoTieneCorredorYLosPuntosEncuentroSonSimulados() {
        assertEquals("B02", red.corredorDe(destino("Estadio Metropolitano").pos)?.codigo)
        assertEquals("B04", red.corredorDe(destino("Ventana al Mundo").pos)?.codigo)
        assertTrue(red.encuentro.isNotEmpty() && red.encuentro.all { it.fuente == Fuente.SIMULADO })
    }
}
