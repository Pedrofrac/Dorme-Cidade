package com.example.dormecidade.tela

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.data.ApiClient
import com.example.dormecidade.databinding.FragmentResultadoFinalBinding
import kotlinx.coroutines.launch

class ResultadoFinalFragment : Fragment() {

    private var _binding: FragmentResultadoFinalBinding? = null
    private val binding get() = _binding!!

    private val args: ResultadoFinalFragmentArgs by navArgs()
    private lateinit var codigoSala: String
    private lateinit var mensagemResultado: String // Continua como String não anulável

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultadoFinalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        codigoSala = args.codigoSala
        // CORREÇÃO APLICADA AQUI (Opção 2)
        mensagemResultado = args.mensagemResultado ?: "O jogo acabou!" // Fornece valor padrão se null

        binding.textMensagemResultado.text = mensagemResultado

        carregarDetalhesFinaisDoJogo()

        binding.btnVoltarInicio.setOnClickListener {
            findNavController().navigate(ResultadoFinalFragmentDirections.acaoResultadoFinalParaTelaInicial())
        }
    }

    private fun carregarDetalhesFinaisDoJogo() {
        lifecycleScope.launch {
            try {
                // Passar null para nomeJogador se a API permitir e for o comportamento desejado
                // para obter o estado geral da sala sem contexto de um jogador específico.
                val response = ApiClient.service.obterEstadoSala(codigoSala, null)
                if (response.erro == null) {
                    val salaEstado = response
                    // Verifica se jogadoresFinais não é nulo antes de iterar
                    val jogadoresFinais = salaEstado.jogadores ?: emptyList() // Usa lista vazia se for nulo

                    val sb = StringBuilder("Todos os jogadores:\n")
                    jogadoresFinais.forEach { jogador ->
                        // Adiciona verificação de nulidade para jogador.papel também, se necessário
                        sb.append("- ${jogador.nome} (${jogador.papel ?: "Desconhecido"}) ${if (jogador.vivo) "(Vivo)" else "(Morto)"}\n")
                    }
                    binding.textJogadoresFinais.text = sb.toString()

                } else {
                    Toast.makeText(requireContext(), response.erro ?: "Erro desconhecido ao carregar detalhes.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("ResultadoFinalFragment", "Erro ao carregar detalhes finais: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro de conexão ao carregar detalhes finais.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}