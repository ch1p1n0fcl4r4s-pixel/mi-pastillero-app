package mx.tecnm.mipastillero.ui.historial

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.tecnm.mipastillero.data.PastilleroRepository
import mx.tecnm.mipastillero.data.ResumenDia
import mx.tecnm.mipastillero.util.PlanDeTomas

class HistorialViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = PastilleroRepository.get(app)

    private val _dias = MutableLiveData<List<ResumenDia>>()
    val dias: LiveData<List<ResumenDia>> = _dias

    private val _porcentaje = MutableLiveData<Int>()
    val porcentaje: LiveData<Int> = _porcentaje

    fun cargar() {
        viewModelScope.launch {
            val resumen = repo.resumenUltimosDias(DIAS_HISTORIAL)
            _dias.value = resumen
            _porcentaje.value = PlanDeTomas.porcentajeTotal(resumen)
        }
    }

    companion object {
        const val DIAS_HISTORIAL = 7
    }
}
