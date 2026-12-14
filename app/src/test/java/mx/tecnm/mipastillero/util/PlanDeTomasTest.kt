package mx.tecnm.mipastillero.util

import mx.tecnm.mipastillero.data.EstadoToma
import mx.tecnm.mipastillero.data.Medicamento
import mx.tecnm.mipastillero.data.ResumenDia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PlanDeTomasTest {

    private val hoy = LocalDate.of(2026, 12, 10)

    private fun med(id: Long, vararg horas: String, creado: LocalDateTime = hoy.minusDays(30).atStartOfDay()) =
        Medicamento(
            id = id,
            nombre = "Med $id",
            dosis = "1 tableta",
            horarios = horas.map { LocalTime.parse(it) },
            creado = creado
        )

    @Test
    fun horarios_seGuardanYLeenIgual() {
        val horarios = listOf(LocalTime.of(20, 0), LocalTime.of(8, 30))
        val texto = PlanDeTomas.horariosATexto(horarios)

        assertEquals("08:30,20:00", texto)
        assertEquals(horarios.sorted(), PlanDeTomas.textoAHorarios(texto))
    }

    @Test
    fun cadaOchoHoras_generaTresTomas() {
        val horarios = PlanDeTomas.cadaNHoras(LocalTime.of(7, 0), 8)
        assertEquals(listOf(LocalTime.of(7, 0), LocalTime.of(15, 0), LocalTime.of(23, 0)), horarios)
    }

    @Test
    fun cadaOchoHoras_cruzandoMedianoche_quedaOrdenado() {
        val horarios = PlanDeTomas.cadaNHoras(LocalTime.of(22, 0), 8)
        assertEquals(listOf(LocalTime.of(6, 0), LocalTime.of(14, 0), LocalTime.of(22, 0)), horarios)
    }

    @Test
    fun tomaSinRegistro_esPendienteOAtrasadaSegunLaHora() {
        val ahora = LocalDateTime.of(hoy, LocalTime.of(12, 0))
        val tomas = PlanDeTomas.tomasDelDia(hoy, listOf(med(1, "08:00", "20:00")), emptyMap(), ahora)

        assertEquals(EstadoToma.ATRASADA, tomas[0].estado)
        assertEquals(EstadoToma.PENDIENTE, tomas[1].estado)
    }

    @Test
    fun tomaRegistrada_usaElEstadoGuardado() {
        val ahora = LocalDateTime.of(hoy, LocalTime.of(12, 0))
        val registros = mapOf((1L to LocalTime.of(8, 0)) to EstadoToma.TOMADA)
        val tomas = PlanDeTomas.tomasDelDia(hoy, listOf(med(1, "08:00")), registros, ahora)

        assertEquals(EstadoToma.TOMADA, tomas.single().estado)
    }

    @Test
    fun medicamentoRegistradoHoyEnLaTarde_noCuentaLaTomaDeLaManana() {
        val creado = LocalDateTime.of(hoy, LocalTime.of(15, 30))
        val ahora = LocalDateTime.of(hoy, LocalTime.of(16, 0))
        val tomas = PlanDeTomas.tomasDelDia(hoy, listOf(med(1, "08:00", "21:00", creado = creado)), emptyMap(), ahora)

        assertEquals(1, tomas.size)
        assertEquals(LocalTime.of(21, 0), tomas[0].hora)
    }

    @Test
    fun medicamentoPausado_noGeneraTomas() {
        val pausado = med(1, "08:00").copy(activo = false)
        val tomas = PlanDeTomas.tomasDelDia(hoy, listOf(pausado), emptyMap(), LocalDateTime.of(hoy, LocalTime.NOON))
        assertTrue(tomas.isEmpty())
    }

    @Test
    fun resumenDelDia_noCuentaLasTomasQueAunNoLlegan() {
        val ahora = LocalDateTime.of(hoy, LocalTime.of(12, 0))
        val registros = mapOf((1L to LocalTime.of(8, 0)) to EstadoToma.TOMADA)
        val resumen = PlanDeTomas.resumirDia(hoy, listOf(med(1, "08:00", "20:00")), registros, ahora)

        assertEquals(1, resumen.programadas)
        assertEquals(1, resumen.tomadas)
        assertEquals(100, resumen.porcentaje)
    }

    @Test
    fun porcentajeTotal_sumaTodosLosDias() {
        val dias = listOf(
            ResumenDia(hoy, programadas = 3, tomadas = 3),
            ResumenDia(hoy.minusDays(1), programadas = 3, tomadas = 1),
            ResumenDia(hoy.minusDays(2), programadas = 0, tomadas = 0)
        )
        assertEquals(66, PlanDeTomas.porcentajeTotal(dias))
    }

    @Test
    fun porcentajeTotal_sinTomas_esCero() {
        assertEquals(0, PlanDeTomas.porcentajeTotal(emptyList()))
    }
}
