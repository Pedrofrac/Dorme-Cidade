package com.example.dormecidade.tela

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.databinding.FragmentTelaJogoBinding

class TelaJogoFragment : Fragment() {

    private var _binding: FragmentTelaJogoBinding? = null
    private val binding get() = _binding!!

    // This will now correctly access the 'papelJogador' argument
    // defined in your nav_graph.xml
    private val args: TelaJogoFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTelaJogoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Accessing the argument using 'args.papelJogador'
        // which corresponds to android:name="papelJogador" in nav_graph.xml
        val papelDoJogador = args.papelJogador
        val mensagem = "Seu papel é: ${papelDoJogador?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }}" // More robust capitalize

        binding.textViewPapeis.text = mensagem

        // You can add a button or logic to advance to the ControladorNoiteDia
        // The transition to the main game (ControladorNoiteDia) should occur after roles are assigned.
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}