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
import com.example.dormecidade.databinding.FragmentVidenteBinding
import com.example.dormecidade.data.ApiClient
import kotlinx.coroutines.launch
import com.example.dormecidade.model.* // Importa todos os modelos

class VidenteFragment : Fragment() {

    private var _binding: FragmentVidenteBinding? = null
    private val binding get() = _binding!!

    private val args: VidenteFragmentArgs by navArgs()
    private lateinit var codigoSala: String
    private lateinit var nomeJogador: String // O nome do jogador que é o vidente

    private var jogadoresVivos = listOf<Jogador>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVidenteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        codigoSala = args.codigoSala
        nomeJogador = args.nomeJogador

        carregarJogadores()

        binding.btnInvestigar.setOnClickListener {
            val posicao = binding.spinnerJogadores.selectedItemPosition
            if (posicao in jogadoresVivos.indices) {
                val jogadorEscolhido = jogadoresVivos[posicao]
                enviarAcaoVidente(jogadorEscolhido.id) // Envia o ID
            } else {
                Toast.makeText(requireContext(), "Selecione um jogador válido", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun carregarJogadores() {
        lifecycleScope.launch {
            try {
                val estadoSala = ApiClient.service.obterEstadoSala(codigoSala, nomeJogador)
                if (estadoSala.erro == null) {
                    // Filtra apenas jogadores vivos (o vidente não pode investigar a si mesmo)
                    jogadoresVivos = estadoSala.jogadores.filter { it.vivo && it.id != nomeJogador }
                    val nomes = jogadoresVivos.mapNotNull { it.nome }
                    val adapter = ArrayAdapter(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        nomes
                    )
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    binding.spinnerJogadores.adapter = adapter
                } else {
                    Toast.makeText(requireContext(), estadoSala.erro, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("VidenteFragment", "Erro ao carregar jogadores: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro ao carregar jogadores: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun enviarAcaoVidente(idAlvo: String) {
        lifecycleScope.launch {
            try {
                // CORREÇÃO AQUI:
                // O construtor de AcaoRequest não precisa mais do codigoSala.
                // Ele recebe: nome_jogador (quem faz a ação), acao_tipo, e alvo_nome (quem recebe a ação).
                val request = AcaoRequest(
                    nome_jogador = nomeJogador, // O vidente que está investigando
                    acao_tipo = "investigar",   // O tipo da ação
                    alvo_nome = idAlvo          // O ID do jogador que está sendo investigado
                )

                // A chamada para ApiClient.service.enviarAcao permanece a mesma,
                // pois ela espera 'codigoSala' como Path parameter e 'request' como Body.
                val response = ApiClient.service.enviarAcao(codigoSala, request)

                if (response.erro == null) {
                    val papelRevelado = response.papel_revelado ?: "Desconhecido"
                    Toast.makeText(
                        requireContext(),
                        "Você investigou: ${jogadoresVivos.find { it.id == idAlvo }?.nome ?: "Alvo"} - Papel: $papelRevelado", // Adicionado Elvis op para nome do jogador
                        Toast.LENGTH_LONG
                    ).show()
                    setFragmentResult("acao_completa", Bundle().apply {
                        putBoolean("sucesso", true)
                        putString("mensagem", response.mensagem ?: "Ação de vidente registrada!")
                    })
                    // Desabilitar a UI após a ação
                    binding.spinnerJogadores.isEnabled = false
                    binding.btnInvestigar.isEnabled = false
                    binding.textTituloVidente.text = "Sua escolha foi enviada. Aguarde a noite terminar."
                } else {
                    Toast.makeText(requireContext(), response.erro, Toast.LENGTH_LONG).show()
                    setFragmentResult("acao_completa", Bundle().apply {
                        putBoolean("sucesso", false)
                        putString("mensagem", response.erro)
                    })
                }
            } catch (e: Exception) {
                Log.e("VidenteFragment", "Erro ao enviar escolha: ${e.message}", e)
                Toast.makeText(
                    requireContext(),
                    "Erro ao enviar escolha de investigação.",
                    Toast.LENGTH_SHORT
                ).show()
                setFragmentResult("acao_completa", Bundle().apply {
                    putBoolean("sucesso", false)
                    putString("mensagem", "Erro de conexão.")
                })
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}