package mx.tecnm.mipastillero.ui.hoy

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.data.EstadoToma
import mx.tecnm.mipastillero.databinding.FragmentHoyBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class HoyFragment : Fragment(R.layout.fragment_hoy) {

    private var _binding: FragmentHoyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HoyViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHoyBinding.bind(view)

        val adaptador = TomasAdapter(
            alMarcar = { toma, estado -> viewModel.marcar(toma, estado) },
            alDeshacer = { toma -> viewModel.deshacer(toma) }
        )
        binding.listaTomas.adapter = adaptador

        val formatoFecha = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-MX"))
        binding.textoFecha.text = LocalDate.now().format(formatoFecha)
            .replaceFirstChar { it.uppercase() }

        viewModel.tomas.observe(viewLifecycleOwner) { tomas ->
            adaptador.submitList(tomas)
            binding.vistaVacia.isVisible = tomas.isEmpty()
            binding.listaTomas.isVisible = tomas.isNotEmpty()

            val tomadas = tomas.count { it.estado == EstadoToma.TOMADA }
            binding.textoResumen.text = getString(R.string.resumen_hoy, tomadas, tomas.size)
            binding.progresoHoy.max = tomas.size.coerceAtLeast(1)
            binding.progresoHoy.setProgressCompat(tomadas, true)
        }
    }

    override fun onResume() {
        super.onResume()
        requireActivity().setTitle(R.string.titulo_hoy)
        // se recarga cada vez por si el usuario marcó una toma desde la notificación
        viewModel.cargar()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
