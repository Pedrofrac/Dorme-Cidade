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
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.R
import com.example.dormecidade.data.ApiClient
import com.example.dormecidade.databinding.FragmentControladorNoiteDiaBinding
import com.example.dormecidade.model.AvancarFaseRequest // Importe o novo modelo
import com.example.dormecidade.ui.fragmentos.MedicoFragment

// Adicione os imports que faltam para os outros fragmentos
import com.example.dormecidade.tela.AssassinoFragment
import com.example.dormecidade.tela.VidenteFragment
import com.example.dormecidade.tela.VitimaFragment
import com.example.dormecidade.tela.TelaDiaFragment
import com.example.dormecidade.tela.VotacaoFragment
import com.example.dormecidade.tela.ResultadosRodadaFragment

import kotlinx.coroutines.launch

class FragmentControladorNoiteDia : Fragment() {

    private var _binding: FragmentControladorNoiteDiaBinding? = null
    private val binding get() = _binding!!

    private val args: FragmentControladorNoiteDiaArgs by navArgs()
    private lateinit var codigoSala: String
    private lateinit var nomeJogador: String

    private var papelJogadorAtual: String? = null
    private var estadoAtualSala: String? = null
    private var faseAtual: String? = null
    private var rodadaAtual: Int = 0
    private var tempoRestanteAtual: Int = -1
    private var isCriador: Boolean = false

    private val handler = Handler(Looper.getMainLooper())
    private var pollingRunnable: Runnable? = null
    private var avancoPorTempoSolicitado = false
    private var ultimaFaseProcessada: String? = null
    private var ultimoPapelProcessado: String? = null


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentControladorNoiteDiaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        codigoSala = args.codigoSala
        nomeJogador = args.nomeJogador

        Log.d("Controlador", "onViewCreated: Sala $codigoSala, Jogador $nomeJogador")

        verificarCriadorDaSala()

