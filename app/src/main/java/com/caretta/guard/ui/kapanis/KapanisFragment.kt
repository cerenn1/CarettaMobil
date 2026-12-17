package com.caretta.guard.ui.kapanis

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.caretta.guard.databinding.FragmentKapanisBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import kotlinx.coroutines.launch

/** Faz 1 iskeleti: yalnızca uyum oranını gösterir. Fotoğraf yükleme Faz 2'de eklenecek. */
class KapanisFragment : Fragment() {
    private var _b: FragmentKapanisBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentKapanisBinding.inflate(i, c, false)
        return b.root
    }

    override fun onResume() {
        super.onResume()
        viewLifecycleOwner.lifecycleScope.launch {
            val ozet = repo.panelOzeti(oturum.kullaniciId) ?: return@launch
            val otelli = ozet.otel != null && ozet.uyumOrani != null
            b.icerik.visibility = if (otelli) View.VISIBLE else View.GONE
            b.emptyState.visibility = if (otelli) View.GONE else View.VISIBLE
            if (otelli) {
                b.tvOtel.text = ozet.otel!!.ad
                b.tvUyum.text = "%" + ozet.uyumOrani!!.toInt()
                b.pbUyum.progress = ozet.uyumOrani.toInt()
                b.tvDetay.text = "Son 30 günde ${ozet.kanitGunSayisi} gün kapanış kanıtı yüklendi"
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
