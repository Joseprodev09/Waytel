package co.baq360.waytel.data

import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.max

/*
 * BAQ Pulso · Simulador urbano.
 *
 *   Capacidad libre    = máx(0, capacidad operativa − reserva habitual − compromisos adicionales)
 *   Déficit            = máx(0, demanda extraordinaria − capacidad libre)
 *   Viajes adicionales = ⌈déficit de plazas / capacidad efectiva por viaje⌉
 *
 * La reserva habitual protege a los residentes: nunca se usa para el evento.
 * Todas las cifras del escenario de demostración son HIPOTÉTICAS, no capacidades reales de Barranquilla.
 */

/** Capacidad de un servicio. operativa == null significa "dato desconocido" (semáforo gris). */
@Serializable
data class Capacidad(
    val operativa: Double? = null,
    val reserva: Double = 0.0,
    val compromisos: Double = 0.0,
) {
    val libre: Double? get() = operativa?.let { max(0.0, it - reserva - compromisos) }
}

/** Escenario de un gran evento. Se guarda, se edita y se compara con otros. */
@Serializable
data class EscenarioEvento(
    val id: String,
    val nombre: String,
    /** Fecha de inicio (AAAA-MM-DD). */
    val fechaInicio: String,
    val dias: Int = 1,
    /** Asistentes simultáneos al evento (aforo). */
    val asistentes: Int,
    /** Visitantes acumulados en todo el evento (informativo; no se suman como simultáneos). */
    val visitantesAcumulados: Int? = null,
    val porcentajeColectivo: Int = 65,
    /** Capacidad efectiva por viaje (pasajeros). */
    val pasajerosPorViaje: Int = 140,
    /** Rotaciones por bus de refuerzo en la ventana horaria (para estimar unidades). */
    val rotaciones: Int = 2,
    /** Huéspedes simultáneos (personas que duermen la misma noche). */
    val huespedes: Int = 0,
    val personasPorHabitacion: Double = 2.0,
    val litrosPorPersona: Double = 1.0,
    val kgResiduosPorPersona: Double = 0.5,
    /** Capacidad por servicio (clave del servicio → capacidad). */
    val capacidades: Map<String, Capacidad> = emptyMap(),
    val fuente: String = "simulado",
)

/**
 * Un servicio que el simulador evalúa. Para agregar otra categoría (por ejemplo sanitarios o
 * energía) basta con definir otro Servicio y añadirlo a [Servicios.TODOS].
 */
class Servicio(
    val clave: String,
    /** Unidad en español e inglés. */
    val unidad: Map<String, String>,
    val decimales: Int = 0,
    val demanda: (EscenarioEvento) -> Double,
)

object Servicios {
    val TRANSPORTE_IDA = Servicio("transporte_ida", mapOf("es" to "plazas", "en" to "seats")) {
        ceil(it.asistentes * it.porcentajeColectivo / 100.0)
    }
    val TRANSPORTE_RETORNO = Servicio("transporte_retorno", mapOf("es" to "plazas", "en" to "seats")) {
        ceil(it.asistentes * it.porcentajeColectivo / 100.0)
    }
    val ALOJAMIENTO = Servicio("alojamiento", mapOf("es" to "habitaciones", "en" to "rooms")) {
        if (it.personasPorHabitacion <= 0) 0.0 else ceil(it.huespedes / it.personasPorHabitacion)
    }
    val AGUA = Servicio("agua", mapOf("es" to "litros", "en" to "litres")) { it.asistentes * it.litrosPorPersona }
    val RESIDUOS = Servicio("residuos", mapOf("es" to "toneladas", "en" to "tonnes"), decimales = 1) {
        it.asistentes * it.kgResiduosPorPersona / 1000.0
    }

    val TODOS = listOf(TRANSPORTE_IDA, TRANSPORTE_RETORNO, ALOJAMIENTO, AGUA, RESIDUOS)

    fun de(clave: String): Servicio? = TODOS.firstOrNull { it.clave == clave }
}

/** Semáforo de disponibilidad (distinto de los colores de los corredores). */
enum class Semaforo { VERDE, AMARILLO, ROJO, GRIS }

data class ResultadoServicio(
    val servicio: Servicio,
    val demanda: Double,
    /** null si la capacidad es desconocida. */
    val libre: Double?,
    val deficit: Double?,
    val semaforo: Semaforo,
    /** Solo transporte: viajes equivalentes adicionales y unidades estimadas según rotación. */
    val viajes: Int? = null,
    val unidades: Int? = null,
)

object Simulador {
    /** Umbral por defecto: amarillo cuando la demanda pasa del 85 % de la capacidad libre. */
    const val UMBRAL_POR_DEFECTO = 85

    fun capacidadLibre(operativa: Double, reserva: Double, compromisos: Double): Double = max(0.0, operativa - reserva - compromisos)

    fun deficit(demanda: Double, libre: Double): Double = max(0.0, demanda - libre)

    fun viajes(deficitPlazas: Double, porViaje: Int): Int = if (porViaje <= 0) 0 else ceil(deficitPlazas / porViaje).toInt()

    fun semaforo(demanda: Double, libre: Double?, umbralPct: Int): Semaforo = when {
        libre == null -> Semaforo.GRIS
        demanda > libre -> Semaforo.ROJO
        demanda > libre * umbralPct / 100.0 -> Semaforo.AMARILLO
        else -> Semaforo.VERDE
    }

