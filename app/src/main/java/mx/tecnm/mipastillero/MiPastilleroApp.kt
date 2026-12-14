package mx.tecnm.mipastillero

import android.app.Application
import mx.tecnm.mipastillero.recordatorios.Notificaciones

class MiPastilleroApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // crear un canal que ya existe no hace nada, así que es seguro llamarlo siempre
        Notificaciones.crearCanales(this)
    }
}
