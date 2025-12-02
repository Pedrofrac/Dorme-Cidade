package com.example.dormecidade.tela

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.dormecidade.databinding.FragmentTelaNomeBinding
import com.example.dormecidade.util.GeradorNomes

class TelaNomeFragment : Fragment() {

    private var _vinculo: FragmentTelaNomeBinding? = null
    private val vinculo get() = _vinculo!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _vinculo = FragmentTelaNomeBinding.inflate(inflater, container, false)
        return vinculo.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vinculo.botaoGerarNome.setOnClickListener {
            val nome = GeradorNomes.gerarAleatorio()
            vinculo.campoNome.setText(nome)
        }

        vinculo.botaoConfirmarNome.setOnClickListener {
            val nome = vinculo.campoNome.text.toString()
            if (nome.isNotBlank()) {
                // TODO: Salvar nome e navegar
                val nome = vinculo.campoNome.text.toString()
                val action = TelaNomeFragmentDirections.acaoTelaNomeParaEscolherModo(nome)
                findNavController().navigate(action)

            } else {
                Toast.makeText(requireContext(), "Digite ou gere um nome!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _vinculo = null
    }
}
