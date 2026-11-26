package co.baq360.waytel.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import co.baq360.waytel.data.ConstructorRed
import co.baq360.waytel.data.Destino
import co.baq360.waytel.data.Geo
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Opcion
import co.baq360.waytel.data.Planificador
import co.baq360.waytel.data.Red
import co.baq360.waytel.data.TextosDatos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** De dónde sale el viaje: la ubicación del teléfono o un punto de partida elegido en la lista. */
data class Origen(val pos: LatLon, val nombre: String?, val esGps: Boolean)

/** Puntos de partida para probar la app fuera de Barranquilla (o sin GPS). */
val ORIGENES_PRUEBA = listOf(
    "Portal de Soledad" to LatLon(10.90742, -74.80030),
    "Estación Joe Arroyo" to LatLon(10.99467, -74.80772),
    "Hotel El Prado" to LatLon(10.99916, -74.80031),
    "Zona hotelera norte (Calle 86)" to LatLon(11.00259, -74.82186),
    "Centro · Paseo Bolívar" to LatLon(10.98192, -74.77780),
    "Aeropuerto Ernesto Cortissoz" to LatLon(10.88660, -74.77660),
)

data class EstadoUi(
    val red: Red? = null,
    val errorDatos: Boolean = false,
    val origen: Origen? = null,
    val buscandoGps: Boolean = false,
    val destino: Destino? = null,
    val opciones: List<Opcion> = emptyList(),
    val seleccion: Int = 0,
) {
    /** Más de 40 km del centro: probablemente quien prueba la app no está en Barranquilla. */
    val fueraDeLaCiudad: Boolean
        get() {
            val o = origen ?: return false
            return o.esGps && Geo.distancia(o.pos, Geo.CENTRO) > 40_000
        }
}

class RutasViewModel(app: Application) : AndroidViewModel(app) {

    private val _estado = MutableStateFlow(EstadoUi())
    val estado: StateFlow<EstadoUi> = _estado.asStateFlow()

    private var planificador: Planificador? = null

    init {
        viewModelScope.launch {
            val red = runCatching { withContext(Dispatchers.IO) { cargarRed() } }.getOrNull()
            if (red == null) {
                _estado.update { it.copy(errorDatos = true) }
                return@launch
            }
            planificador = Planificador(red)
            _estado.update { it.copy(red = red) }
            recalcular()
        }
    }

    private fun cargarRed(): Red {
        val assets = getApplication<Application>().assets
        fun leer(nombre: String) = assets.open("data/$nombre.json").bufferedReader().use { it.readText() }
        return ConstructorRed.construir(
            TextosDatos(
                estaciones = leer("estaciones"),
                rutas = leer("rutas"),
                hoteles = leer("hoteles"),
                lugares = leer("lugares"),
                corredores = leer("corredores"),
                encuentro = leer("encuentro"),
                comercios = leer("comercios"),
                avisos = leer("avisos"),
            ),
        )
    }

    fun setBuscandoGps(b: Boolean) = _estado.update { it.copy(buscandoGps = b) }

    fun ubicacionGps(pos: LatLon) {
        _estado.update { it.copy(origen = Origen(pos, null, esGps = true), buscandoGps = false) }
        recalcular()
    }

    fun origenPrueba(nombre: String, pos: LatLon) {
        _estado.update { it.copy(origen = Origen(pos, nombre, esGps = false)) }
        recalcular()
    }

    fun elegirDestino(d: Destino) {
        _estado.update { it.copy(destino = d) }
        recalcular()
    }

    fun seleccionar(i: Int) = _estado.update { it.copy(seleccion = i) }

    private fun recalcular() {
        val e = _estado.value
        val p = planificador ?: return
        val origen = e.origen ?: return
        val destino = e.destino ?: return
        viewModelScope.launch {
            val opciones = withContext(Dispatchers.Default) { p.buscar(origen.pos, destino) }
            _estado.update { it.copy(opciones = opciones, seleccion = 0) }
        }
    }
}
