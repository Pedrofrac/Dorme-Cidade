package com.example.dormecidade.ui.fragmentos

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
// A importação 'navArgs' não é mais necessária aqui
import com.example.dormecidade.data.ApiClient
import com.example.dormecidade.databinding.FragmentMedicoBinding
import com.example.dormecidade.model.AcaoRequest
import com.example.dormecidade.model.Jogador
import kotlinx.coroutines.launch

class MedicoFragment : Fragment() {

    private var _binding: FragmentMedicoBinding? = null
    private val binding get() = _binding!!

    // REMOÇÃO: A linha abaixo foi removida pois causava os erros.
    // private val args: MedicoFragmentArgs by navArgs()

    // MUDANÇA: As variáveis agora serão inicializadas em onViewCreated.
    private lateinit var codigoSala: String
    private lateinit var nomeJogador: String

    private var jogadoresVivos = listOf<Jogador>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMedicoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // CORREÇÃO: Pegamos os argumentos diretamente do bundle.
        // O 'requireArguments()' garante que os dados foram passados.
        arguments?.let {
            codigoSala = it.getString("codigoSala")!!
            nomeJogador = it.getString("nomeJogador")!!
        }

        carregarJogadoresDoServidor()

        binding.btnEnviarEscolha.setOnClickListener {
            if (jogadoresVivos.isNotEmpty()) { // Checagem para evitar crash se a lista estiver vazia
                val posicao = binding.spinnerJogadores.selectedItemPosition
                if (posicao in jogadoresVivos.indices) {
                    val jogadorEscolhido = jogadoresVivos[posicao]
                    enviarEscolhaMedico(jogadorEscolhido.id) // Envia o ID do jogador como alvo
                }
            } else {
                Toast.makeText(requireContext(), "Não há jogadores para proteger.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun carregarJogadoresDoServidor() {
        lifecycleScope.launch {
            try {
                val estadoSala = ApiClient.service.obterEstadoSala(codigoSala, nomeJogador)
                if (estadoSala.erro == null) {
                    jogadoresVivos = estadoSala.jogadores.filter { it.vivo }
                    val nomesJogadores = jogadoresVivos.map { it.nome }

                    // Verifica se o contexto é válido antes de criar o adapter
                    context?.let {
                        val adapter = ArrayAdapter(
                            it,
                            android.R.layout.simple_spinner_item,
                            nomesJogadores
                        )
                        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        binding.spinnerJogadores.adapter = adapter
                    }
                } else {
                    Toast.makeText(requireContext(), "Erro: ${estadoSala.erro}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("MedicoFragment", "Erro ao carregar jogadores: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro de conexão ao carregar jogadores.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun enviarEscolhaMedico(idAlvo: String) {
        lifecycleScope.launch {
            try {
                val request = AcaoRequest(
                    nome_jogador = nomeJogador,
                    acao_tipo = "curar",
                    alvo_nome = idAlvo
                )

                val response = ApiClient.service.enviarAcao(codigoSala, request)

                if (response.erro == null) {
                    Toast.makeText(requireContext(), response.mensagem ?: "Escolha registrada com sucesso!", Toast.LENGTH_SHORT).show()

                    binding.textTituloMedico.text = "Sua escolha foi enviada. Aguarde a noite terminar."
                    binding.spinnerJogadores.isEnabled = false
                    binding.btnEnviarEscolha.isEnabled = false

                    setFragmentResult("acao_completa", Bundle().apply {
                        putBoolean("sucesso", true)
                        putString("mensagem", response.mensagem)
                    })
                } else {
                    Toast.makeText(requireContext(), "Erro: ${response.erro}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("MedicoFragment", "Erro ao enviar escolha: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro de conexão ao enviar escolha.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}