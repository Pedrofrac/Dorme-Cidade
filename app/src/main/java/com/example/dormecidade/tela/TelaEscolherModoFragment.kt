package com.example.dormecidade.tela

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.databinding.FragmentTelaEscolherModoBinding

class TelaEscolherModoFragment : Fragment() {

    private var _binding: FragmentTelaEscolherModoBinding? = null
    private val binding get() = _binding!!

    private val args: TelaEscolherModoFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTelaEscolherModoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val nomeJogadorRecebido = args.nomeJogador

        binding.btnCriarSala.setOnClickListener {
            if (nomeJogadorRecebido.isBlank()) {
                Toast.makeText(requireContext(), "Nome do jogador não definido.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val actionCriar = TelaEscolherModoFragmentDirections.acaoEscolherModoParaCriarSala(
                nomeJogador = nomeJogadorRecebido,
                souCriador = true,
                codigoSala = "" // Passar uma string vazia, será gerado um novo código
            )
            findNavController().navigate(actionCriar)
        }

        binding.btnEntrarSala.setOnClickListener {
            if (nomeJogadorRecebido.isBlank()) {
                Toast.makeText(requireContext(), "Nome do jogador não definido.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val actionEntrar = TelaEscolherModoFragmentDirections.acaoEscolherModoParaEscolherSala(
                nomeJogador = nomeJogadorRecebido
            )
            findNavController().navigate(actionEntrar)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}