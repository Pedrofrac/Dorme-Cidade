package com.example.dormecidade.tela

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.R
import com.example.dormecidade.data.ApiClient
import com.example.dormecidade.databinding.FragmentTelaMorteBinding
import com.example.dormecidade.model.AvancarFaseRequest
import kotlinx.coroutines.launch

class TelaMorteFragment : Fragment() {

    private var _binding: FragmentTelaMorteBinding? = null
    private val binding get() = _binding!!

    private val args: TelaMorteFragmentArgs by navArgs()

    private val handler = Handler(Looper.getMainLooper())
    private var pollingAdminRunnable: Runnable? = null
    private var faseAtualAdmin: String? = null
    // --- INÍCIO DA CORREÇÃO ---
    private var avancoPorTempoSolicitado = false
    // --- FIM DA CORREÇÃO ---

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTelaMorteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (args.isCriador) {
            binding.btnAvancarFaseMorte.visibility = View.VISIBLE
            binding.textAguarde.text = "Você morreu, mas como criador, ainda pode avançar as fases do jogo."
            iniciarPollingAdmin()
        }

        binding.btnAvancarFaseMorte.setOnClickListener {
            avancarFaseComoAdmin()
        }

        binding.btnSairDoJogo.setOnClickListener {
            // A navegação correta para a tela inicial
            findNavController().navigate(R.id.acaoTelaMorteParaTelaInicial)
        }

        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                Toast.makeText(requireContext(), "Você não pode voltar para o jogo.", Toast.LENGTH_SHORT).show()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
    }

    private fun iniciarPollingAdmin() {
        pollingAdminRunnable = object : Runnable {
            override fun run() {
                if (!isAdded) return

                lifecycleScope.launch {
                    try {
                        val estado = ApiClient.service.obterEstadoSala(args.codigoSala, args.nomeJogador)
                        if (estado.erro == null) {

                            // --- INÍCIO DA CORREÇÃO ---
                            // Reseta o controle de avanço se a fase mudou
                            if (estado.fase_do_jogo != faseAtualAdmin) {
                                avancoPorTempoSolicitado = false
                            }
                            faseAtualAdmin = estado.fase_do_jogo
                            // --- FIM DA CORREÇÃO ---

                            if (estado.estado == "encerrado" || estado.fase_do_jogo == "fim_de_jogo") {
                                pararPollingAdmin()
                                if(isAdded) {
                                    val action = TelaMorteFragmentDirections.acaoTelaMorteParaResultadoFinal(
                                        args.codigoSala,
                                        estado.mensagem_narrador ?: "O jogo terminou!"
                                    )
                                    findNavController().navigate(action)
                                }
                                return@launch // Encerra a execução do launch
                            }

                            // --- INÍCIO DA CORREÇÃO ---
                            // Verifica se o tempo acabou e se o avanço automático já não foi solicitado
                            if (estado.tempo_restante != null && estado.tempo_restante <= 0 && estado.estado == "jogando" && !avancoPorTempoSolicitado) {
                                Log.d("TelaMorteFragment", "Tempo esgotado detectado pelo admin morto. Avançando fase.")
                                avancoPorTempoSolicitado = true // Marca que a solicitação foi feita
                                avancarFaseComoAdmin() // Chama a função para avançar
                            }
                            // --- FIM DA CORREÇÃO ---

                        } else {
                            pararPollingAdmin()
                            if (isAdded) {
                                Toast.makeText(requireContext(), "A sala não foi mais encontrada.", Toast.LENGTH_LONG).show()
                                findNavController().navigate(R.id.acaoTelaMorteParaTelaInicial)
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("TelaMorteFragment", "Erro no polling de admin: ${e.message}")
                    }
                }
                handler.postDelayed(this, 3000)
            }
        }
        handler.post(pollingAdminRunnable!!)
    }

    private fun avancarFaseComoAdmin() {
        val faseAtualParaAvancar = faseAtualAdmin
        if (faseAtualParaAvancar == null || faseAtualParaAvancar == "fim_de_jogo") {
            Toast.makeText(requireContext(), "Aguardando estado da sala ou o jogo já acabou.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val request = AvancarFaseRequest(
                    fase_atual = faseAtualParaAvancar,
                    nome_jogador_solicitante = args.nomeJogador
                )
                val response = ApiClient.service.avancarFase(args.codigoSala, request)
                if (response.erro == null) {
                    Toast.makeText(requireContext(), response.mensagem ?: "Fase avançada.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                    // Se a fase já avançou, reseta o controle para a próxima
                    if (response.erro.contains("A fase já foi avançada")) {
                        avancoPorTempoSolicitado = false
                    }
                }
            } catch (e: Exception) {
                Log.e("TelaMorteFragment", "Admin morto falhou ao avançar fase: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro de conexão.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun pararPollingAdmin() {
        pollingAdminRunnable?.let { handler.removeCallbacks(it) }
        pollingAdminRunnable = null
    }

    override fun onDestroyView() {
        super.onDestroyView()
        pararPollingAdmin()
        _binding = null
    }
}