package mx.tecnm.mipastillero.util

import mx.tecnm.mipastillero.data.EstadoToma
import mx.tecnm.mipastillero.data.Medicamento
import mx.tecnm.mipastillero.data.ResumenDia
import mx.tecnm.mipastillero.data.TomaDelDia
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Cálculos sobre las tomas que no dependen de Android.
 * Están separados para poder probarlos con pruebas unitarias normales (ver PlanDeTomasTest).
 */
object PlanDeTomas {

    private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun horaATexto(hora: LocalTime): String = hora.format(FORMATO_HORA)

    fun textoAHora(texto: String): LocalTime = LocalTime.parse(texto, FORMATO_HORA)

    /** Los horarios se guardan en la BD como "08:00,14:00,20:00". */
    fun horariosATexto(horarios: List<LocalTime>): String =
        horarios.sorted().joinToString(",") { horaATexto(it) }

    fun textoAHorarios(texto: String): List<LocalTime> =
        texto.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { textoAHora(it) }
            .sorted()

    /**
     * Genera los horarios de un tratamiento "cada N horas" a partir de una hora inicial.
     * Ejemplo: inicio 07:00 cada 8 h -> 07:00, 15:00, 23:00
     */
    fun cadaNHoras(inicio: LocalTime, horas: Int): List<LocalTime> {
        require(horas in 1..24) { "Las horas deben estar entre 1 y 24" }
        val veces = 24 / horas
        return (0 until veces)
            .map { inicio.plusHours((it * horas).toLong()) }
            .distinct()
            .sorted()
    }

    /**
     * Arma la lista de tomas de un día cruzando los horarios de cada medicamento
     * con lo que el usuario ya registró.
     *
     * @param registros estado guardado por (idMedicamento, hora) para esa fecha
     */
    fun tomasDelDia(
        fecha: LocalDate,
        medicamentos: List<Medicamento>,
        registros: Map<Pair<Long, LocalTime>, EstadoToma>,
        ahora: LocalDateTime
    ): List<TomaDelDia> {
        val tomas = mutableListOf<TomaDelDia>()
        for (med in medicamentos) {
            if (!med.activo) continue
            for (hora in med.horarios) {
                val momento = LocalDateTime.of(fecha, hora)
                // si el medicamento se registró después de esa hora, esa toma no cuenta
                if (momento.isBefore(med.creado.withSecond(0).withNano(0))) continue

                val estado = registros[med.id to hora]
                    ?: if (momento.isAfter(ahora)) EstadoToma.PENDIENTE else EstadoToma.ATRASADA
                tomas.add(TomaDelDia(med, hora, estado))
            }
        }
        return tomas.sortedWith(compareBy({ it.hora }, { it.medicamento.nombre }))
    }

    /** Resumen de cumplimiento de un día: solo cuentan las tomas cuya hora ya pasó o que ya se registraron. */
    fun resumirDia(
        fecha: LocalDate,
        medicamentos: List<Medicamento>,
        registros: Map<Pair<Long, LocalTime>, EstadoToma>,
        ahora: LocalDateTime
    ): ResumenDia {
        val tomas = tomasDelDia(fecha, medicamentos, registros, ahora)
            .filter { it.estado != EstadoToma.PENDIENTE }
        return ResumenDia(
            fecha = fecha,
            programadas = tomas.size,
            tomadas = tomas.count { it.estado == EstadoToma.TOMADA }
        )
    }

    /** Porcentaje de adherencia de varios días juntos (0 si no había nada programado). */
    fun porcentajeTotal(dias: List<ResumenDia>): Int {
        val programadas = dias.sumOf { it.programadas }
        if (programadas == 0) return 0
        return dias.sumOf { it.tomadas } * 100 / programadas
    }
}
