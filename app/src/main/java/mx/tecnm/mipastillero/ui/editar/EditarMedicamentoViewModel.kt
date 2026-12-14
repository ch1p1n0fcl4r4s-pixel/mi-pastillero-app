package mx.tecnm.mipastillero.ui.editar

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.data.Medicamento
import mx.tecnm.mipastillero.data.PastilleroRepository
import mx.tecnm.mipastillero.recordatorios.Recordatorios
import mx.tecnm.mipastillero.util.PlanDeTomas
import java.time.LocalDateTime
import java.time.LocalTime

class EditarMedicamentoViewModel(app: Application) : AndroidViewModel(app) {

    enum class Campo { NOMBRE, DOSIS, HORARIOS }

    sealed class Resultado {
        object Guardado : Resultado()
        object Eliminado : Resultado()
        data class Error(val campo: Campo, @StringRes val mensaje: Int) : Resultado()
    }

    private val repo = PastilleroRepository.get(app)

    /** Medicamento original cuando se está editando (null si es nuevo). */
    private val _original = MutableLiveData<Medicamento?>()
    val original: LiveData<Medicamento?> = _original

    private val _horarios = MutableLiveData<List<LocalTime>>(emptyList())
    val horarios: LiveData<List<LocalTime>> = _horarios

    private val _resultado = MutableLiveData<Resultado?>()
    val resultado: LiveData<Resultado?> = _resultado

    private var yaCargado = false

    val esNuevo: Boolean
        get() = _original.value == null

    fun cargar(id: Long) {
        if (yaCargado) return  // evita recargar al girar la pantalla
        yaCargado = true
        if (id <= 0) return

        viewModelScope.launch {
            val med = repo.obtenerMedicamento(id)
            _original.value = med
            _horarios.value = med?.horarios ?: emptyList()
        }
    }

    /** @return false si ya se llegó al máximo de horarios */
    fun agregarHorario(hora: LocalTime): Boolean {
        val actuales = _horarios.value.orEmpty()
        if (actuales.size >= Medicamento.MAX_HORARIOS) return false
        _horarios.value = (actuales + hora).distinct().sorted()
        return true
    }

    fun quitarHorario(hora: LocalTime) {
        _horarios.value = _horarios.value.orEmpty() - hora
    }

    fun repetirCada(horas: Int) {
        val inicio = _horarios.value.orEmpty().firstOrNull() ?: LocalTime.of(8, 0)
        _horarios.value = PlanDeTomas.cadaNHoras(inicio, horas)
    }

    fun guardar(nombre: String, dosis: String, notas: String, existenciasTexto: String, activo: Boolean) {
        val horarios = _horarios.value.orEmpty()

        val error = when {
            nombre.isBlank() -> Resultado.Error(Campo.NOMBRE, R.string.error_nombre)
            dosis.isBlank() -> Resultado.Error(Campo.DOSIS, R.string.error_dosis)
            horarios.isEmpty() -> Resultado.Error(Campo.HORARIOS, R.string.error_horarios)
            else -> null
        }
        if (error != null) {
            _resultado.value = error
            return
        }

        val anterior = _original.value
        val med = Medicamento(
            id = anterior?.id ?: 0,
            nombre = nombre.trim(),
            dosis = dosis.trim(),
            notas = notas.trim(),
            horarios = horarios,
            existencias = existenciasTexto.trim().toIntOrNull(),
            activo = activo,
            creado = anterior?.creado ?: LocalDateTime.now()
        )

        viewModelScope.launch {
            val id = repo.guardar(med)
            Recordatorios.programar(getApplication<Application>(), med.copy(id = id))
            _resultado.value = Resultado.Guardado
        }
    }

    fun eliminar() {
        val med = _original.value ?: return
        viewModelScope.launch {
            Recordatorios.cancelar(getApplication<Application>(), med.id)
            repo.eliminar(med.id)
            _resultado.value = Resultado.Eliminado
        }
    }

    fun errorMostrado() {
        _resultado.value = null
    }
}
