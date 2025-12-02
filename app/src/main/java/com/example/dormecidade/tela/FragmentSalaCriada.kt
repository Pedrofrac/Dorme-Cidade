package com.example.dormecidade.tela

import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.R
import com.example.dormecidade.data.ApiClient
import com.example.dormecidade.databinding.FragmentSalaCriadaBinding
import com.example.dormecidade.model.CriarSalaRequest
import com.example.dormecidade.model.SairSalaRequest
import com.example.dormecidade.model.SortearPapeisRequest
import kotlinx.coroutines.launch

// --- INÍCIO DA CORREÇÃO: Classe para representar as opções de tempo ---
// Esta classe ajuda a associar o texto que o usuário vê (ex: "1:30 min") com o valor real em segundos (90).
data class TempoOpcao(val texto: String, val segundos: Int)

class FragmentSalaCriada : Fragment() {

    private var _binding: FragmentSalaCriadaBinding? = null
    private val binding get() = _binding!!

    private val args: FragmentSalaCriadaArgs by navArgs()
    private lateinit var nomeJogador: String
    private var codigoSalaAtual: String? = null
    private var souCriadorDaSala: Boolean = false
    private var estadoDaSala: String? = null // Para rastrear o estado da sala

    // --- INÍCIO DA CORREÇÃO: Lista com as novas opções de tempo ---
    private val opcoesDeTempo = listOf(
        TempoOpcao("15 seg", 15),
        TempoOpcao("30 seg", 30),
        TempoOpcao("1:00 min", 60),
        TempoOpcao("1:30 min", 90),
        TempoOpcao("2:00 min", 120),
        TempoOpcao("3:00 min", 180),
        TempoOpcao("5:00 min", 300),
        TempoOpcao("20:00 min", 1200)
    )
    // --- FIM DA CORREÇÃO ---

    private val handler = Handler(Looper.getMainLooper())
    private val atualizarJogadoresRunnable = object : Runnable {
        override fun run() {
            if (isAdded && codigoSalaAtual != null) {
                atualizarEstadoDaSala()
                handler.postDelayed(this, 3000) // Polling a cada 3 segundos
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSalaCriadaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        nomeJogador = args.nomeJogador
        souCriadorDaSala = args.souCriador
        codigoSalaAtual = args.codigoSala?.takeIf { it.isNotBlank() }

        setupSpinners()
        setupListeners()

        // --- INÍCIO DA CORREÇÃO: Controla a visibilidade dos painéis de configuração ---
        // OBS: Garanta que seu XML tenha os CardViews com os IDs 'cardConfigPapeis' e 'cardConfigTempos'
        val visibilidadeConfiguracao = if (souCriadorDaSala) View.VISIBLE else View.GONE
        binding.cardConfigPapeis.visibility = visibilidadeConfiguracao
        binding.cardConfigTempos.visibility = visibilidadeConfiguracao
        // --- FIM DA CORREÇÃO ---

        if (souCriadorDaSala && codigoSalaAtual.isNullOrBlank()) {
            criarNovaSala()
        } else if (codigoSalaAtual != null) {
            binding.textCodigoSala.text = "Código da Sala: ${codigoSalaAtual}"
            iniciarPolling()
        }
    }

    private fun setupSpinners() {
        // Configuração dos Spinners de Papéis
        val numerosPapeis = (0..5).map { it.toString() }
        val adapterPapeis = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, numerosPapeis)
        adapterPapeis.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        binding.spinnerAssassinos.adapter = adapterPapeis
        binding.spinnerMedicos.adapter = adapterPapeis
        binding.spinnerVidente.adapter = adapterPapeis

        binding.spinnerAssassinos.setSelection(1)
        binding.spinnerMedicos.setSelection(1)
        binding.spinnerVidente.setSelection(1)

        // --- INÍCIO DA CORREÇÃO: Configura os spinners de tempo ---
        val textosDosTempos = opcoesDeTempo.map { it.texto }
        val adapterTempos = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, textosDosTempos)
        adapterTempos.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        binding.spinnerTempoNoite.adapter = adapterTempos
        binding.spinnerTempoDia.adapter = adapterTempos
        binding.spinnerTempoVotacao.adapter = adapterTempos
        binding.spinnerTempoResultados.adapter = adapterTempos

        // Define seleções padrão
        binding.spinnerTempoNoite.setSelection(1)      // 30 seg
        binding.spinnerTempoDia.setSelection(2)        // 1:00 min
        binding.spinnerTempoVotacao.setSelection(1)    // 30 seg
        binding.spinnerTempoResultados.setSelection(0) // 15 seg
        // --- FIM DA CORREÇÃO ---
    }

