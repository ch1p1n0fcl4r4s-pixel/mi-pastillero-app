package mx.tecnm.mipastillero.data

import java.time.LocalDate
import java.time.LocalTime

enum class EstadoToma {
    PENDIENTE,  // todavía no llega la hora
    ATRASADA,   // ya pasó la hora y no se ha registrado nada
    TOMADA,
    OMITIDA
}

/** Una toma programada para un día concreto (lo que se ve en la pantalla "Hoy"). */
data class TomaDelDia(
    val medicamento: Medicamento,
    val hora: LocalTime,
    val estado: EstadoToma
)

/** Cuántas tomas había programadas un día y cuántas se tomaron. */
data class ResumenDia(
    val fecha: LocalDate,
    val programadas: Int,
    val tomadas: Int
) {
    val porcentaje: Int
        get() = if (programadas == 0) 0 else tomadas * 100 / programadas
}
