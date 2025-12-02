// ResultadoFragment.kt
package com.example.dormecidade.tela

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs // Certifique-se que esta importação está correta
import com.example.dormecidade.databinding.FragmentResultadoBinding

class ResultadoFragment : Fragment() {

    private var _binding: FragmentResultadoBinding? = null
    private val binding get() = _binding!!

    // A classe ResultadoFragmentArgs será gerada pelo Safe Args
    // após definir o argumento no nav_graph.xml e reconstruir o projeto.
    private val args: ResultadoFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResultadoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Se args.eliminado pode ser nulo (app:nullable="true"),
        // você pode querer fornecer um valor padrão ou tratar o caso nulo.
        // Exemplo:
        binding.textoResultado.text = args.eliminado ?: "Ninguém foi eliminado nesta rodada."
        // Ou, se você tem certeza que nunca será nulo (e definiu app:nullable="false"):
        // binding.textoResultado.text = args.eliminado
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}