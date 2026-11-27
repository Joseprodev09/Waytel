package co.baq360.waytel.data

import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.max

/*
 * Áurea Pulso · Simulador de escenarios y brechas de transporte (ida vs. retorno).
 *
 *   Oferta libre = máx(0, capacidad operativa − reserva habitual del residente − otros compromisos)
 *   Déficit      = máx(0, demanda del evento − oferta libre)
 *   Viajes       = ⌈déficit / plazas por viaje⌉
 *   Unidades     = ⌈viajes / rotaciones por bus⌉
 *
 * Todas las capacidades son SIMULADAS para la demostración. La reserva del residente
 * es intocable: nunca se usa para cubrir el evento.
 */

/** Escenario de demanda: asistentes del evento (0 = día cotidiano, sin demanda extra). */
enum class Escenario(val asistentes: Int) {
    COTIDIANO(0),
    CARNAVAL_CONCIERTO(30_000),
    PARTIDO(45_000),
    EVENTO_MAYOR(65_000),
}

/**
 * Sentido del flujo y capacidad simulada del sistema en la ventana horaria correspondiente.
 * La ida es escalonada (ventana de 3 h); el retorno es concentrado (ventana de 1,5 h), por eso
 * hay menos oferta libre al volver.
 */
enum class Sentido(
    val ventanaHoras: Double,
    val capacidadOperativa: Int,
    val reservaResidente: Int,
    val otrosCompromisos: Int,
) {
    IDA(3.0, 52_000, 19_000, 2_200),
    RETORNO(1.5, 26_000, 9_500, 1_100),
}

data class ResultadoSimulacion(
    val escenario: Escenario,
    val sentido: Sentido,
    val porcentajeColectivo: Int,
    val rotaciones: Int,
    val demanda: Int,
    val reservaResidente: Int,
    val ofertaLibre: Int,
    val deficit: Int,
    val viajes: Int,
    val unidades: Int,
)

object Simulador {
    const val PLAZAS_POR_VIAJE = 140

    fun ofertaLibre(capacidad: Int, reserva: Int, compromisos: Int): Int = max(0, capacidad - reserva - compromisos)

    fun deficit(demanda: Int, ofertaLibre: Int): Int = max(0, demanda - ofertaLibre)

    fun simular(escenario: Escenario, sentido: Sentido, porcentajeColectivo: Int, rotaciones: Int): ResultadoSimulacion {
        val demanda = ceil(escenario.asistentes * porcentajeColectivo / 100.0).toInt()
        val libre = ofertaLibre(sentido.capacidadOperativa, sentido.reservaResidente, sentido.otrosCompromisos)
        val falta = deficit(demanda, libre)
        val viajes = ceil(falta / PLAZAS_POR_VIAJE.toDouble()).toInt()
        val unidades = ceil(viajes / rotaciones.coerceAtLeast(1).toDouble()).toInt()
        return ResultadoSimulacion(escenario, sentido, porcentajeColectivo, rotaciones, demanda, sentido.reservaResidente, libre, falta, viajes, unidades)
    }

    /**
     * Acciones sugeridas para cubrir un déficit. Las plazas de cada acción son simuladas;
     * entre todas suman al menos el déficit.
     */
    fun accionesSugeridas(r: ResultadoSimulacion): List<AccionJson> {
        if (r.deficit <= 0) return emptyList()
        val lanzaderas = minOf(r.deficit, 3_000)
        val parkRide = minOf(r.deficit - lanzaderas, 1_500).coerceAtLeast(0)
        val refuerzo = (r.deficit - lanzaderas - parkRide).coerceAtLeast(0)
        val sentido = if (r.sentido == Sentido.IDA) "ida" else "retorno"
        return buildList {
            add(AccionJson("lanzaderas", "B02", "Transmetro y organizador del evento", lanzaderas, sentido))
            if (parkRide > 0) add(AccionJson("park_ride", "B05", "Secretaría de Movilidad", parkRide, sentido))
            if (refuerzo > 0) {
                val buses = ceil(ceil(refuerzo / PLAZAS_POR_VIAJE.toDouble()) / r.rotaciones.coerceAtLeast(1)).toInt()
                add(AccionJson("refuerzo", "B02", "Transmetro", refuerzo, sentido, buses = buses))
            }
            add(AccionJson("encuentro_integral", "B02", "Organizador del evento", 0, sentido))
        }
    }

    /** Brecha que queda: solo descuentan las acciones con ejecución verificada. */
    fun brechaRestante(deficit: Int, acciones: List<AccionJson>): Int =
        max(0, deficit - acciones.filter { it.estado == EstadoAccion.VERIFICADA }.sumOf { it.plazas })
}

/** Estados de una acción. La brecha solo baja en VERIFICADA. */
enum class EstadoAccion { PENDIENTE, APROBADA, RECURSO_CONFIRMADO, VERIFICADA;

    fun siguiente(): EstadoAccion = entries.getOrElse(ordinal + 1) { this }
}

/** Acción del tablero (se guarda en el teléfono en la demostración). */
@Serializable
data class AccionJson(
    /** lanzaderas, park_ride, refuerzo o encuentro_integral */
    val tipo: String,
    val corredor: String,
    val responsable: String,
    /** Plazas que cubre la acción (0 si es un servicio, no transporte). */
    val plazas: Int,
    /** ida o retorno */
    val sentido: String,
    val buses: Int = 0,
    val estado: EstadoAccion = EstadoAccion.PENDIENTE,
    val id: String = "$tipo-$sentido",
)
