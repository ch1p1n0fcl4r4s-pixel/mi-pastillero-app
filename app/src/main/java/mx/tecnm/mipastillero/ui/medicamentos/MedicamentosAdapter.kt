package mx.tecnm.mipastillero.ui.medicamentos

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.data.Medicamento
import mx.tecnm.mipastillero.databinding.ItemMedicamentoBinding
import mx.tecnm.mipastillero.util.paraMostrar

class MedicamentosAdapter(
    private val alTocar: (Medicamento) -> Unit
) : ListAdapter<Medicamento, MedicamentosAdapter.MedViewHolder>(Comparador) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedViewHolder {
        val binding = ItemMedicamentoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MedViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MedViewHolder, position: Int) {
        holder.mostrar(getItem(position))
    }

    inner class MedViewHolder(private val b: ItemMedicamentoBinding) : RecyclerView.ViewHolder(b.root) {

        fun mostrar(med: Medicamento) {
            val ctx = b.root.context
            b.textoNombre.text = med.nombre
            b.textoDosis.text = med.dosis
            b.textoHorarios.text = med.horarios.joinToString("  ·  ") { it.paraMostrar(ctx) }

            b.textoPausado.isVisible = !med.activo
            b.root.alpha = if (med.activo) 1f else 0.6f

            val existencias = med.existencias
            b.textoExistencias.isVisible = existencias != null
            if (existencias != null) {
                b.textoExistencias.text = ctx.resources.getQuantityString(
                    R.plurals.quedan_pastillas, existencias, existencias
                )
                val color = if (med.quedanPocas) R.color.estado_atrasada else R.color.texto_secundario
                b.textoExistencias.setTextColor(ContextCompat.getColor(ctx, color))
            }

            b.root.setOnClickListener { alTocar(med) }
        }
    }

    private object Comparador : DiffUtil.ItemCallback<Medicamento>() {
        override fun areItemsTheSame(a: Medicamento, b: Medicamento) = a.id == b.id
        override fun areContentsTheSame(a: Medicamento, b: Medicamento) = a == b
    }
}
