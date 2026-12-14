package mx.tecnm.mipastillero.ui.medicamentos

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.databinding.FragmentMedicamentosBinding
import mx.tecnm.mipastillero.ui.editar.EditarMedicamentoActivity

class MedicamentosFragment : Fragment(R.layout.fragment_medicamentos) {

    private var _binding: FragmentMedicamentosBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MedicamentosViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentMedicamentosBinding.bind(view)

        val adaptador = MedicamentosAdapter { med ->
            startActivity(EditarMedicamentoActivity.crearIntent(requireContext(), med.id))
        }
        binding.listaMedicamentos.adapter = adaptador

        binding.botonAgregar.setOnClickListener {
            startActivity(EditarMedicamentoActivity.crearIntent(requireContext()))
        }

        viewModel.medicamentos.observe(viewLifecycleOwner) { lista ->
            adaptador.submitList(lista)
            binding.vistaVacia.isVisible = lista.isEmpty()
        }
    }

    override fun onResume() {
        super.onResume()
        requireActivity().setTitle(R.string.titulo_medicamentos)
        viewModel.cargar()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
