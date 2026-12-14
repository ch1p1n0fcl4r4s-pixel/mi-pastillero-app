package mx.tecnm.mipastillero.ui.editar

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.databinding.ActivityEditarMedicamentoBinding
import mx.tecnm.mipastillero.ui.editar.EditarMedicamentoViewModel.Campo
import mx.tecnm.mipastillero.ui.editar.EditarMedicamentoViewModel.Resultado
import mx.tecnm.mipastillero.util.paraMostrar
import java.time.LocalTime

class EditarMedicamentoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditarMedicamentoBinding
    private val viewModel: EditarMedicamentoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditarMedicamentoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val id = intent.getLongExtra(EXTRA_ID, 0L)
        setTitle(if (id > 0) R.string.titulo_editar else R.string.titulo_nuevo)

        // Los campos de texto guardan su contenido solos al girar la pantalla,
        // así que solo se llenan desde la BD la primera vez.
        val primeraVez = savedInstanceState == null
        viewModel.cargar(id)
        viewModel.original.observe(this) { med ->
            invalidateOptionsMenu()
            if (med != null && primeraVez) {
                binding.campoNombre.setText(med.nombre)
                binding.campoDosis.setText(med.dosis)
                binding.campoNotas.setText(med.notas)
                binding.campoExistencias.setText(med.existencias?.toString() ?: "")
                binding.switchActivo.isChecked = med.activo
            }
        }

        viewModel.horarios.observe(this) { mostrarHorarios(it) }
        viewModel.resultado.observe(this) { manejarResultado(it) }

        binding.botonAgregarHora.setOnClickListener { pedirHora() }
        binding.botonRepetir.setOnClickListener { elegirFrecuencia() }
        binding.botonGuardar.setOnClickListener { guardar() }

        // quitar el error en cuanto el usuario empieza a corregir
        binding.campoNombre.doAfterTextChanged { binding.capaNombre.error = null }
        binding.campoDosis.doAfterTextChanged { binding.capaDosis.error = null }

        // si se giró la pantalla con el reloj abierto, hay que volver a escucharlo
        (supportFragmentManager.findFragmentByTag(TAG_RELOJ) as? MaterialTimePicker)
            ?.let { escucharReloj(it) }
    }

    private fun mostrarHorarios(horarios: List<LocalTime>) {
        binding.grupoHorarios.removeAllViews()
        horarios.forEach { hora ->
            val chip = Chip(this).apply {
                text = hora.paraMostrar(context)
                isCloseIconVisible = true
                closeIconContentDescription = getString(R.string.desc_quitar_hora, text)
                setOnCloseIconClickListener { viewModel.quitarHorario(hora) }
            }
            binding.grupoHorarios.addView(chip)
        }
        binding.textoSinHorarios.isVisible = horarios.isEmpty()
        if (horarios.isNotEmpty()) binding.textoErrorHorarios.isVisible = false
    }

    private fun pedirHora() {
        val reloj = MaterialTimePicker.Builder()
            .setTimeFormat(if (DateFormat.is24HourFormat(this)) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H)
            .setHour(8)
            .setMinute(0)
            .setTitleText(R.string.elegir_hora)
            .build()
        escucharReloj(reloj)
        reloj.show(supportFragmentManager, TAG_RELOJ)
    }

    private fun escucharReloj(reloj: MaterialTimePicker) {
        reloj.addOnPositiveButtonClickListener {
            val agregado = viewModel.agregarHorario(LocalTime.of(reloj.hour, reloj.minute))
            if (!agregado) {
                Snackbar.make(binding.root, R.string.max_horarios, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun elegirFrecuencia() {
        val opciones = intArrayOf(24, 12, 8, 6)
        val textos = opciones.map { getString(R.string.cada_n_horas, it) }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.repetir_titulo)
            .setItems(textos) { _, i -> viewModel.repetirCada(opciones[i]) }
            .setNegativeButton(R.string.cancelar, null)
            .show()
    }

    private fun guardar() {
        viewModel.guardar(
            nombre = binding.campoNombre.text?.toString().orEmpty(),
            dosis = binding.campoDosis.text?.toString().orEmpty(),
            notas = binding.campoNotas.text?.toString().orEmpty(),
            existenciasTexto = binding.campoExistencias.text?.toString().orEmpty(),
            activo = binding.switchActivo.isChecked
        )
    }

    private fun manejarResultado(resultado: Resultado?) {
        when (resultado) {
            null -> Unit
            Resultado.Guardado, Resultado.Eliminado -> finish()
            is Resultado.Error -> {
                val mensaje = getString(resultado.mensaje)
                when (resultado.campo) {
                    Campo.NOMBRE -> binding.capaNombre.error = mensaje
                    Campo.DOSIS -> binding.capaDosis.error = mensaje
                    Campo.HORARIOS -> {
                        binding.textoErrorHorarios.text = mensaje
                        binding.textoErrorHorarios.isVisible = true
                    }
                }
                viewModel.errorMostrado()
            }
        }
    }

    private fun confirmarEliminar() {
        val nombre = viewModel.original.value?.nombre ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.eliminar_titulo, nombre))
            .setMessage(R.string.eliminar_mensaje)
            .setPositiveButton(R.string.eliminar) { _, _ -> viewModel.eliminar() }
            .setNegativeButton(R.string.cancelar, null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_editar, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        // solo se puede eliminar algo que ya existe
        menu.findItem(R.id.accion_eliminar)?.isVisible = !viewModel.esNuevo
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> {
            finish()
            true
        }
        R.id.accion_eliminar -> {
            confirmarEliminar()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    companion object {
        private const val EXTRA_ID = "id_medicamento"
        private const val TAG_RELOJ = "reloj"

        fun crearIntent(context: Context, idMedicamento: Long = 0L): Intent =
            Intent(context, EditarMedicamentoActivity::class.java)
                .putExtra(EXTRA_ID, idMedicamento)
    }
}
