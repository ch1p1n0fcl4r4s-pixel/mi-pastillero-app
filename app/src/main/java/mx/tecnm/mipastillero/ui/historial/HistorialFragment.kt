package mx.tecnm.mipastillero.ui.historial

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.databinding.FragmentHistorialBinding

class HistorialFragment : Fragment(R.layout.fragment_historial) {

    private var _binding: FragmentHistorialBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HistorialViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHistorialBinding.bind(view)

        val adaptador = HistorialAdapter()
        binding.listaDias.adapter = adaptador

        viewModel.dias.observe(viewLifecycleOwner) { adaptador.submitList(it) }

        viewModel.porcentaje.observe(viewLifecycleOwner) { porcentaje ->
            binding.textoPorcentaje.text = getString(R.string.porcentaje, porcentaje)
            binding.progresoSemana.setProgressCompat(porcentaje, true)
            binding.textoMensaje.setText(
                when {
                    porcentaje >= 90 -> R.string.mensaje_excelente
                    porcentaje >= 70 -> R.string.mensaje_bien
                    else -> R.string.mensaje_mejorar
                }
            )
        }

        binding.botonCompartir.setOnClickListener { compartirReporte() }
    }

    override fun onResume() {
        super.onResume()
        requireActivity().setTitle(R.string.titulo_historial)
        viewModel.cargar()
    }

    /** Arma un texto sencillo para mandárselo al médico o a un familiar por WhatsApp, correo, etc. */
    private fun compartirReporte() {
        val dias = viewModel.dias.value ?: return
        val porcentaje = viewModel.porcentaje.value ?: 0

        val texto = buildString {
            appendLine(getString(R.string.reporte_titulo))
            appendLine(getString(R.string.reporte_cumplimiento, porcentaje))
            appendLine()
            dias.filter { it.programadas > 0 }.forEach { dia ->
                appendLine(getString(R.string.reporte_linea, dia.fecha.toString(), dia.tomadas, dia.programadas))
            }
        }

        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, texto)
        startActivity(Intent.createChooser(intent, getString(R.string.compartir_con)))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
