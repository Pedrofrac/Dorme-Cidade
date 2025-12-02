// com/example/dormecidade/tela/TelaDiaFragment.kt
package com.example.dormecidade.tela

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs
import com.example.dormecidade.databinding.FragmentTelaDiaBinding

class TelaDiaFragment : Fragment() {

    private var _binding: FragmentTelaDiaBinding? = null
    private val binding get() = _binding!!

    private val args: TelaDiaFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTelaDiaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.textMensagemNarradorDia.text = args.mensagemNarrador

        // CORREÇÃO AQUI: Tratar a nulidade de ultimosMortos
        val ultimosMortos = args.ultimosMortos?.toList() ?: emptyList() // Convert to List<String> or empty list if null

        if (ultimosMortos.isNotEmpty()) {
            binding.textMortosNoite.text = "Vítimas da noite: ${ultimosMortos.joinToString(", ")}"
        } else {
            binding.textMortosNoite.text = "Ninguém morreu esta noite."
        }
        // O controlador de noite/dia fará o polling e navegará para a votação automaticamente
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}