package mx.tecnm.mipastillero.data

import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Un medicamento que el usuario registró, con las horas del día en que debe tomarlo.
 *
 * @property existencias pastillas que le quedan; null si el usuario no quiere llevar ese control.
 * @property creado se usa para no contar como "olvidadas" las tomas anteriores al registro.
 */
data class Medicamento(
    val id: Long = 0,
    val nombre: String,
    val dosis: String,
    val notas: String = "",
    val horarios: List<LocalTime>,
    val existencias: Int? = null,
    val activo: Boolean = true,
    val creado: LocalDateTime = LocalDateTime.now()
) {
    val quedanPocas: Boolean
        get() = existencias != null && existencias <= LIMITE_POCAS

    companion object {
        const val LIMITE_POCAS = 5
        const val MAX_HORARIOS = 8
    }
}
