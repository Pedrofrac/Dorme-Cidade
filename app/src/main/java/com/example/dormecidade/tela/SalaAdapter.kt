package com.example.dormecidade.tela

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.dormecidade.R
import com.example.dormecidade.model.SalaResumo

class SalaAdapter(
    private var salas: List<SalaResumo>,
    private val onClick: (SalaResumo) -> Unit
) : RecyclerView.Adapter<SalaAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtCodigo: TextView = itemView.findViewById(R.id.txtCodigo)
        private val txtPlayers: TextView = itemView.findViewById(R.id.txtPlayers)

        fun bind(sala: SalaResumo) {
            txtCodigo.text = sala.codigo
            // Use o novo nome do campo
            txtPlayers.text = "${sala.num_jogadores} jogador(es)"
            itemView.setOnClickListener { onClick(sala) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sala, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(salas[position])
    }

    override fun getItemCount(): Int = salas.size

    fun update(newSalas: List<SalaResumo>) {
        salas = newSalas
        notifyDataSetChanged()
    }
}