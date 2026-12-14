package mx.tecnm.mipastillero.ui.hoy

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.tecnm.mipastillero.data.EstadoToma
import mx.tecnm.mipastillero.data.PastilleroRepository
import mx.tecnm.mipastillero.data.TomaDelDia
import mx.tecnm.mipastillero.recordatorios.Notificaciones
import java.time.LocalDate

class HoyViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = PastilleroRepository.get(app)

    private val _tomas = MutableLiveData<List<TomaDelDia>>()
    val tomas: LiveData<List<TomaDelDia>> = _tomas

    fun cargar() {
        viewModelScope.launch {
            _tomas.value = repo.tomasDelDia(LocalDate.now())
        }
    }

    fun marcar(toma: TomaDelDia, estado: EstadoToma) {
        viewModelScope.launch {
            val med = toma.medicamento
            repo.registrarToma(med.id, LocalDate.now(), toma.hora, estado)
            // si la notificación de esa toma sigue en la barra, ya no hace falta
            Notificaciones.cancelar(getApplication<Application>(), med, toma.hora)
            cargar()
        }
    }

    fun deshacer(toma: TomaDelDia) {
        viewModelScope.launch {
            repo.deshacerToma(toma.medicamento.id, LocalDate.now(), toma.hora)
            cargar()
        }
    }
}
