package com.example.dormecidade.tela

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.data.ApiClient
import com.example.dormecidade.databinding.FragmentResultadosRodadaBinding
import com.example.dormecidade.model.EstadoSalaResponse
import com.example.dormecidade.model.ResultadoRodada
import kotlinx.coroutines.launch

class ResultadosRodadaFragment : Fragment() {

    private var _binding: FragmentResultadosRodadaBinding? = null
    private val binding get() = _binding!!

    private val args: ResultadosRodadaFragmentArgs by navArgs()
    private lateinit var codigoSala: String
    private lateinit var nomeJogador: String

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultadosRodadaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        codigoSala = args.codigoSala
        nomeJogador = args.nomeJogador

        carregarResultadosDaRodada()
    }

    private fun carregarResultadosDaRodada() {
        lifecycleScope.launch {
            try {
                if (!isAdded) return@launch
                val response: EstadoSalaResponse = ApiClient.service.obterEstadoSala(codigoSala, nomeJogador)

                if (!isAdded) return@launch

                if (response.erro == null) {
                    val salaEstado = response
                    binding.textRodadaInfo.text = "Resultados da Rodada ${salaEstado.rodada ?: "N/A"}"

                    val ultimoResultado: ResultadoRodada? = salaEstado.resultados_rodadas?.lastOrNull()

                    if (ultimoResultado != null) {
                        // Exibe o que aconteceu na rodada
                        when (ultimoResultado.tipo) {
                            "noite" -> {
                                val mortos = ultimoResultado.mortos?.joinToString(", ")?.takeIf { it.isNotEmpty() } ?: "Ninguém"
                                binding.textMortosNaRodada.text = "Mortos nesta noite: $mortos"
                            }
                            "votacao" -> {
                                val expulso = ultimoResultado.expulso ?: "Ninguém"
                                binding.textMortosNaRodada.text = "Expulso na votação: $expulso"
                            }
                        }

                        // Lógica corrigida para o Vidente
                        val papelJogadorAtual = salaEstado.jogadores.find { it.id == nomeJogador }?.papel
                        if (papelJogadorAtual == "vidente") {
                            val minhaInvestigacao = ultimoResultado.investigacoes_vidente?.find { it["vidente"] == nomeJogador }
                            if (minhaInvestigacao != null) {
                                val alvo = minhaInvestigacao["alvo_investigado"] ?: "Desconhecido"
                                val papel = minhaInvestigacao["papel_revelado"] ?: "Desconhecido"
                                binding.textVidenteInfo.text = "Sua investigação revelou: $alvo é $papel."
                                binding.textVidenteInfo.visibility = View.VISIBLE
                            }
                        }

                    } else {
                        binding.textMortosNaRodada.text = "Nenhum resultado de rodada anterior disponível."
                    }

                    if (salaEstado.estado != "encerrado") {
                        binding.textStatusProximaFase.text = "Aguardando próxima fase..."
                    } else {
                        binding.textStatusProximaFase.text = "Fim de Jogo!"
                    }

                } else {
                    if (isAdded) Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("ResultadosRodada", "Erro ao carregar resultados: ${e.message}", e)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}