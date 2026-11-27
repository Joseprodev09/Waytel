package co.baq360.waytel.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import co.baq360.waytel.data.Aviso
import co.baq360.waytel.data.AjusteElemento
import co.baq360.waytel.data.AvisoJson
import co.baq360.waytel.data.ConstructorRed
import co.baq360.waytel.data.Destino
import co.baq360.waytel.data.EscenarioEvento
import co.baq360.waytel.data.Gestion
import co.baq360.waytel.data.Intervencion
import co.baq360.waytel.data.Geo
import co.baq360.waytel.data.LatLon
import co.baq360.waytel.data.Opcion
import co.baq360.waytel.data.Planificador
import co.baq360.waytel.data.Red
import co.baq360.waytel.data.ReporteCiudadano
import co.baq360.waytel.data.Reportes
import co.baq360.waytel.data.Simulador
import co.baq360.waytel.data.Territorio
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
    /* ---------- BAQ Pulso (misma base de datos que el portal ciudadano) ---------- */
    val escenarios: List<EscenarioEvento> = emptyList(),
    val escenarioId: String? = null,
    val intervenciones: List<Intervencion> = emptyList(),
    val ajustes: List<AjusteElemento> = emptyList(),
    val reportes: List<ReporteCiudadano> = emptyList(),
    /** Umbral (%) del semáforo amarillo. */
    val umbral: Int = Simulador.UMBRAL_POR_DEFECTO,
) {
    val escenario: EscenarioEvento? get() = escenarios.firstOrNull { it.id == escenarioId } ?: escenarios.firstOrNull()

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

    /** Red tal como viene en los datos; la que ve el ciudadano lleva encima los ajustes del administrador. */
    private var redBase: Red? = null

    init {
        avisosGuardados = almacen.leer()
        publicarAvisosAdmin()
        val escenarios = almacen.leerEscenarios().ifEmpty { listOf(Simulador.escenarioDemo()).also { almacen.guardarEscenarios(it) } }
        _estado.update {
            it.copy(
                eventoActivo = almacen.eventoActivo,
                escenarios = escenarios,
                escenarioId = almacen.escenarioId ?: escenarios.first().id,
                intervenciones = almacen.leerIntervenciones(),
                ajustes = almacen.leerAjustes(),
                reportes = almacen.leerReportes(),
                umbral = almacen.umbral,
            )
        }
        viewModelScope.launch {
            val red = runCatching { withContext(Dispatchers.IO) { cargarRed() } }.getOrNull()
            if (red == null) {
                _estado.update { it.copy(errorDatos = true) }
                return@launch
            }
            redBase = red
            aplicarAjustes()
        }
    }

    /** Arma la red pública con los ajustes autorizados y vuelve a calcular el viaje. */
    private fun aplicarAjustes() {
        val base = redBase ?: return
        val red = runCatching { Territorio.aplicar(base, _estado.value.ajustes) }.getOrDefault(base)
        planificador = Planificador(red)
        _estado.update { it.copy(red = red) }
        recalcular()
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
                senales = leer("senales"),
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

    private fun hoy() = LocalDate.now().toString()

    private fun nuevoId(prefijo: String) = "$prefijo-${System.currentTimeMillis()}"

    /* ---------- Simulador urbano: escenarios ---------- */

    fun seleccionarEscenario(id: String) {
        almacen.escenarioId = id
        _estado.update { it.copy(escenarioId = id) }
    }

    /** Guarda un escenario nuevo o editado (los resultados se recalculan solos en la pantalla). */
    fun guardarEscenario(e: EscenarioEvento) {
        if (!_estado.value.adminActivo) return
        val lista = _estado.value.escenarios.let { l -> if (l.any { it.id == e.id }) l.map { if (it.id == e.id) e else it } else l + e }
        almacen.guardarEscenarios(lista)
        _estado.update { it.copy(escenarios = lista) }
    }

    /** Crea un escenario a partir del seleccionado (o del de demostración) y lo selecciona. */
    fun duplicarEscenario(nombre: String) {
        if (!_estado.value.adminActivo) return
        val base = _estado.value.escenario ?: Simulador.escenarioDemo()
        val nuevo = base.copy(id = nuevoId("esc"), nombre = nombre)
        guardarEscenario(nuevo)
        seleccionarEscenario(nuevo.id)
    }

    fun borrarEscenario(id: String) {
        val e = _estado.value
        if (!e.adminActivo || e.escenarios.size <= 1) return
        val lista = e.escenarios.filterNot { it.id == id }
        val interv = e.intervenciones.filterNot { it.escenarioId == id }
        almacen.guardarEscenarios(lista)
        almacen.guardarIntervenciones(interv)
        _estado.update { it.copy(escenarios = lista, intervenciones = interv) }
        if (e.escenarioId == id) seleccionarEscenario(lista.first().id)
    }

    fun setUmbral(valor: Int) {
        if (!_estado.value.adminActivo) return
        val v = valor.coerceIn(50, 100)
        almacen.umbral = v
        _estado.update { it.copy(umbral = v) }
    }

    /* ---------- Gestión de soluciones ---------- */

    fun guardarIntervencion(i: Intervencion) {
        if (!_estado.value.adminActivo) return
        val conId = if (i.id.isBlank()) i.copy(id = nuevoId("INT")) else i
        val lista = _estado.value.intervenciones.let { l -> if (l.any { it.id == conId.id }) l.map { if (it.id == conId.id) conId else it } else l + conId }
        almacen.guardarIntervenciones(lista)
        _estado.update { it.copy(intervenciones = lista) }
    }

    /** Pasa al siguiente estado; a Ejecución verificada solo con evidencia. */
    fun avanzarIntervencion(id: String): Boolean {
        val i = _estado.value.intervenciones.firstOrNull { it.id == id } ?: return false
        if (!_estado.value.adminActivo || !Gestion.puedeAvanzar(i)) return false
        guardarIntervencion(i.copy(estado = i.estado.siguiente()))
        return true
    }

    fun borrarIntervencion(id: String) {
        if (!_estado.value.adminActivo) return
        val lista = _estado.value.intervenciones.filterNot { it.id == id }
        almacen.guardarIntervenciones(lista)
        _estado.update { it.copy(intervenciones = lista) }
    }

    /** Comunica una intervención a la ciudadanía (aviso público) y la marca como comunicada. */
    fun comunicarIntervencion(id: String, aviso: AvisoJson) {
        val i = _estado.value.intervenciones.firstOrNull { it.id == id } ?: return
        if (!_estado.value.adminActivo) return
        publicarAviso(aviso.copy(id = "INT-$id"))
        guardarIntervencion(i.copy(comunicada = true))
    }

    /* ---------- Gestión territorial ---------- */

    /** Crea o reemplaza el ajuste de un elemento; el portal ciudadano se actualiza al instante. */
    fun guardarAjuste(a: AjusteElemento) {
        if (!_estado.value.adminActivo) return
        val conFecha = a.copy(id = if (a.id.isBlank()) nuevoId("N") else a.id, actualizado = hoy())
        val lista = _estado.value.ajustes.filterNot { it.id == conFecha.id } + conFecha
        almacen.guardarAjustes(lista)
        _estado.update { it.copy(ajustes = lista) }
        aplicarAjustes()
    }

    /** Quita el ajuste: el elemento vuelve a los datos iniciales (o desaparece si era nuevo). */
    fun quitarAjuste(id: String) {
        if (!_estado.value.adminActivo) return
        val lista = _estado.value.ajustes.filterNot { it.id == id }
        almacen.guardarAjustes(lista)
        _estado.update { it.copy(ajustes = lista) }
        aplicarAjustes()
    }

    /* ---------- Reportes ciudadanos (sin cuenta) ---------- */

    /** Guarda el reporte como pendiente de revisión. Devuelve los campos con error (vacío si se envió). */
    fun enviarReporte(categoria: String, descripcion: String, lugar: String, pos: LatLon?): List<String> {
        val errores = Reportes.validar(categoria, descripcion, lugar)
        if (errores.isNotEmpty()) return errores
        val r = ReporteCiudadano(nuevoId("REP"), categoria, descripcion.trim(), lugar.trim(), pos?.lat, pos?.lon, hoy())
        val lista = listOf(r) + _estado.value.reportes
        almacen.guardarReportes(lista)
        _estado.update { it.copy(reportes = lista) }
        return emptyList()
    }

    /** El administrador revisa el reporte: lo publica como aviso oficial o lo descarta. */
    fun revisarReporte(id: String, aviso: AvisoJson?) {
        if (!_estado.value.adminActivo) return
        if (aviso != null) publicarAviso(aviso.copy(id = "REP-$id"))
        val lista = _estado.value.reportes.map { if (it.id == id) it.copy(estado = if (aviso != null) "publicado" else "descartado") else it }
        almacen.guardarReportes(lista)
        _estado.update { it.copy(reportes = lista) }
    }

    private fun publicarAviso(aviso: AvisoJson) {
        avisosGuardados = listOf(aviso.copy(fecha = aviso.fecha.ifBlank { hoy() })) + avisosGuardados.filterNot { it.id == aviso.id }
        almacen.guardar(avisosGuardados)
        publicarAvisosAdmin()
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
