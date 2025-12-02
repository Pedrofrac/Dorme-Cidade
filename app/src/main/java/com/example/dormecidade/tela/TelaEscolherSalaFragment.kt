package com.example.dormecidade.tela // Seu SalaAdapter está aqui, então não precisa de import para ele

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dormecidade.databinding.FragmentTelaEscolherSalaBinding
// Importe seu ApiClient e SalaResumo
import com.example.dormecidade.data.ApiClient // Ajuste se o caminho do ApiClient for diferente
import com.example.dormecidade.model.SalaResumo // Import para SalaResumo

import kotlinx.coroutines.launch

class TelaEscolherSalaFragment : Fragment() {

    private var _binding: FragmentTelaEscolherSalaBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SalaAdapter // Agora deve ser resolvido, pois está no mesmo pacote

    private val args: TelaEscolherSalaFragmentArgs by navArgs()
    private lateinit var nomeJogadorRecebido: String

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTelaEscolherSalaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        nomeJogadorRecebido = args.nomeJogador

        // Inicializa o adapter com uma lista vazia de SalaResumo
        adapter = SalaAdapter(emptyList()) { salaResumo -> // Agora usa salaResumo do tipo SalaResumo
            try {
                // AINDA PODE DAR ERRO SE O SAFE ARGS NÃO ESTIVER FUNCIONANDO
                // OU SE O ID ESTIVER INCORRETO NO nav_graph.xml
                val action = TelaEscolherSalaFragmentDirections
                    .acaoTelaEscolherSalaParaSalaEspera( // Verifique se este ID está correto no seu nav_graph
                        codigoSala = salaResumo.codigo, // Usa o código de salaResumo
                        nomeJogador = nomeJogadorRecebido,
                        souCriador = false
                    )
                findNavController().navigate(action)
            } catch (e: Exception) {
                Log.e("TelaEscolherSala", "Erro ao navegar para SalaEspera: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro ao tentar entrar na sala.", Toast.LENGTH_SHORT).show()
            }
        }

        // Certifique-se que 'recyclerSalas' existe no seu fragment_tela_escolher_sala.xml
        binding.recyclerSalas.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerSalas.adapter = adapter // 'adapter' aqui é a instância de SalaAdapter

        // Certifique-se que 'botaoAtualizar' existe no seu fragment_tela_escolher_sala.xml
        binding.botaoAtualizar.setOnClickListener {
            carregarSalas()
        }

        carregarSalas() // Carga inicial
    }

    private fun carregarSalas() {
        lifecycleScope.launch {
            try {
                // Supondo que ApiClient.service.listarSalas() retorna List<SalaResumo>
                val listaDeSalas: List<SalaResumo> = ApiClient.service.listarSalas()
                adapter.update(listaDeSalas) // O método update do seu SalaAdapter espera List<SalaResumo>
            } catch (e: Exception) {
                Log.e("TelaEscolherSala", "Erro ao carregar salas: ${e.message}", e)
                Toast.makeText(requireContext(), "Erro ao carregar salas: ${e.message}", Toast.LENGTH_LONG).show()
                adapter.update(emptyList()) // Limpa o adapter em caso de erro
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}