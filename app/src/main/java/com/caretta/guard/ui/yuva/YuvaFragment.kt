package com.caretta.guard.ui.yuva

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.caretta.guard.databinding.FragmentYuvaBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo

class YuvaFragment : Fragment() {
    private var _b: FragmentYuvaBinding? = null
    private val b get() = _b!!
    private val vm: YuvaViewModel by viewModels { YuvaViewModel.Factory(repo, oturum.kullaniciId) }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentYuvaBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = YuvaAdapter { YuvaFormSheet.duzenle(it.id).show(childFragmentManager, "yuva_form") }
        b.rvYuva.layoutManager = LinearLayoutManager(requireContext())
        b.rvYuva.adapter = adapter
        b.fabEkle.setOnClickListener { YuvaFormSheet.yeni().show(childFragmentManager, "yuva_form") }
        vm.kayitlar.observe(viewLifecycleOwner) { liste ->
            val buyudu = liste.size > adapter.itemCount
            adapter.submitList(liste) { if (buyudu) b.rvYuva.scrollToPosition(0) }
            b.tvBos.visibility = if (liste.isEmpty()) View.VISIBLE else View.GONE
            b.tvSayac.text = "${liste.size} kayıt"
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
