package com.example.dormecidade.tela

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.data.ApiClient
import com.example.dormecidade.databinding.FragmentVotacaoBinding
import com.example.dormecidade.model.AcaoRequest
import com.example.dormecidade.model.Jogador
import kotlinx.coroutines.launch

class VotacaoFragment : Fragment() {

    private var _binding: FragmentVotacaoBinding? = null
    private val binding get() = _binding!!

    private val args: VotacaoFragmentArgs by navArgs()
    private lateinit var codigoSala: String
    private lateinit var nomeJogador: String

    private var jogadoresElegiveisParaVoto = listOf<Jogador>()
    private var jaVotouNestaRodada: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVotacaoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        codigoSala = args.codigoSala
        nomeJogador = args.nomeJogador

        binding.textViewInfoVotacao.text = "É hora de votar!"

        // Carrega a lista de jogadores apenas uma vez ao criar a tela
        carregarJogadoresParaVotacao()

        binding.buttonConfirmarVoto.setOnClickListener {
            if (jaVotouNestaRodada) {
                Toast.makeText(requireContext(), "Você já votou nesta rodada.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val posicao = binding.spinnerJogadoresVotacao.selectedItemPosition
            if (posicao in jogadoresElegiveisParaVoto.indices) {
                val jogadorEscolhido = jogadoresElegiveisParaVoto[posicao]
                enviarVoto(jogadorEscolhido.id) // Envia o ID do jogador alvo
            } else {
                Toast.makeText(requireContext(), "Selecione um jogador para votar.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun carregarJogadoresParaVotacao() {
        lifecycleScope.launch {
            try {
                if (!isAdded) return@launch
                val estadoSala = ApiClient.service.obterEstadoSala(codigoSala, nomeJogador)

                if (estadoSala.erro == null) {
                    // Filtra para mostrar apenas outros jogadores vivos
                    jogadoresElegiveisParaVoto = estadoSala.jogadores.filter { it.vivo && it.id != nomeJogador }
                    val nomesJogadores = jogadoresElegiveisParaVoto.mapNotNull { it.nome }

                    context?.let {
                        val adapter = ArrayAdapter(
                            it,
                            android.R.layout.simple_spinner_item,
                            nomesJogadores
                        )
                        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        binding.spinnerJogadoresVotacao.adapter = adapter
                    }
                } else {
                    if (isAdded) Toast.makeText(requireContext(), estadoSala.erro, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("VotacaoFragment", "Erro ao carregar jogadores: ${e.message}", e)
                if (isAdded) Toast.makeText(requireContext(), "Erro ao carregar jogadores.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun enviarVoto(idAlvo: String) {
        lifecycleScope.launch {
            try {
                val request = AcaoRequest(
                    nome_jogador = nomeJogador,
                    acao_tipo = "votar_expulsar",
                    alvo_nome = idAlvo
                )
                val response = ApiClient.service.enviarAcao(codigoSala, request)

                if (!isAdded) return@launch

                if (response.erro == null) {
                    Toast.makeText(requireContext(), response.mensagem ?: "Voto registrado!", Toast.LENGTH_SHORT).show()
                    jaVotouNestaRodada = true
                    binding.spinnerJogadoresVotacao.isEnabled = false
                    binding.buttonConfirmarVoto.isEnabled = false
                    binding.textViewInfoVotacao.text = "Seu voto foi registrado. Aguardando o fim da votação."

                    setFragmentResult("acao_completa", Bundle().apply {
                        putBoolean("sucesso", true)
                    })
                } else {
                    if (isAdded) Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("VotacaoFragment", "Erro ao enviar voto: ${e.message}", e)
                if (isAdded) Toast.makeText(requireContext(), "Erro de conexão ao enviar voto.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}