package co.baq360.waytel

import co.baq360.waytel.data.ConstructorRed
import co.baq360.waytel.data.Escenario
import co.baq360.waytel.data.EstadoAccion
import co.baq360.waytel.data.Fuente
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Planificador
import co.baq360.waytel.data.rutasPorParada
import co.baq360.waytel.data.Red
import co.baq360.waytel.data.Sentido
import co.baq360.waytel.data.Simulador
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
            TextosDatos(leer("estaciones"), leer("rutas"), leer("hoteles"), leer("lugares"), leer("corredores"), leer("encuentro"), leer("comercios"), leer("avisos"),
                leer("articulacion"), leer("circuitos"),
            ),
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

    @Test
    fun losServiciosEncuentroQuedanDentroDelDistrito() {
        // Nada en Soledad (sur de la Murillo, al oriente) ni en Puerto Colombia (occidente).
        assertTrue(red.encuentro.none { (it.pos.lat < 10.9235 && it.pos.lon > -74.81) || it.pos.lon < -74.875 })
        assertTrue(red.encuentro.all { it.nivel in setOf("esencial", "integral", "inteligente") })
    }

    @Test
    fun losCircuitosYLaArticulacionCarganCompletos() {
        assertEquals(3, red.circuitos.size)
        assertTrue(red.circuitos.all { it.sitios.size >= 5 })
        assertEquals(6, red.articulacion.size)
    }

    @Test
    fun elSimuladorReproduceElEjemploDelDocumento() {
        val r = Simulador.simular(Escenario.EVENTO_MAYOR, Sentido.IDA, 65, 2)
        assertEquals(42_250, r.demanda)
        assertEquals(30_800, r.ofertaLibre)
        assertEquals(11_450, r.deficit)
        assertEquals(82, r.viajes)
        // El retorno concentrado tiene más déficit que la ida escalonada.
        assertTrue(Simulador.simular(Escenario.EVENTO_MAYOR, Sentido.RETORNO, 65, 2).deficit > r.deficit)
    }

    @Test
    fun laBrechaSoloBajaConEjecucionVerificada() {
        val r = Simulador.simular(Escenario.EVENTO_MAYOR, Sentido.IDA, 65, 2)
        val acciones = Simulador.accionesSugeridas(r)
        assertEquals(r.deficit, Simulador.brechaRestante(r.deficit, acciones.map { it.copy(estado = EstadoAccion.RECURSO_CONFIRMADO) }))
        assertEquals(0, Simulador.brechaRestante(r.deficit, acciones.map { it.copy(estado = EstadoAccion.VERIFICADA) }))
    }

    @Test
    fun hayParadasAureaEnLasRutas() {
        assertEquals(10, red.encuentro.count { it.nombre.startsWith("Parada Áurea") })
        assertTrue(red.rutasPorParada().getValue("ps").any { it.id == "R1" })
    }
}
