package mx.tecnm.mipastillero.util

import android.content.BroadcastReceiver
import android.content.Context
import android.text.format.DateFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Permite que un BroadcastReceiver haga trabajo de base de datos sin bloquear
 * el hilo principal. goAsync() le da al receiver unos segundos extra.
 */
fun BroadcastReceiver.enSegundoPlano(bloque: suspend CoroutineScope.() -> Unit) {
    val pendiente = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            bloque()
        } finally {
            pendiente.finish()
        }
    }
}

private val FORMATO_24 = DateTimeFormatter.ofPattern("HH:mm")
private val FORMATO_12 = DateTimeFormatter.ofPattern("h:mm a", Locale.forLanguageTag("es-MX"))

/** Muestra la hora respetando si el teléfono usa formato de 12 o 24 horas. */
fun LocalTime.paraMostrar(context: Context): String =
    if (DateFormat.is24HourFormat(context)) format(FORMATO_24) else format(FORMATO_12)
