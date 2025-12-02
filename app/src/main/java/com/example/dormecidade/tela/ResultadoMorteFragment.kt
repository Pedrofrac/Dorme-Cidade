package com.example.dormecidade.tela

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
// import com.example.dormecidade.R // R é geralmente importado automaticamente se necessário, ou pelo nome do pacote do app
import com.example.dormecidade.databinding.FragmentResultadoMorteBinding
import androidx.navigation.fragment.navArgs

class ResultadoMorteFragment : Fragment() {

    private var _binding: FragmentResultadoMorteBinding? = null
    private val binding get() = _binding!!

    // ResultadoMorteFragmentArgs será gerado após definir o argumento no nav_graph.xml e reconstruir.
    private val args: ResultadoMorteFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultadoMorteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Se nomeMorto pode ser null (app:nullable="true" no nav_graph)
        val nomeMortoRecebido = args.nomeMorto
        if (nomeMortoRecebido != null) {
            binding.textResultadoMorte.text = "$nomeMortoRecebido foi eliminado!"
        } else {
            binding.textResultadoMorte.text = "Um jogador foi eliminado!" // Mensagem padrão se null
        }
        // Alternativamente, usando o operador Elvis:
        // val nomeMortoSeguro = args.nomeMorto ?: "Um jogador desconhecido"
        // binding.textResultadoMorte.text = "$nomeMortoSeguro foi eliminado!"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}