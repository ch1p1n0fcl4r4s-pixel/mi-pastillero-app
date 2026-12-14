package mx.tecnm.mipastillero.ui.hoy

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.data.EstadoToma
import mx.tecnm.mipastillero.data.TomaDelDia
import mx.tecnm.mipastillero.databinding.ItemTomaBinding
import mx.tecnm.mipastillero.util.paraMostrar

class TomasAdapter(
    private val alMarcar: (TomaDelDia, EstadoToma) -> Unit,
    private val alDeshacer: (TomaDelDia) -> Unit
) : ListAdapter<TomaDelDia, TomasAdapter.TomaViewHolder>(Comparador) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TomaViewHolder {
        val binding = ItemTomaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TomaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TomaViewHolder, position: Int) {
        holder.mostrar(getItem(position))
    }

    inner class TomaViewHolder(private val b: ItemTomaBinding) : RecyclerView.ViewHolder(b.root) {

        fun mostrar(toma: TomaDelDia) {
            val ctx = b.root.context
            val med = toma.medicamento

            b.textoHora.text = toma.hora.paraMostrar(ctx)
            b.textoNombre.text = med.nombre
            b.textoDosis.text = med.dosis

            b.textoExistencias.isVisible = med.quedanPocas
            if (med.quedanPocas && med.existencias != null) {
                b.textoExistencias.text = ctx.resources.getQuantityString(
                    R.plurals.quedan_pastillas, med.existencias, med.existencias
                )
            }

            val (textoEstado, color) = when (toma.estado) {
                EstadoToma.PENDIENTE -> R.string.estado_pendiente to R.color.estado_pendiente
                EstadoToma.ATRASADA -> R.string.estado_atrasada to R.color.estado_atrasada
                EstadoToma.TOMADA -> R.string.estado_tomada to R.color.estado_tomada
                EstadoToma.OMITIDA -> R.string.estado_omitida to R.color.estado_omitida
            }
            b.textoEstado.setText(textoEstado)
            b.textoEstado.setTextColor(ContextCompat.getColor(ctx, color))

            val sinRegistrar = toma.estado == EstadoToma.PENDIENTE || toma.estado == EstadoToma.ATRASADA
            b.botonTomada.isVisible = sinRegistrar
            b.botonOmitir.isVisible = sinRegistrar
            b.botonDeshacer.isVisible = !sinRegistrar

            b.botonTomada.setOnClickListener { alMarcar(toma, EstadoToma.TOMADA) }
            b.botonOmitir.setOnClickListener { alMarcar(toma, EstadoToma.OMITIDA) }
            b.botonDeshacer.setOnClickListener { alDeshacer(toma) }

            // TalkBack lee la tarjeta completa de una vez
            b.root.contentDescription = ctx.getString(
                R.string.desc_toma, b.textoHora.text, med.nombre, med.dosis, ctx.getString(textoEstado)
            )
        }
    }

    private object Comparador : DiffUtil.ItemCallback<TomaDelDia>() {
        override fun areItemsTheSame(a: TomaDelDia, b: TomaDelDia) =
            a.medicamento.id == b.medicamento.id && a.hora == b.hora

        override fun areContentsTheSame(a: TomaDelDia, b: TomaDelDia) = a == b
    }
}
