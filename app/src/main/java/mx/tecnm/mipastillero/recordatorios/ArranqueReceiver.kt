package mx.tecnm.mipastillero.recordatorios

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import mx.tecnm.mipastillero.data.PastilleroRepository
import mx.tecnm.mipastillero.util.enSegundoPlano

/**
 * Android borra todas las alarmas cuando el teléfono se apaga o la app se
 * actualiza, así que aquí se vuelven a programar.
 */
class ArranqueReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        enSegundoPlano {
            val meds = PastilleroRepository.get(context).obtenerMedicamentos()
            Recordatorios.programarTodos(context, meds)
        }
    }
}
