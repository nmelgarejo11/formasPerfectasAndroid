package com.spa.appointments.ui.citas

import com.spa.appointments.domain.model.Profesional
import com.spa.appointments.domain.model.Servicio
import java.time.LocalDateTime
import kotlin.math.roundToLong

/** Una cita independiente a crear al registrar una cita pasada. */
data class CitaPasadaPlan(
    val profesional: Profesional,
    val servicios: List<Servicio>,
    val inicio: LocalDateTime,
    val fin: LocalDateTime,
    val precio: Double
)

/**
 * Cada profesional atiende a una persona distinta: se genera una cita por profesional,
 * todas desde [inicio] y en paralelo. Los servicios de un mismo profesional van seguidos,
 * así que su cita dura la suma de esos servicios.
 *
 * - Un solo profesional: se respetan [finIndicado] (puede venir editado a mano) y [precioFinal].
 * - Varios profesionales: cada cita termina según su propia duración y [precioFinal] se reparte
 *   en proporción al precio base de cada cita (la última recibe el residuo del redondeo).
 */
fun planificarCitasPasadas(
    items: List<Pair<Servicio, Profesional>>,
    inicio: LocalDateTime,
    finIndicado: LocalDateTime,
    precioFinal: Double
): List<CitaPasadaPlan> {
    if (items.isEmpty()) return emptyList()

    val grupos = items.groupBy { it.second.id }.values.map { grupo ->
        grupo.first().second to grupo.map { it.first }
    }

    if (grupos.size == 1) {
        val (prof, servicios) = grupos.single()
        return listOf(CitaPasadaPlan(prof, servicios, inicio, finIndicado, precioFinal))
    }

    val totalBase = grupos.sumOf { (_, servs) -> servs.sumOf { it.precioBase } }
    var asignado = 0.0

    return grupos.mapIndexed { index, (prof, servicios) ->
        val duracion = servicios.sumOf { it.duracionMinutos }.toLong()
        val precio = if (index == grupos.lastIndex) {
            precioFinal - asignado
        } else {
            val proporcion = if (totalBase > 0) servicios.sumOf { it.precioBase } / totalBase
                             else 1.0 / grupos.size
            (precioFinal * proporcion).roundToLong().toDouble()
        }
        asignado += precio
        CitaPasadaPlan(prof, servicios, inicio, inicio.plusMinutes(duracion), precio)
    }
}

/** Duración del bloque: el profesional con más carga define cuándo termina todo. */
fun duracionBloqueMinutos(items: List<Pair<Servicio, Profesional?>>): Int =
    items.groupBy { it.second?.id }
        .flatMap { (idProf, grupo) ->
            // Sin profesional asignado aún: cada servicio cuenta por separado
            if (idProf == null) grupo.map { it.first.duracionMinutos }
            else listOf(grupo.sumOf { it.first.duracionMinutos })
        }
        .maxOrNull() ?: 0
