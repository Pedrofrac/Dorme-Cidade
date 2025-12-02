package com.example.dormecidade.tela

import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import com.example.dormecidade.databinding.FragmentSalaEsperaBinding
import com.example.dormecidade.model.EntrarSalaRequest
import kotlinx.coroutines.launch
import com.example.dormecidade.R // <--- ADICIONAR IMPORTAÇÃO DE R (ajuste o pacote se necessário)

class FragmentSalaEspera : Fragment() {

    private var _binding: FragmentSalaEsperaBinding? = null
    private val binding get() = _binding!!

    private val args: FragmentSalaEsperaArgs by navArgs()
    private lateinit var codigoSala: String
    private lateinit var nomeJogador: String
    private var souCriador: Boolean = false

    private val handler = Handler(Looper.getMainLooper())
    private val atualizarRunnable = object : Runnable {
        override fun run() {
            if (isAdded) {
                atualizarEstadoDaSala()
                handler.postDelayed(this, 3000)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSalaEsperaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        codigoSala = args.codigoSala
        nomeJogador = args.nomeJogador
        souCriador = args.souCriador

        binding.textCodigoSalaEspera.text = "Código da Sala: $codigoSala"
        binding.textNomeJogadorEspera.text = "Você: $nomeJogador"

        if (!souCriador) {
            entrarNaSala()
        } else {
            binding.textStatusConexao.text = "Conectado. Aguardando jogadores..."
            iniciarPolling()
        }
    }

    private fun entrarNaSala() {
        lifecycleScope.launch {
            try {
                // CORREÇÃO AQUI:
                // 1. Crie o objeto EntrarSalaRequest corretamente
                val requestBody = EntrarSalaRequest(nome_jogador = nomeJogador)

                // 2. Chame ApiClient.service.entrarSala com os dois argumentos esperados
                val response = ApiClient.service.entrarSala(
                    codigo_sala = codigoSala, // Argumento do @Path
                    request = requestBody     // Argumento do @Body
                )

                if (response.sucesso) {
                    binding.textStatusConexao.text = "Conectado. Aguardando o criador iniciar..."
                    // Adicione .show() se estiver faltando no seu Toast real
                    Toast.makeText(requireContext(), response.mensagem ?: "Conectado com sucesso!", Toast.LENGTH_SHORT).show()
                    iniciarPolling()
                } else {
                    binding.textStatusConexao.text = "Falha ao conectar."
                    Toast.makeText(requireContext(), response.mensagem ?: "Erro ao entrar na sala", Toast.LENGTH_LONG).show()
                    findNavController().popBackStack()
                }
            } catch (e: Exception) {
                Log.e("FragmentSalaEspera", "Erro de conexão ao entrar na sala: ${e.message}", e)
                binding.textStatusConexao.text = "Erro de conexão."
                Toast.makeText(requireContext(), "Erro de conexão ao entrar na sala.", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }
    }
    private fun atualizarEstadoDaSala() {
        lifecycleScope.launch {
            try {
                val estadoSala = ApiClient.service.obterEstadoSala(codigoSala, nomeJogador)
                if (estadoSala.erro == null) {
                    binding.textJogadoresCount.text = "Jogadores na sala: ${estadoSala.jogadores.size}"
                    val listaJogadores = estadoSala.jogadores.joinToString("\n") { it.nome }
                    binding.textJogadoresLista.text = listaJogadores

                    if (estadoSala.estado == "jogando" && estadoSala.fase_do_jogo == "noite") {
                        pararPolling()
                        Log.d("FragmentSalaEspera", "Jogo iniciado. Navegando para o controlador de noite/dia.")

                        // --- INÍCIO DA LÓGICA PARA OBTER O PAPEL ---
                        var papelDoJogadorAtual: String? = null
                        val jogadorInfo = estadoSala.jogadores.find { it.nome == nomeJogador }
                        papelDoJogadorAtual = jogadorInfo?.papel

                        if (papelDoJogadorAtual == null) {
                            Log.w("FragmentSalaEspera", "Não foi possível determinar o papel de $nomeJogador. Navegando com papel null.")
                            // Decida se é um erro crítico ou se o controlador pode lidar com papel null
                        }
                        // --- FIM DA LÓGICA PARA OBTER O PAPEL ---

                        val action = FragmentSalaEsperaDirections.acaoSalaEsperaParaControladorNoiteDia(
                            codigoSala = codigoSala,
                            nomeJogador = nomeJogador,
                            papelJogador = papelDoJogadorAtual // CORRIGIDO
                        )
                        findNavController().navigate(action)
                    } else if (estadoSala.estado == "encerrado") {
                        pararPolling()
                        Toast.makeText(requireContext(), estadoSala.mensagem_narrador, Toast.LENGTH_LONG).show()
                        // Certifique-se que R.id.telaInicialFragment existe no seu nav_graph.xml
                        findNavController().popBackStack(R.id.telaInicialFragment, false) // CORRIGIDO (se R for importado)
                    }

                } else {
                    Log.e("FragmentSalaEspera", "Erro no polling: ${estadoSala.erro}")
                    if (estadoSala.erro == "Sala não encontrada") {
                        pararPolling()
                        Toast.makeText(requireContext(), "A sala foi fechada pelo criador.", Toast.LENGTH_LONG).show()
                        // Certifique-se que R.id.telaInicialFragment existe no seu nav_graph.xml
                        findNavController().popBackStack(R.id.telaInicialFragment, false) // CORRIGIDO (se R for importado)
                    }
                }
            } catch (e: Exception) {
                Log.e("FragmentSalaEspera", "Exceção ao atualizar estado da sala: ${e.message}", e)
                // Considere se você quer parar o polling ou notificar o usuário aqui também
            }
        }
    }

    private fun iniciarPolling() {
        handler.post(atualizarRunnable)
        Log.d("FragmentSalaEspera", "Polling de estado da sala iniciado.")
    }

    private fun pararPolling() {
        handler.removeCallbacks(atualizarRunnable)
        Log.d("FragmentSalaEspera", "Polling de estado da sala parado.")
    }

    override fun onPause() {
        super.onPause()
        pararPolling()
    }

    override fun onResume() {
        super.onResume()
        if (isAdded && codigoSala.isNotBlank()) {
            Log.d("FragmentSalaEspera", "onResume: Reiniciando polling para sala $codigoSala.")
            iniciarPolling()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        pararPolling()
        _binding = null
    }
}