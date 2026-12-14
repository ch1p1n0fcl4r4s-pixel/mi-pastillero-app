package mx.tecnm.mipastillero.recordatorios

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import mx.tecnm.mipastillero.data.Medicamento
import mx.tecnm.mipastillero.util.PlanDeTomas
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Programa y cancela las alarmas de cada horario.
 *
 * Cada horario tiene su propia alarma de un solo disparo. Cuando suena,
 * el receiver vuelve a programar la del día siguiente. Se hace así porque
 * setRepeating() no es exacto en Android moderno.
 */
object Recordatorios {

    const val ACCION_RECORDAR = "mx.tecnm.mipastillero.RECORDAR"
    const val ACCION_TOMADA = "mx.tecnm.mipastillero.TOMADA"
    const val ACCION_POSPONER = "mx.tecnm.mipastillero.POSPONER"

    const val EXTRA_MED_ID = "med_id"
    const val EXTRA_HORA = "hora"
    const val EXTRA_FECHA = "fecha"
    const val EXTRA_POSPUESTA = "pospuesta"

    const val MINUTOS_POSPONER = 10L

    private const val TAG = "Recordatorios"

    fun programarTodos(context: Context, medicamentos: List<Medicamento>) {
        medicamentos.forEach { programar(context, it) }
    }

    /** Programa la próxima alarma de cada horario del medicamento. */
    fun programar(context: Context, med: Medicamento) {
        cancelar(context, med.id)
        if (!med.activo) return

        med.horarios.forEachIndexed { indice, hora ->
            val cuando = proximaOcurrencia(hora, LocalDateTime.now())
            val intent = intentAlarma(context, med.id, hora, pospuesta = false)
            val pi = PendingIntent.getBroadcast(
                context, codigo(med.id, indice), intent, FLAGS
            )
            ponerAlarma(context, cuando, pi)
        }
    }

    /** Vuelve a avisar en [MINUTOS_POSPONER] minutos. */
    fun posponer(context: Context, medId: Long, hora: LocalTime, fecha: LocalDate) {
        val intent = intentAlarma(context, medId, hora, pospuesta = true)
            .putExtra(EXTRA_FECHA, fecha.toString())
        val pi = PendingIntent.getBroadcast(
            context, codigoPospuesta(medId, hora), intent, FLAGS
        )
        ponerAlarma(context, LocalDateTime.now().plusMinutes(MINUTOS_POSPONER), pi)
    }

    /**
     * Cancela todas las alarmas posibles del medicamento. Se recorren todos los
     * índices porque al editar pudo haber tenido más horarios que ahora.
     */
    fun cancelar(context: Context, medId: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        for (indice in 0 until Medicamento.MAX_HORARIOS) {
            val intent = Intent(context, RecordatorioReceiver::class.java).setAction(ACCION_RECORDAR)
            val pi = PendingIntent.getBroadcast(
                context, codigo(medId, indice), intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun proximaOcurrencia(hora: LocalTime, ahora: LocalDateTime): LocalDateTime {
        val hoy = LocalDateTime.of(ahora.toLocalDate(), hora)
        return if (hoy.isAfter(ahora)) hoy else hoy.plusDays(1)
    }

    /** Identificador de la alarma y de la notificación de un horario. */
    fun codigo(medId: Long, indice: Int): Int = (medId * 100 + indice).toInt()

    private fun codigoPospuesta(medId: Long, hora: LocalTime): Int =
        (medId * 10_000 + hora.hour * 100 + hora.minute).toInt() * -1

    private fun intentAlarma(context: Context, medId: Long, hora: LocalTime, pospuesta: Boolean) =
        Intent(context, RecordatorioReceiver::class.java)
            .setAction(ACCION_RECORDAR)
            .putExtra(EXTRA_MED_ID, medId)
            .putExtra(EXTRA_HORA, PlanDeTomas.horaATexto(hora))
            .putExtra(EXTRA_POSPUESTA, pospuesta)

    private fun ponerAlarma(context: Context, cuando: LocalDateTime, pi: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java)
        val millis = cuando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val exactaPermitida = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exactaPermitida) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            } else {
                // sin permiso de alarma exacta puede llegar unos minutos tarde, pero llega
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "No se pudo poner alarma exacta, se usa una aproximada", e)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
}
