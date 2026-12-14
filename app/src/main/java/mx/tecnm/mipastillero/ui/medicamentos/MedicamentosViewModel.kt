package mx.tecnm.mipastillero.ui.medicamentos

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.tecnm.mipastillero.data.Medicamento
import mx.tecnm.mipastillero.data.PastilleroRepository

class MedicamentosViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = PastilleroRepository.get(app)

    private val _medicamentos = MutableLiveData<List<Medicamento>>()
    val medicamentos: LiveData<List<Medicamento>> = _medicamentos

    fun cargar() {
        viewModelScope.launch {
            _medicamentos.value = repo.obtenerMedicamentos()
        }
    }
}
