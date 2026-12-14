package mx.tecnm.mipastillero.recordatorios

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import mx.tecnm.mipastillero.data.EstadoToma
import mx.tecnm.mipastillero.data.PastilleroRepository
import mx.tecnm.mipastillero.util.PlanDeTomas
import mx.tecnm.mipastillero.util.enSegundoPlano
import java.time.LocalDate

/**
 * Recibe tanto la alarma de la toma como los botones de la notificación
 * ("Ya la tomé" y "Posponer").
 */
class RecordatorioReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val medId = intent.getLongExtra(Recordatorios.EXTRA_MED_ID, -1L)
        val horaTexto = intent.getStringExtra(Recordatorios.EXTRA_HORA)
        if (medId < 0 || horaTexto == null) return

        val hora = PlanDeTomas.textoAHora(horaTexto)
        val fecha = intent.getStringExtra(Recordatorios.EXTRA_FECHA)
            ?.let { LocalDate.parse(it) }
            ?: LocalDate.now()
        val repo = PastilleroRepository.get(context)

        enSegundoPlano {
            val med = repo.obtenerMedicamento(medId) ?: return@enSegundoPlano

            when (intent.action) {
                Recordatorios.ACCION_RECORDAR -> {
                    val pospuesta = intent.getBooleanExtra(Recordatorios.EXTRA_POSPUESTA, false)
                    // si es la alarma normal, dejamos lista la de mañana
                    if (!pospuesta) Recordatorios.programar(context, med)

                    // no avisar si la toma ya se registró desde la app
                    val yaRegistrada = repo.estadoDeToma(med.id, fecha, hora) != null
                    if (med.activo && !yaRegistrada) {
                        Notificaciones.mostrarRecordatorio(context, med, hora, fecha)
                    }
                }

                Recordatorios.ACCION_TOMADA -> {
                    repo.registrarToma(med.id, fecha, hora, EstadoToma.TOMADA)
                    Notificaciones.cancelar(context, med, hora)
                    val actualizado = repo.obtenerMedicamento(med.id)
                    if (actualizado != null && actualizado.quedanPocas) {
                        Notificaciones.mostrarPocasPastillas(context, actualizado)
                    }
                }

                Recordatorios.ACCION_POSPONER -> {
                    Notificaciones.cancelar(context, med, hora)
                    Recordatorios.posponer(context, med.id, hora, fecha)
                }
            }
        }
    }
}