        setFragmentResultListener("acao_completa") { _, bundle ->
            val acaoBemSucedida = bundle.getBoolean("sucesso", false)
            val mensagem = bundle.getString("mensagem", "Ação registrada.")
            Toast.makeText(
                requireContext(),
                if (acaoBemSucedida) mensagem else "Falha na ação: $mensagem",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.btnAvancarFase.setOnClickListener {
            avancarFaseManualmente()
        }
    }

    private fun verificarCriadorDaSala() {
        lifecycleScope.launch {
            try {
                val estadoSala = ApiClient.service.obterEstadoSala(codigoSala, nomeJogador)
                if (estadoSala.erro == null && estadoSala.criador != null) {
                    isCriador = (estadoSala.criador == nomeJogador)
                    // A visibilidade do botão agora é tratada em atualizarEstadoDaSala()
                } else if (estadoSala.erro != null) {
                    Log.e("Controlador", "Erro ao verificar criador (API): ${estadoSala.erro}")
                }
            } catch (e: Exception) {
                Log.e("Controlador", "Erro ao verificar criador da sala (Exceção): ${e.message}")
            }
        }
    }

    private fun iniciarPollingEstadoSala() {
        if (pollingRunnable != null) {
            Log.d("Controlador", "Polling já está em execução.")
            return
        }
        pollingRunnable = object : Runnable {
            override fun run() {
                if (isAdded && findNavController().currentDestination?.id == R.id.fragmentControladorNoiteDia) {
                    atualizarEstadoDaSala()
                    handler.postDelayed(this, 1500)
                } else {
                    Log.d("Controlador", "Polling parado: Fragmento não adicionado ou não é o destino atual.")
                    pararPollingEstadoSala()
                }
            }
        }
        handler.post(pollingRunnable!!)
        Log.d("Controlador", "Polling de estado da sala INICIADO.")
    }

    private fun pararPollingEstadoSala() {
        pollingRunnable?.let {
            handler.removeCallbacks(it)
            Log.d("Controlador", "Polling de estado da sala PARADO.")
        }
        pollingRunnable = null
    }

    private fun atualizarEstadoDaSala() {
        lifecycleScope.launch {
            try {
                if (!isAdded) return@launch
                val response = ApiClient.service.obterEstadoSala(codigoSala, nomeJogador)
                if (!isAdded) return@launch

                if (response.erro == null) {
                    val salaEstado = response
                    val jogadorAtual = salaEstado.jogadores.find { it.id == nomeJogador }
                    Log.d("Controlador", "Estado recebido: Fase=${salaEstado.fase_do_jogo}, Papel=${salaEstado.papel_jogador}, Rodada=${salaEstado.rodada}, Vivo=${jogadorAtual?.vivo}")

                    // --- CORREÇÃO 1: Lógica para mostrar/esconder o botão do criador ---
                    // O botão só aparece se o jogador for o criador E estiver vivo.
                    val criadorEstaVivo = jogadorAtual?.vivo ?: false
                    if (isCriador && criadorEstaVivo) {
                        binding.btnAvancarFase.visibility = View.VISIBLE
                    } else {
                        binding.btnAvancarFase.visibility = View.GONE
                    }
                    // --- FIM DA CORREÇÃO 1 ---

                    // Lógica para navegar para a tela de morte
                    if (jogadorAtual != null && !jogadorAtual.vivo) {
                        if (findNavController().currentDestination?.id == R.id.fragmentControladorNoiteDia) {
                            Log.d("Controlador", "Jogador $nomeJogador está morto. Navegando para TelaMorteFragment.")
                            pararPollingEstadoSala()

                            // --- CORREÇÃO 2: Passar argumentos para a tela de morte ---
                            val action = FragmentControladorNoiteDiaDirections.acaoControladorParaTelaMorte(
                                codigoSala,
                                nomeJogador,
                                isCriador // Passa a informação se o jogador morto era o criador
                            )
                            findNavController().navigate(action)
                            // --- FIM DA CORREÇÃO 2 ---
                        }
                        return@launch
                    }

                    if (salaEstado.fase_do_jogo != this@FragmentControladorNoiteDia.faseAtual) {
                        avancoPorTempoSolicitado = false
                        Log.d("Controlador", "Nova fase detectada (${salaEstado.fase_do_jogo}), resetando avancoPorTempoSolicitado.")
                    }

                    this@FragmentControladorNoiteDia.papelJogadorAtual = salaEstado.papel_jogador
                    this@FragmentControladorNoiteDia.estadoAtualSala = salaEstado.estado
                    this@FragmentControladorNoiteDia.faseAtual = salaEstado.fase_do_jogo
                    this@FragmentControladorNoiteDia.rodadaAtual = salaEstado.rodada ?: 0
                    this@FragmentControladorNoiteDia.tempoRestanteAtual = salaEstado.tempo_restante ?: -1

                    binding.textTituloFase.text = "${salaEstado.fase_do_jogo?.replace("_", " ")?.capitalizeWords() ?: "Aguardando"} - Rodada ${salaEstado.rodada ?: 0}"
                    binding.textContadorTempo.text = if (salaEstado.tempo_restante != null && salaEstado.tempo_restante >= 0) {
                        "Tempo: ${formatarTempo(salaEstado.tempo_restante)}"
                    } else {
                        ""
                    }

                    if (salaEstado.tempo_restante == 0 && salaEstado.estado == "jogando" && !avancoPorTempoSolicitado) {
                        Log.d("Controlador", "Tempo esgotado para a fase ${salaEstado.fase_do_jogo}. Solicitando avanço...")
                        avancoPorTempoSolicitado = true
                        avancarFaseManualmente()
                        return@launch
                    }

                    if (salaEstado.fase_do_jogo == ultimaFaseProcessada && salaEstado.papel_jogador == ultimoPapelProcessado && salaEstado.fase_do_jogo != "fim_de_jogo") {
                        return@launch
                    }

                    when (salaEstado.fase_do_jogo) {
                        "noite" -> {
                            when (salaEstado.papel_jogador) {
                                "assassino" -> carregarFragmentoInterno(AssassinoFragment::class.java, Bundle().apply {
                                    putString("codigoSala", codigoSala)
                                    putString("nomeJogador", nomeJogador)
                                })
                                "medico" -> carregarFragmentoInterno(MedicoFragment::class.java, Bundle().apply {
                                    putString("codigoSala", codigoSala)
                                    putString("nomeJogador", nomeJogador)
                                })
                                "vidente" -> carregarFragmentoInterno(VidenteFragment::class.java, Bundle().apply {
                                    putString("codigoSala", codigoSala)
                                    putString("nomeJogador", nomeJogador)
                                })
                                "vitima" -> carregarFragmentoInterno(VitimaFragment::class.java, Bundle().apply {
                                    putString("codigoSala", codigoSala)
                                    putString("nomeJogador", nomeJogador)
                                    putString("mensagem", salaEstado.mensagem_narrador ?: "É noite. Você é uma vítima. Aguarde.")
                                })
                                else -> {
                                    limparFragmentoInterno()
                                }
                            }
                        }
                        "dia" -> {
                            carregarFragmentoInterno(TelaDiaFragment::class.java, Bundle().apply {
                                putString("codigoSala", codigoSala)
                                putString("nomeJogador", nomeJogador)
                                putString("mensagemNarrador", salaEstado.mensagem_narrador)
                                putStringArray("ultimosMortos", salaEstado.ultimos_mortos?.toTypedArray())
                            })
                        }
                        "votacao" -> {
                            carregarFragmentoInterno(VotacaoFragment::class.java, Bundle().apply {
                                putString("codigoSala", codigoSala)
                                putString("nomeJogador", nomeJogador)
                            })
                        }
                        "resultados" -> {
                            carregarFragmentoInterno(ResultadosRodadaFragment::class.java, Bundle().apply {
                                putString("codigoSala", codigoSala)
                                putString("nomeJogador", nomeJogador)
                            })
                        }
                        "fim_de_jogo" -> {
                            if (findNavController().currentDestination?.id == R.id.fragmentControladorNoiteDia) {
                                pararPollingEstadoSala()
                                findNavController().navigate(
                                    FragmentControladorNoiteDiaDirections.acaoControladorParaResultadoFinal(
                                        codigoSala,
                                        salaEstado.mensagem_narrador ?: "O jogo terminou!"
                                    )
                                )
                                return@launch
                            }
                        }
                        else -> {
                            limparFragmentoInterno()
                        }
                    }
                    ultimaFaseProcessada = salaEstado.fase_do_jogo
                    ultimoPapelProcessado = salaEstado.papel_jogador

                } else {
                    if (isAdded) {
                        Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                        if (response.erro == "Sala não encontrada" || response.erro == "Jogador não está na sala") {
                            pararPollingEstadoSala()
                            findNavController().popBackStack(R.id.telaInicialFragment, false)
                        }
                    }
                }
            } catch (e: Exception) {
                if (isAdded) {
                    Log.e("Controlador", "Exceção ao obter estado da sala: ${e.message}")
                }
            }
        }
    }

    private fun carregarFragmentoInterno(fragmentClass: Class<out Fragment>, bundle: Bundle) {
        if (!isAdded) return
        binding.fragmentContainer.visibility = View.VISIBLE
        val containerId = R.id.fragment_container
        val currentFragment = childFragmentManager.findFragmentById(containerId)
        val newStateIdentifier = "${fragmentClass.name}:${this.faseAtual}"

        if (currentFragment == null || currentFragment.tag != newStateIdentifier) {
            try {
                val newFragment = fragmentClass.getDeclaredConstructor().newInstance().apply {
                    arguments = bundle
                }
                childFragmentManager.beginTransaction()
                    .replace(containerId, newFragment, newStateIdentifier)
                    .commitAllowingStateLoss()
            } catch (e: Exception) {
                Log.e("Controlador", "Erro ao instanciar ou carregar fragmento interno ${fragmentClass.simpleName}: ${e.message}", e)
            }
        }
    }

    private fun bundleToString(bundle: Bundle?): String {
        if (bundle == null) return "null"
        // Suprimir o aviso de depreciação, pois esta função é apenas para logs
        @Suppress("DEPRECATION")
        return bundle.keySet().joinToString(", ") { key -> "$key=${bundle.get(key)}" }
    }

    private fun limparFragmentoInterno() {
        if (!isAdded) return
        childFragmentManager.findFragmentById(R.id.fragment_container)?.let {
            childFragmentManager.beginTransaction().remove(it).commitAllowingStateLoss()
        }
        binding.fragmentContainer.visibility = View.GONE
    }

    private fun avancarFaseManualmente() {
        val faseNoMomentoDoClique = this.faseAtual

        if (faseNoMomentoDoClique.isNullOrEmpty() || faseNoMomentoDoClique == "fim_de_jogo") {
            return
        }

        if (!isCriador) {
            Toast.makeText(requireContext(), "Apenas o criador da sala pode avançar a fase.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                // --- CORREÇÃO 3: Enviar o nome do jogador na requisição ---
                val request = AvancarFaseRequest(
                    fase_atual = faseNoMomentoDoClique,
                    nome_jogador_solicitante = nomeJogador
                )
                // --- FIM DA CORREÇÃO 3 ---

                val response = ApiClient.service.avancarFase(codigoSala, request)

                if (response.erro == null) {
                    Toast.makeText(requireContext(), response.mensagem ?: "Fase avançada.", Toast.LENGTH_SHORT).show()
                    atualizarEstadoDaSala()
                } else {
                    Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("Controlador", "Erro ao avançar fase: ${e.message}")
                Toast.makeText(requireContext(), "Erro de conexão ao avançar fase.", Toast.LENGTH_SHORT).show()
            }
            avancoPorTempoSolicitado = false
        }
    }

    private fun formatarTempo(segundosInput: Int): String {
        val segundos = if (segundosInput < 0) 0 else segundosInput
        val minutos = segundos / 60
        val segundosRestantes = segundos % 60
        return String.format("%02d:%02d", minutos, segundosRestantes)
    }

    override fun onResume() {
        super.onResume()
        if (isAdded && faseAtual != "fim_de_jogo") {
            iniciarPollingEstadoSala()
        }
    }

    override fun onPause() {
        super.onPause()
        pararPollingEstadoSala()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        pararPollingEstadoSala()
        _binding = null
        ultimaFaseProcessada = null
        ultimoPapelProcessado = null
        faseAtual = null
    }

    private fun String.capitalizeWords(): String = split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
    }
}