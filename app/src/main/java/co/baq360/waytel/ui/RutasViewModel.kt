package co.baq360.waytel.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import co.baq360.waytel.data.Aviso
import co.baq360.waytel.data.AccionJson
import co.baq360.waytel.data.AvisoJson
import co.baq360.waytel.data.ConstructorRed
import co.baq360.waytel.data.Destino
import co.baq360.waytel.data.Geo
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Opcion
import co.baq360.waytel.data.Planificador
import co.baq360.waytel.data.Red
import co.baq360.waytel.data.TextosDatos
import co.baq360.waytel.data.TipoDestino
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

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
    /** Avisos publicados desde el panel de administración (los más nuevos primero). */
    val avisosAdmin: List<Aviso> = emptyList(),
    /** Sesión de administrador abierta (solo mientras la app está abierta). */
    val adminActivo: Boolean = false,
    /** Hay un evento activo: se muestran los puntos de articulación y lanzaderas. */
    val eventoActivo: Boolean = false,
    /** Tablero de acciones de Áurea Pulso. */
    val acciones: List<AccionJson> = emptyList(),
) {
    /** Corredores con una contingencia activa (alerta de arroyo o cierre). */
    val corredoresEnContingencia: Set<String>
        get() = avisosAdmin.filter { it.id.startsWith("CONT-") }.map { it.id.split("-")[1] }.toSet()

    /** Todos los avisos: primero los del administrador, luego los de los datos. */
    val avisos: List<Aviso> get() = avisosAdmin + red?.avisos.orEmpty()

    /** Más de 40 km del centro: probablemente quien prueba la app no está en Barranquilla. */
    val fueraDeLaCiudad: Boolean
        get() {
            val o = origen ?: return false
            return o.esGps && Geo.distancia(o.pos, Geo.CENTRO) > 40_000
        }
}

private const val ID_EVENTO = "EVENTO-ACTIVO"

class RutasViewModel(app: Application) : AndroidViewModel(app) {

    private val _estado = MutableStateFlow(EstadoUi())
    val estado: StateFlow<EstadoUi> = _estado.asStateFlow()

    private var planificador: Planificador? = null
    private val almacen = AlmacenAvisos(app)
    private var avisosGuardados: List<AvisoJson> = emptyList()

    init {
        avisosGuardados = almacen.leer()
        publicarAvisosAdmin()
        _estado.update { it.copy(eventoActivo = almacen.eventoActivo, acciones = almacen.leerAcciones()) }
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
                articulacion = leer("articulacion"),
                circuitos = leer("circuitos"),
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

    /* ---------- Administración de avisos ---------- */

    /** Devuelve true si el usuario y la clave son correctos. */
    fun iniciarSesion(usuario: String, clave: String): Boolean {
        val ok = AccesoAdmin.valido(usuario, clave)
        if (ok) _estado.update { it.copy(adminActivo = true) }
        return ok
    }

    fun cerrarSesion() = _estado.update { it.copy(adminActivo = false) }

    fun crearAviso(tipo: String, fuente: String, tituloEs: String, textoEs: String, tituloEn: String, textoEn: String) {
        if (!_estado.value.adminActivo) return
        val titulo = buildMap {
            put("es", tituloEs.trim())
            if (tituloEn.isNotBlank()) put("en", tituloEn.trim())
        }
        val texto = buildMap {
            put("es", textoEs.trim())
            if (textoEn.isNotBlank()) put("en", textoEn.trim())
        }
        val nuevo = AvisoJson(
            id = "ADM-${System.currentTimeMillis()}",
            tipo = tipo,
            fuente = fuente,
            titulo = titulo,
            texto = texto,
            fecha = LocalDate.now().toString(),
        )
        avisosGuardados = listOf(nuevo) + avisosGuardados
        almacen.guardar(avisosGuardados)
        publicarAvisosAdmin()
    }

    fun borrarAviso(id: String) {
        if (!_estado.value.adminActivo) return
        avisosGuardados = avisosGuardados.filterNot { it.id == id }
        almacen.guardar(avisosGuardados)
        publicarAvisosAdmin()
    }

    /** "Cómo volver": el destino pasa a ser el punto de partida y viceversa. */
    fun invertir(nombreMiUbicacion: String) {
        val e = _estado.value
        val origen = e.origen ?: return
        val destino = e.destino ?: return
        _estado.update {
            it.copy(
                origen = Origen(destino.pos, destino.nombre, esGps = false),
                destino = Destino(origen.nombre ?: nombreMiUbicacion, origen.pos, TipoDestino.LUGAR, null),
            )
        }
        recalcular()
    }

    /* ---------- Áurea Pulso: evento, contingencias y acciones ---------- */

    fun setEventoActivo(activo: Boolean, aviso: AvisoJson?) {
        if (!_estado.value.adminActivo) return
        almacen.eventoActivo = activo
        avisosGuardados = avisosGuardados.filterNot { it.id == ID_EVENTO }
        if (activo && aviso != null) avisosGuardados = listOf(aviso.copy(id = ID_EVENTO)) + avisosGuardados
        almacen.guardar(avisosGuardados)
        publicarAvisosAdmin()
        _estado.update { it.copy(eventoActivo = activo) }
    }

    /** Activa o quita una contingencia de un corredor; al activarla publica el aviso con la ruta alterna. */
    fun alternarContingencia(corredor: String, tipo: String, aviso: AvisoJson) {
        if (!_estado.value.adminActivo) return
        val id = "CONT-$corredor-$tipo"
        avisosGuardados = if (avisosGuardados.any { it.id == id }) {
            avisosGuardados.filterNot { it.id == id }
        } else {
            listOf(aviso.copy(id = id)) + avisosGuardados
        }
        almacen.guardar(avisosGuardados)
        publicarAvisosAdmin()
    }

    fun cargarAcciones(nuevas: List<AccionJson>) {
        if (!_estado.value.adminActivo) return
        val ids = nuevas.map { it.id }.toSet()
        val lista = _estado.value.acciones.filterNot { it.id in ids } + nuevas
        almacen.guardarAcciones(lista)
        _estado.update { it.copy(acciones = lista) }
    }

    fun avanzarAccion(id: String) {
        if (!_estado.value.adminActivo) return
        val lista = _estado.value.acciones.map { if (it.id == id) it.copy(estado = it.estado.siguiente()) else it }
        almacen.guardarAcciones(lista)
        _estado.update { it.copy(acciones = lista) }
    }

    fun borrarAcciones() {
        if (!_estado.value.adminActivo) return
        almacen.guardarAcciones(emptyList())
        _estado.update { it.copy(acciones = emptyList()) }
    }

    private fun publicarAvisosAdmin() {
        val lista = avisosGuardados.map { ConstructorRed.aviso(it, delAdmin = true) }
        _estado.update { it.copy(avisosAdmin = lista) }
    }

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
