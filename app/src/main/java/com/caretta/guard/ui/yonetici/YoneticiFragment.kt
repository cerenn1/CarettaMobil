package com.caretta.guard.ui.yonetici

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.caretta.guard.databinding.FragmentYoneticiBinding
import com.caretta.guard.databinding.ItemCalisanBinding
import com.caretta.guard.ui.oturum
import com.caretta.guard.ui.repo
import com.caretta.guard.ui.yuva.YuvaAdapter
import com.caretta.guard.ui.rapor.uyumRaporuAkisi
import kotlinx.coroutines.launch

/** Web'deki "Otel Yöneticisi Paneli": üyelik/koltuk/davet kodu, çalışanlar, 7 km bölgesel yuva kayıtları. */
class YoneticiFragment : Fragment() {
    private var _b: FragmentYoneticiBinding? = null
    private val b get() = _b!!
    private val adapter = YuvaAdapter()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentYoneticiBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.rvBolgesel.layoutManager = LinearLayoutManager(requireContext())
        b.rvBolgesel.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        viewLifecycleOwner.lifecycleScope.launch {
            val user = repo.kullaniciGetir(oturum.kullaniciId) ?: return@launch
            val ozet = repo.yoneticiOzeti(user.otelId ?: return@launch) ?: return@launch
            b.tvOtel.text = ozet.otel.ad
            b.tvUyelik.text = "Üyelik durumu: " + if (ozet.otel.koltukSayisi > 1) "Premium" else "Deneme"
            b.tvKoltuk.text = "Koltuk: ${ozet.kullanilanKoltuk} / ${ozet.otel.koltukSayisi} kullanılıyor"
            b.tvDavet.text = "Davet kodu: ${ozet.otel.davetKodu}"
            b.btnUyumRaporu.setOnClickListener { uyumRaporuAkisi(ozet.otel.id) }

            b.listeCalisan.removeAllViews()
            if (ozet.calisanlar.isEmpty()) {
                b.listeCalisan.addView(android.widget.TextView(requireContext()).apply { text = "Henüz çalışan yok."; setTextColor(requireContext().getColor(com.caretta.guard.R.color.metin_soluk)) })
            }
            ozet.calisanlar.forEach {
                val satir = ItemCalisanBinding.inflate(layoutInflater, b.listeCalisan, false)
                satir.tvEposta.text = it.user.email
                satir.tvAlt.text = "Son 30 günde ${it.kanitGunSayisi} gün kapanış kanıtı"
                b.listeCalisan.addView(satir.root)
            }
            adapter.submitList(ozet.bolgeselKayitlar)
            b.tvBolgeselBos.visibility = if (ozet.bolgeselKayitlar.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
