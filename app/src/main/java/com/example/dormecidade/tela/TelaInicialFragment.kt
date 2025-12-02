package com.example.dormecidade.tela
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.dormecidade.R
import com.example.dormecidade.databinding.FragmentTelaInicialBinding

class TelaInicialFragment : Fragment() {

    private var _vinculo: FragmentTelaInicialBinding? = null
    private val vinculo get() = _vinculo!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _vinculo = FragmentTelaInicialBinding.inflate(inflater, container, false)
        return vinculo.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vinculo.botaoNovoJogo.setOnClickListener {
            findNavController().navigate(R.id.acaoTelaInicialParaTelaNome)
        }

        vinculo.botaoRegras.setOnClickListener {
            findNavController().navigate(R.id.acaoTelaInicialParaTelaRegras)
        }


    }

    override fun onDestroyView() {
        super.onDestroyView()
        _vinculo = null
    }
}