    /** Evalúa un servicio con una capacidad libre extra (por ejemplo, la de las intervenciones). */
    fun evaluar(e: EscenarioEvento, s: Servicio, umbralPct: Int = UMBRAL_POR_DEFECTO, extra: Double = 0.0): ResultadoServicio {
        val demanda = s.demanda(e)
        val libre = e.capacidades[s.clave]?.libre?.plus(extra)
        val falta = libre?.let { deficit(demanda, it) }
        val esTransporte = s.clave.startsWith("transporte")
        val viajes = if (esTransporte && falta != null) viajes(falta, e.pasajerosPorViaje) else null
        val unidades = viajes?.let { ceil(it / e.rotaciones.coerceAtLeast(1).toDouble()).toInt() }
        return ResultadoServicio(s, demanda, libre, falta, semaforo(demanda, libre, umbralPct), viajes, unidades)
    }

    fun evaluarTodo(e: EscenarioEvento, umbralPct: Int = UMBRAL_POR_DEFECTO): List<ResultadoServicio> =
        Servicios.TODOS.map { evaluar(e, it, umbralPct) }

    /** Escenario inicial de demostración (editable). Valores hipotéticos. */
    fun escenarioDemo(): EscenarioEvento = EscenarioEvento(
        id = "demo-partido",
        nombre = "Partido mundialista hipotético",
        fechaInicio = "2034-06-20",
        dias = 1,
        asistentes = 65_000,
        porcentajeColectivo = 65,
        pasajerosPorViaje = 140,
        rotaciones = 2,
        huespedes = 20_000,
        personasPorHabitacion = 2.0,
        litrosPorPersona = 1.0,
        kgResiduosPorPersona = 0.5,
        capacidades = mapOf(
            "transporte_ida" to Capacidad(52_000.0, 19_000.0, 2_200.0), // libre 30.800
            "transporte_retorno" to Capacidad(26_000.0, 9_500.0, 1_100.0), // libre 15.400 (retorno concentrado)
            "alojamiento" to Capacidad(9_000.0, 1_500.0, 300.0), // libre 7.200
            "agua" to Capacidad(120_000.0, 35_000.0, 5_000.0), // libre 80.000
            "residuos" to Capacidad(40.0, 12.0, 3.0), // libre 25
        ),
    )
}

/* ------------------------------ Gestión de soluciones ------------------------------ */

/** Estados de una intervención. Solo [VERIFICADA] cuenta como capacidad real. */
@Serializable
enum class EstadoIntervencion {
    PENDIENTE, EN_EVALUACION, APROBADA, RECURSOS_CONFIRMADOS, VERIFICADA;

    fun siguiente(): EstadoIntervencion = entries.getOrElse(ordinal + 1) { this }
}

@Serializable
data class Intervencion(
    val id: String,
    val escenarioId: String,
    /** Clave del servicio que atiende (transporte_ida, alojamiento, agua, residuos…). */
    val servicio: String,
    val problema: String,
    val solucion: String,
    val ubicacion: String,
    val responsable: String,
    /** Capacidad adicional esperada, en la unidad del servicio. */
    val capacidadAdicional: Double,
    val recursos: String,
    /** AAAA-MM-DD */
    val fechaLimite: String,
    val costo: String? = null,
    val estado: EstadoIntervencion = EstadoIntervencion.PENDIENTE,
    val evidencia: String = "",
    /** Ya se publicó un aviso a la ciudadanía sobre esta intervención. */
    val comunicada: Boolean = false,
)

/** Resultado de un servicio con intervenciones: proyectado (todas) frente a verificado (solo ejecutadas). */
data class Proyeccion(val actual: ResultadoServicio, val proyectado: ResultadoServicio, val verificado: ResultadoServicio)

object Gestion {
    /** Para pasar a Ejecución verificada hace falta evidencia; un déficit no se da por resuelto solo por registrar la intervención. */
    fun puedeAvanzar(i: Intervencion): Boolean =
        i.estado != EstadoIntervencion.VERIFICADA &&
            (i.estado.siguiente() != EstadoIntervencion.VERIFICADA || i.evidencia.isNotBlank())

    fun proyectar(e: EscenarioEvento, s: Servicio, intervenciones: List<Intervencion>, umbralPct: Int = Simulador.UMBRAL_POR_DEFECTO): Proyeccion {
        val propias = intervenciones.filter { it.escenarioId == e.id && it.servicio == s.clave }
        val todas = propias.sumOf { it.capacidadAdicional }
        val verificadas = propias.filter { it.estado == EstadoIntervencion.VERIFICADA }.sumOf { it.capacidadAdicional }
        return Proyeccion(
            actual = Simulador.evaluar(e, s, umbralPct),
            proyectado = Simulador.evaluar(e, s, umbralPct, todas),
            verificado = Simulador.evaluar(e, s, umbralPct, verificadas),
        )
    }

    /** Problema y solución sugeridos para convertir un déficit en una intervención (es). */
    fun sugerencia(clave: String): Pair<String, String> = when (clave) {
        "transporte_ida" -> "Déficit de plazas de transporte colectivo hacia el evento" to "Programar viajes adicionales y lanzaderas en los puntos de articulación"
        "transporte_retorno" -> "Déficit de plazas para el retorno concentrado" to "Programar viajes de retorno escalonados desde el estadio"
        "alojamiento" -> "Déficit de habitaciones para huéspedes simultáneos" to "Contratar cupos y recuperar habitaciones disponibles"
        "agua" -> "Suministro de agua de consumo insuficiente" to "Reforzar reservas y puntos de distribución"
        "residuos" -> "Capacidad de recolección de residuos insuficiente" to "Aumentar la frecuencia y la capacidad de recolección"
        else -> "Déficit de $clave" to "Reforzar la capacidad"
    }
}
