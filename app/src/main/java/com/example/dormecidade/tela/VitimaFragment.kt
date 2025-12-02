package com.example.dormecidade.tela

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.dormecidade.databinding.FragmentVitimaBinding // Certifique-se que o nome do binding está correto

class VitimaFragment : Fragment() {

    private var _binding: FragmentVitimaBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVitimaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Acessa os argumentos passados pelo controlador, como a mensagem do narrador
        arguments?.let {
            val mensagemNarrador = it.getString("mensagem", "É noite. Tente sobreviver!")

            // Supondo que seu layout 'fragment_vitima.xml' tem TextViews com estes IDs
            // Se os nomes forem diferentes, ajuste aqui.
            binding.textViewVitimaInfo.text = "Você é uma Vítima"
            binding.textViewVitimaInstrucoes.text = mensagemNarrador
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}