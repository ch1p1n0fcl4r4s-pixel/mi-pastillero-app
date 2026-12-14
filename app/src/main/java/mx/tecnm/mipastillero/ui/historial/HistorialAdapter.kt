package mx.tecnm.mipastillero.ui.historial

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import mx.tecnm.mipastillero.R
import mx.tecnm.mipastillero.data.ResumenDia
import mx.tecnm.mipastillero.databinding.ItemHistorialBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class HistorialAdapter : ListAdapter<ResumenDia, HistorialAdapter.DiaViewHolder>(Comparador) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DiaViewHolder {
        val binding = ItemHistorialBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DiaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DiaViewHolder, position: Int) {
        holder.mostrar(getItem(position))
    }

    class DiaViewHolder(private val b: ItemHistorialBinding) : RecyclerView.ViewHolder(b.root) {

        fun mostrar(dia: ResumenDia) {
            val ctx = b.root.context
            b.textoDia.text = when (dia.fecha) {
                LocalDate.now() -> ctx.getString(R.string.hoy)
                LocalDate.now().minusDays(1) -> ctx.getString(R.string.ayer)
                else -> dia.fecha.format(FORMATO_DIA).replaceFirstChar { it.uppercase() }
            }

            if (dia.programadas == 0) {
                b.textoDetalle.setText(R.string.sin_tomas_programadas)
                b.progresoDia.progress = 0
            } else {
                b.textoDetalle.text = ctx.getString(R.string.detalle_dia, dia.tomadas, dia.programadas)
                b.progresoDia.progress = dia.porcentaje
            }
        }
    }

    private object Comparador : DiffUtil.ItemCallback<ResumenDia>() {
        override fun areItemsTheSame(a: ResumenDia, b: ResumenDia) = a.fecha == b.fecha
        override fun areContentsTheSame(a: ResumenDia, b: ResumenDia) = a == b
    }

    companion object {
        private val FORMATO_DIA = DateTimeFormatter.ofPattern("EEEE d MMM", Locale.forLanguageTag("es-MX"))
    }
}
