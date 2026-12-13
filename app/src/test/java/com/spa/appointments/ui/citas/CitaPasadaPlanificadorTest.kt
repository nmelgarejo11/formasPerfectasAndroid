package com.spa.appointments.ui.citas

import com.spa.appointments.domain.model.Profesional
import com.spa.appointments.domain.model.Servicio
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class CitaPasadaPlanificadorTest {

    private val inicio = LocalDateTime.of(2026, 12, 10, 10, 0)

    private fun servicio(id: Int, min: Int, precio: Double) = Servicio(
        id = id, nombre = "S$id", descripcion = null, duracionMinutos = min, precioBase = precio,
        icono = null, idCategoria = 1, categoria = "C", esGrupal = false
    )

    private fun prof(id: Int) = Profesional(
        id = id, nombre = "P$id", apellido = "", nombreCompleto = "P$id", foto = null,
        telefono = null, email = null, idCargo = 1, cargo = "", idSede = 1, sede = ""
    )

    @Test
    fun dosProfesionalesMismoServicio_generaDosCitasDe60EnParalelo() {
        val masaje = servicio(1, 60, 100_000.0)
        val plan = planificarCitasPasadas(
            items       = listOf(masaje to prof(1), masaje to prof(2)),
            inicio      = inicio,
            finIndicado = inicio.plusMinutes(60),
            precioFinal = 200_000.0
        )

        assertEquals(2, plan.size)
        plan.forEach {
            assertEquals(inicio, it.inicio)
            assertEquals(inicio.plusMinutes(60), it.fin)
            assertEquals(100_000.0, it.precio, 0.0)
        }
        assertEquals(setOf(1, 2), plan.map { it.profesional.id }.toSet())
    }

    @Test
    fun mismoProfesionalDosServicios_unaCitaConDuracionSumada() {
        val plan = planificarCitasPasadas(
            items       = listOf(servicio(1, 60, 50.0) to prof(1), servicio(2, 30, 20.0) to prof(1)),
            inicio      = inicio,
            finIndicado = inicio.plusMinutes(95), // editado a mano: se respeta
            precioFinal = 65.0
        )

        assertEquals(1, plan.size)
        assertEquals(inicio.plusMinutes(95), plan[0].fin)
        assertEquals(65.0, plan[0].precio, 0.0)
        assertEquals(2, plan[0].servicios.size)
    }

    @Test
    fun variosProfesionales_cadaCitaConSuDuracionYPrecioRepartidoSinPerdida() {
        val plan = planificarCitasPasadas(
            items       = listOf(
                servicio(1, 60, 100.0) to prof(1),
                servicio(2, 30, 50.0) to prof(2),
                servicio(3, 30, 50.0) to prof(2)
            ),
            inicio      = inicio,
            finIndicado = inicio.plusMinutes(60),
            precioFinal = 199.0 // descuento respecto a la base (200)
        )

        val p1 = plan.first { it.profesional.id == 1 }
        val p2 = plan.first { it.profesional.id == 2 }
        assertEquals(inicio.plusMinutes(60), p1.fin)
        assertEquals(inicio.plusMinutes(60), p2.fin) // 30 + 30 seguidos
        assertEquals(199.0, plan.sumOf { it.precio }, 0.0)
    }

    @Test
    fun duracionBloque_esElMaximoPorProfesionalNoLaSuma() {
        val masaje = servicio(1, 60, 0.0)
        assertEquals(60, duracionBloqueMinutos(listOf(masaje to prof(1), masaje to prof(2))))
        assertEquals(120, duracionBloqueMinutos(listOf(masaje to prof(1), masaje to prof(1))))
        assertEquals(60, duracionBloqueMinutos(listOf(masaje to null, masaje to null)))
    }
}
