package co.baq360.waytel

import co.baq360.waytel.data.ConstructorRed
import co.baq360.waytel.data.AjusteElemento
import co.baq360.waytel.data.Categoria
import co.baq360.waytel.data.ESTADO_FUERA
import co.baq360.waytel.data.EstadoIntervencion
import co.baq360.waytel.data.Gestion
import co.baq360.waytel.data.Intervencion
import co.baq360.waytel.data.Servicios
import co.baq360.waytel.data.Territorio
import co.baq360.waytel.data.Fuente
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Planificador
import co.baq360.waytel.data.rutasPorParada
import co.baq360.waytel.data.Red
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
                leer("articulacion"), leer("circuitos"), leer("senales"),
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
    fun elSimuladorReproduceElEscenarioDeDemostracion() {
        val r = Simulador.evaluarTodo(Simulador.escenarioDemo()).associateBy { it.servicio.clave }
        val ida = r.getValue("transporte_ida")
        assertEquals(42_250.0, ida.demanda, 0.0)
        assertEquals(30_800.0, ida.libre!!, 0.0)
        assertEquals(11_450.0, ida.deficit!!, 0.0)
        assertEquals(82, ida.viajes)
        assertEquals(2_800.0, r.getValue("alojamiento").deficit!!, 0.0)
        assertEquals(0.0, r.getValue("agua").deficit!!, 0.0)
        assertEquals(7.5, r.getValue("residuos").deficit!!, 0.001)
        // El retorno concentrado tiene más déficit que la ida.
        assertTrue(r.getValue("transporte_retorno").deficit!! > ida.deficit!!)
    }

    @Test
    fun laBrechaSoloSeCierraConEjecucionVerificada() {
        val e = Simulador.escenarioDemo()
        var i = Intervencion("I1", e.id, "transporte_ida", "p", "s", "Joe Arroyo", "Transmetro", 11_450.0, "buses", "2034-06-01")
        assertEquals(0.0, Gestion.proyectar(e, Servicios.TRANSPORTE_IDA, listOf(i)).proyectado.deficit!!, 0.0)
        assertEquals(11_450.0, Gestion.proyectar(e, Servicios.TRANSPORTE_IDA, listOf(i)).verificado.deficit!!, 0.0)
        i = i.copy(estado = EstadoIntervencion.RECURSOS_CONFIRMADOS)
        assertTrue(!Gestion.puedeAvanzar(i)) // sin evidencia no se verifica
        i = i.copy(evidencia = "Acta", estado = EstadoIntervencion.VERIFICADA)
        assertEquals(0.0, Gestion.proyectar(e, Servicios.TRANSPORTE_IDA, listOf(i)).verificado.deficit!!, 0.0)
    }

    @Test
    fun unPuntoDeshabilitadoSeVeFueraDeServicio() {
        val p = red.encuentro.first { "agua" in it.servicios }
        val red2 = Territorio.aplicar(red, listOf(AjusteElemento(p.codigo, Categoria.ENCUENTRO, habilitado = false, actualizado = "2034-06-19")))
        assertEquals(ESTADO_FUERA, red2.encuentro.first { it.codigo == p.codigo }.estado)
    }

    @Test
    fun hayParadasAureaEnLasRutas() {
        assertEquals(10, red.encuentro.count { it.nombre.startsWith("Parada Áurea") })
        assertTrue(red.rutasPorParada().getValue("ps").any { it.id == "R1" })
    }
}
