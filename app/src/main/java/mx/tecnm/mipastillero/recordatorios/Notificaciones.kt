package mx.tecnm.mipastillero.recordatorios

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.data.Medicamento
import mx.tecnm.mipastillero.ui.MainActivity
import mx.tecnm.mipastillero.util.PlanDeTomas
import java.time.LocalDate
import java.time.LocalTime

object Notificaciones {

    private const val CANAL_TOMAS = "tomas"
    private const val CANAL_AVISOS = "avisos"
    private const val ID_POCAS_BASE = 900_000

    fun crearCanales(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val tomas = NotificationChannel(
            CANAL_TOMAS,
            context.getString(R.string.canal_tomas),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = context.getString(R.string.canal_tomas_desc) }

        val avisos = NotificationChannel(
            CANAL_AVISOS,
            context.getString(R.string.canal_avisos),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.canal_avisos_desc) }

        manager.createNotificationChannels(listOf(tomas, avisos))
    }

    // el permiso se revisa en hayPermiso(); lint no lo detecta porque está en otra función
    @SuppressLint("MissingPermission")
    fun mostrarRecordatorio(context: Context, med: Medicamento, hora: LocalTime, fecha: LocalDate) {
        if (!hayPermiso(context)) return

        val idNotif = idNotificacion(med, hora)
        val texto = context.getString(R.string.notif_texto, med.dosis, med.nombre)

        val builder = NotificationCompat.Builder(context, CANAL_TOMAS)
            .setSmallIcon(R.drawable.ic_pastilla)
            .setContentTitle(context.getString(R.string.notif_titulo, PlanDeTomas.horaATexto(hora)))
            .setContentText(texto)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(abrirApp(context))
            .addAction(
                R.drawable.ic_check,
                context.getString(R.string.accion_ya_la_tome),
                accion(context, Recordatorios.ACCION_TOMADA, med.id, hora, fecha, idNotif * 10 + 1)
            )
            .addAction(
                R.drawable.ic_reloj,
                context.getString(R.string.accion_posponer, Recordatorios.MINUTOS_POSPONER),
                accion(context, Recordatorios.ACCION_POSPONER, med.id, hora, fecha, idNotif * 10 + 2)
            )

        if (med.notas.isNotBlank()) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText("$texto\n${med.notas}"))
        }

        NotificationManagerCompat.from(context).notify(idNotif, builder.build())
    }

    @SuppressLint("MissingPermission")
    fun mostrarPocasPastillas(context: Context, med: Medicamento) {
        if (!hayPermiso(context) || med.existencias == null) return

        val texto = context.resources.getQuantityString(
            R.plurals.quedan_pastillas, med.existencias, med.existencias
        )
        val notif = NotificationCompat.Builder(context, CANAL_AVISOS)
            .setSmallIcon(R.drawable.ic_pastilla)
            .setContentTitle(context.getString(R.string.notif_pocas_titulo, med.nombre))
            .setContentText(texto)
            .setAutoCancel(true)
            .setContentIntent(abrirApp(context))
            .build()

        NotificationManagerCompat.from(context).notify(ID_POCAS_BASE + med.id.toInt(), notif)
    }

    fun cancelar(context: Context, med: Medicamento, hora: LocalTime) {
        NotificationManagerCompat.from(context).cancel(idNotificacion(med, hora))
    }

    private fun idNotificacion(med: Medicamento, hora: LocalTime): Int {
        val indice = med.horarios.indexOf(hora).coerceAtLeast(0)
        return Recordatorios.codigo(med.id, indice)
    }

    private fun hayPermiso(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun abrirApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun accion(
        context: Context,
        accion: String,
        medId: Long,
        hora: LocalTime,
        fecha: LocalDate,
        codigo: Int
    ): PendingIntent {
        val intent = Intent(context, RecordatorioReceiver::class.java)
            .setAction(accion)
            .putExtra(Recordatorios.EXTRA_MED_ID, medId)
            .putExtra(Recordatorios.EXTRA_HORA, PlanDeTomas.horaATexto(hora))
            .putExtra(Recordatorios.EXTRA_FECHA, fecha.toString())
        return PendingIntent.getBroadcast(
            context, codigo, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
