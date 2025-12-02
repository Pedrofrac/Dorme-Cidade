
package com.example.dormecidade.tela
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import com.example.dormecidade.databinding.FragmentTelaRegrasBinding

class TelaRegrasFragment : Fragment() {

    private var _vinculo: FragmentTelaRegrasBinding? = null
    private val vinculo get() = _vinculo!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _vinculo = FragmentTelaRegrasBinding.inflate(inflater, container, false)
        return vinculo.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _vinculo = null
    }
}