    private fun setupListeners() {
        binding.botaoPronto.setOnClickListener {
            if (souCriadorDaSala) {
                sortearPapeis()
            } else {
                Toast.makeText(requireContext(), "Aguardando o criador iniciar o jogo.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.botaoFecharSala.setOnClickListener {
            val titulo = if (souCriadorDaSala) "Fechar Sala" else "Sair da Sala"
            val mensagem = if (souCriadorDaSala) "Tem certeza que deseja fechar esta sala? Todos serão desconectados." else "Tem certeza que deseja sair da sala?"

            // Reutilizei a sua função confirmarFecharSala e a adaptei
            AlertDialog.Builder(requireContext())
                .setTitle(titulo)
                .setMessage(mensagem)
                .setPositiveButton("Sim") { dialog, _ ->
                    sairOuFecharSala() // Nome mais genérico para a função
                    dialog.dismiss()
                }
                .setNegativeButton("Não", null)
                .show()
        }
    }

    private fun atualizarEstadoDaSala() {
        codigoSalaAtual?.let { codigo ->
            lifecycleScope.launch {
                try {
                    val estadoSala = ApiClient.service.obterEstadoSala(codigo, nomeJogador)
                    if (estadoSala.erro == null) {
                        estadoDaSala = estadoSala.estado

                        binding.textJogadoresConectados.text = "Jogadores conectados: ${estadoSala.jogadores.size}"
                        val listaJogadores = estadoSala.jogadores.joinToString("\n") {
                            "${it.nome} ${if (it.pronto) "(Pronto)" else ""}"
                        }
                        binding.textJogadoresLista.text = listaJogadores

                        // --- INÍCIO DA CORREÇÃO: Lógica para obter e passar o papel do jogador ---
                        // Esta parte corrige o erro de navegação 'No value passed for parameter papelJogador'
                        if (estadoSala.estado == "jogando") {
                            pararPolling()
                            Log.d("FragmentSalaCriada", "Sala ${codigoSalaAtual} está jogando. Navegando para o controlador.")

                            val jogadorAtual = estadoSala.jogadores.find { it.nome == nomeJogador }
                            val papelDoJogadorAtual = jogadorAtual?.papel

                            if (papelDoJogadorAtual == null) {
                                Log.w("FragmentSalaCriada", "Papel do jogador $nomeJogador ainda é nulo. Aguardando próximo polling.")
                                // Não navega se o papel ainda não foi recebido, para evitar erros.
                                // O polling vai tentar novamente. Se o problema persistir, é um erro no servidor.
                                return@launch
                            }

                            val action = FragmentSalaCriadaDirections.acaoSalaCriadaParaControladorNoiteDia(
                                codigoSala = codigo,
                                nomeJogador = nomeJogador,
                                papelJogador = papelDoJogadorAtual // Passando o papel obrigatório
                            )
                            findNavController().navigate(action)
                        }
                        // --- FIM DA CORREÇÃO ---

                    } else {
                        Toast.makeText(requireContext(), estadoSala.erro, Toast.LENGTH_SHORT).show()
                        if (estadoSala.erro == "Sala não encontrada") {
                            pararPolling()
                            findNavController().popBackStack(R.id.telaInicialFragment, false)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("FragmentSalaCriada", "Erro ao atualizar estado da sala: ${e.message}", e)
                }
            }
        }
    }

    private fun sortearPapeis() {
        codigoSalaAtual?.let { codigo ->
            val numAssassinos = binding.spinnerAssassinos.selectedItem.toString().toInt()
            val numMedicos = binding.spinnerMedicos.selectedItem.toString().toInt()
            val numVidentes = binding.spinnerVidente.selectedItem.toString().toInt()

            // --- INÍCIO DA CORREÇÃO: Coleta os valores em segundos das opções de tempo ---
            val tempoNoite = opcoesDeTempo[binding.spinnerTempoNoite.selectedItemPosition].segundos
            val tempoDia = opcoesDeTempo[binding.spinnerTempoDia.selectedItemPosition].segundos
            val tempoVotacao = opcoesDeTempo[binding.spinnerTempoVotacao.selectedItemPosition].segundos
            val tempoResultados = opcoesDeTempo[binding.spinnerTempoResultados.selectedItemPosition].segundos
            // --- FIM DA CORREÇÃO ---

            val totalJogadores = binding.textJogadoresLista.text.lines().count { it.isNotBlank() }
            val totalPapeisEspeciais = numAssassinos + numMedicos + numVidentes

            if (totalJogadores < 4) {
                Toast.makeText(requireContext(), "São necessários no mínimo 4 jogadores para iniciar o jogo.", Toast.LENGTH_LONG).show()
                return
            }
            if (totalPapeisEspeciais >= totalJogadores) {
                Toast.makeText(requireContext(), "A soma dos papéis especiais deve ser menor que o total de jogadores.", Toast.LENGTH_LONG).show()
                return
            }

            lifecycleScope.launch {
                try {
                    // --- INÍCIO DA CORREÇÃO: Chamada correta do construtor com parâmetros nomeados ---
                    // OBS: Garanta que sua data class SortearPapeisRequest no arquivo models.kt foi atualizada.
                    val request = SortearPapeisRequest(
                        nome_jogador = nomeJogador,
                        num_assassinos = numAssassinos,
                        num_medicos = numMedicos,
                        num_videntes = numVidentes,
                        tempo_noite = tempoNoite,
                        tempo_dia = tempoDia,
                        tempo_votacao = tempoVotacao,
                        tempo_resultados = tempoResultados
                    )
                    // --- FIM DA CORREÇÃO ---

                    val response = ApiClient.service.sortearPapeis(codigo, request)
                    if (response.erro == null) {
                        Toast.makeText(requireContext(), response.mensagem, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Log.e("FragmentSalaCriada", "Erro ao sortear papéis: ${e.message}", e)
                    Toast.makeText(requireContext(), "Erro de conexão ao sortear papéis.", Toast.LENGTH_SHORT).show()
                }
            }
        } ?: Toast.makeText(requireContext(), "Código da sala não disponível.", Toast.LENGTH_SHORT).show()
    }

    // Funções abaixo mantidas como no seu arquivo original, sem alterações na lógica interna
    private fun criarNovaSala() {
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.criarSala(CriarSalaRequest(nomeJogador))
                if (response.codigo_sala != null) {
                    codigoSalaAtual = response.codigo_sala
                    binding.textCodigoSala.text = "Código da Sala: ${codigoSalaAtual}"
                    Toast.makeText(requireContext(), response.mensagem, Toast.LENGTH_SHORT).show()
                    iniciarPolling()
                } else {
                    Toast.makeText(requireContext(), response.erro ?: "Erro ao criar sala", Toast.LENGTH_LONG).show()
                    findNavController().popBackStack()
                }
            } catch (e: Exception) {
                Log.e("FragmentSalaCriada", "Erro ao criar sala: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro de conexão ao criar sala.", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }
    }

    private fun sairOuFecharSala() {
        codigoSalaAtual?.let { codigoDaSala ->
            lifecycleScope.launch {
                try {
                    val request = SairSalaRequest(nome_jogador = nomeJogador)
                    val response = ApiClient.service.sairDaSala(codigoDaSala, request)
                    if (response.erro == null) {
                        Toast.makeText(requireContext(), response.mensagem ?: "Você saiu da sala.", Toast.LENGTH_SHORT).show()
                        pararPolling()
                        findNavController().popBackStack(R.id.telaInicialFragment, false)
                    } else {
                        Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Log.e("FragmentSalaCriada", "Erro ao fechar/sair da sala: ${e.message}", e)
                    Toast.makeText(requireContext(), "Erro de conexão ao tentar fechar a sala.", Toast.LENGTH_SHORT).show()
                }
            }
        } ?: run {
            Toast.makeText(requireContext(), "Código da sala não disponível.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun iniciarPolling() {
        Log.d("FragmentSalaCriada", "Iniciando polling para sala: $codigoSalaAtual")
        handler.post(atualizarJogadoresRunnable)
    }

    private fun pararPolling() {
        Log.d("FragmentSalaCriada", "Parando polling para sala: $codigoSalaAtual")
        handler.removeCallbacks(atualizarJogadoresRunnable)
    }

    override fun onResume() {
        super.onResume()
        if (!codigoSalaAtual.isNullOrBlank() && (estadoDaSala == "esperando" || estadoDaSala == "aguardando_sorteio") && isAdded) {
            Log.d("FragmentSalaCriada", "onResume: Reiniciando polling.")
            iniciarPolling()
        }
    }

    override fun onPause() {
        super.onPause()
        Log.d("FragmentSalaCriada", "onPause: Parando polling.")
        pararPolling()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Log.d("FragmentSalaCriada", "onDestroyView: Parando polling e limpando binding.")
        pararPolling()
        _binding = null
    }
}