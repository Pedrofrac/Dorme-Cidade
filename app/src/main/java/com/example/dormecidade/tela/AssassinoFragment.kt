// com/example/dormecidade/tela/AssassinoFragment.kt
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
import com.example.dormecidade.databinding.FragmentAssassinoBinding
import com.example.dormecidade.model.AcaoRequest
import com.example.dormecidade.model.Jogador
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AssassinoFragment : Fragment() {

    private var _binding: FragmentAssassinoBinding? = null
    private val binding get() = _binding!!

    private val args: AssassinoFragmentArgs by navArgs()
    private lateinit var codigoSala: String
    private lateinit var nomeJogador: String // O nome do jogador que é o assassino

    private var jogadoresVivos = listOf<Jogador>() // Lista de jogadores vivos (id, nome, etc.)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAssassinoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        codigoSala = args.codigoSala
        nomeJogador = args.nomeJogador

        carregarJogadoresDoServidor()

        binding.btnEnviarEscolhaAssassino.setOnClickListener {
            val pos = binding.spinnerJogadoresAssassino.selectedItemPosition
            if (pos in jogadoresVivos.indices) {
                val jogadorAlvo = jogadoresVivos[pos]
                enviarEscolhaAssassino(jogadorAlvo.id) // Envia o ID do jogador
            } else {
                Toast.makeText(requireContext(), "Selecione um jogador válido.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun carregarJogadoresDoServidor() {
        lifecycleScope.launch {
            try {
                // Obter estado da sala para pegar a lista de jogadores vivos
                val estadoSala = ApiClient.service.obterEstadoSala(codigoSala, nomeJogador)
                if (estadoSala.erro == null) {
                    jogadoresVivos = estadoSala.jogadores.filter { it.vivo && it.id != nomeJogador } // Não pode matar a si mesmo
                    val nomesJogadores = jogadoresVivos.map { it.nome }

                    val adapter = ArrayAdapter(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        nomesJogadores
                    )
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    binding.spinnerJogadoresAssassino.adapter = adapter
                } else {
                    Toast.makeText(requireContext(), estadoSala.erro, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("AssassinoFragment", "Erro ao carregar jogadores: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro de conexão ao carregar jogadores.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun enviarEscolhaAssassino(idAlvo: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // CORREÇÃO AQUI: Ajustar para o novo construtor de AcaoRequest
                val request = AcaoRequest(
                    nome_jogador = nomeJogador, // nomeJogador já é o ID/nome do jogador assassino
                    acao_tipo = "matar",
                    alvo_nome = idAlvo
                )
                // codigoSala é passado como @Path na ApiService.enviarAcao
                val response = ApiClient.service.enviarAcao(codigoSala, request)

                withContext(Dispatchers.Main) {
                    // O restante da lógica para tratar a resposta permanece o mesmo,
                    // mas agora você acessará os campos da resposta diretamente com snake_case,
                    // ex: response.mensagem, response.erro, response.papel_revelado (se aplicável)

                    if (response.erro == null) {
                        Toast.makeText(requireContext(), response.mensagem ?: "Ação de assassino registrada!", Toast.LENGTH_SHORT).show()
                        setFragmentResult("acao_completa", Bundle().apply {
                            putBoolean("sucesso", true)
                            putString("mensagem", response.mensagem ?: "Ação de assassino registrada!")
                        })
                        binding.spinnerJogadoresAssassino.isEnabled = false
                        binding.btnEnviarEscolhaAssassino.isEnabled = false
                        binding.textTituloAssassino.text = "Sua escolha foi enviada. Aguarde a noite terminar."
                    } else {
                        Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                        setFragmentResult("acao_completa", Bundle().apply {
                            putBoolean("sucesso", false)
                            putString("mensagem", response.erro)
                        })
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("AssassinoFragment", "Erro ao enviar escolha: ${e.message}", e)
                    Toast.makeText(requireContext(), "Erro de conexão ao enviar escolha.", Toast.LENGTH_SHORT).show()
                    setFragmentResult("acao_completa", Bundle().apply {
                        putBoolean("sucesso", false)
                        putString("mensagem", "Erro de conexão.")
                    })
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}